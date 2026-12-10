#!/usr/bin/env python3
"""Reali 100 HTTP uzklausu greitaveikos patikra (10 skirtingu naudotoju, 1000 filmu).
Naudoja tik Python standartine biblioteka. Slaptazodis neirasomas i rezultatu faila.
"""
import argparse
import base64
import getpass
import json
import os
import pathlib
import statistics
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--base-url', default='http://localhost:8080')
    parser.add_argument('--organization-id', type=int, default=None)
    parser.add_argument('--out', default='results-local/performance.json')
    parser.add_argument('--require-1000', action='store_true',
                        help='Nutraukti, jeigu kataloge ne lygiai 1000 filmu')
    args = parser.parse_args()
    password = os.environ.get('MOVIE_DEMO_PASSWORD') or getpass.getpass('Demo naudotojo slaptazodis: ')
    users = [f'orgA_perf{i:02d}' for i in range(1, 11)]

    def call(user, method, path, body=None):
        token = base64.b64encode(f'{user}:{password}'.encode()).decode()
        raw = json.dumps(body).encode() if body is not None else None
        req = urllib.request.Request(args.base_url.rstrip('/') + path, data=raw, method=method,
                                     headers={'Authorization': 'Basic ' + token,
                                              'Content-Type': 'application/json'})
        start = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=30) as reply:
                payload = reply.read().decode('utf-8')
                result = json.loads(payload) if payload else None
                return result, time.perf_counter() - start
        except urllib.error.HTTPError as ex:
            raise RuntimeError(f'{method} {path}: HTTP {ex.code}: {ex.read().decode()[:250]}') from ex

    count, _ = call(users[0], 'GET', '/api/v2/catalog/count')
    movie_count = count['movies']
    print(f'Filmu katalogas: {movie_count}')
    if args.require_1000 and movie_count != 1000:
        raise SystemExit('STOP: ne 1000 filmu, I etapo bandymo salygos neivykdytos')

    param = f'?organizationId={args.organization_id}' if args.organization_id else ''
    created, _ = call(users[0], 'POST', '/api/v2/rooms' + param)
    code = created['code']
    participants = [created['participantId']]
    for user in users[1:]:
        joined, _ = call(user, 'POST', f'/api/v2/rooms/{code}/join')
        participants.append(joined['participantId'])
    assert len(participants) == 10
    assert len(set(participants)) == 10

    room, _ = call(
        users[0],
        'GET',
        f'/api/v2/rooms/{code}'
    )

    assert len(room['participants']) == 10

    print('Patvirtinta: kambaryje yra 10 skirtingu dalyviu')
    for user, participant in zip(users, participants):
        call(user, 'PUT', f'/api/v2/rooms/{code}/participants/{participant}/ready?ready=true')
    prefs = {'genres': ['Komedija', 'Veiksmo'], 'mood': 'Linksma',
             'maxDuration': 180, 'similarMovieIds': []}
    for user, participant in zip(users, participants):
        call(user, 'POST', f'/api/v2/rooms/{code}/participants/{participant}/preferences', prefs)
    call(users[0], 'GET', f'/api/v2/rooms/{code}/recommendations')  # pasildymas
    times = []
    for i in range(100):
        result, duration = call(users[0], 'GET', f'/api/v2/rooms/{code}/recommendations')
        if not isinstance(result, list) or len(result) != 3:
             raise RuntimeError(
                 'Rekomendaciju atsakyme turi buti 3 filmai'
             )
        times.append(duration * 1000)
        if (i + 1) % 25 == 0:
            print(f'Atlikta: {i + 1}/100')
    fast_count = sum(t <= 1000 for t in times)
    sorted_times = sorted(times)
    data = {
        'measured_at_utc': datetime.now(timezone.utc).isoformat(),
        'test': '10 participants, 100 HTTP requests, end-to-end client stopwatch',
        'movies': movie_count,
        'participants': 10,
        'distinct_authenticated_users': 10,
        'requests': 100,
        'threshold_ms': 1000,
        'success_requirement': 'at least 95/100 requests within 1000 ms',
        'within_threshold': fast_count,
        'passed': fast_count >= 95 and movie_count == 1000,
        'median_ms': round(statistics.median(times), 2),
        'p95_ms': round(sorted_times[94], 2),
        'max_ms': round(max(times), 2),
        'all_request_ms': [round(t, 2) for t in times],
        'room_code': code,
        'note': 'Kliento HTTP trukme apima ir tinklo/JSON laika; serverio laikas gali buti trumpesnis.',
    }
    pathlib.Path(args.out).parent.mkdir(parents=True, exist_ok=True)
    pathlib.Path(args.out).write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding='utf-8')
    print(f'REZULTATAS: {fast_count}/100 <=1000ms. 95-asis: {data["p95_ms"]}ms; max: {data["max_ms"]}ms')
    print('Kriterijus (1000 filmu):', 'PASIEKTAS' if data['passed'] else 'NEPASIEKTAS')
    print('Failas:', args.out)


if __name__ == '__main__':
    main()
