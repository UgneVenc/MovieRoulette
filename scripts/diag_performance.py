#!/usr/bin/env python3
"""Diagnostika lokaliam MovieRoulette: atskiria auth, room, scoring ir DTO/JSON laikus.
Tik Python standartine biblioteka; slaptazodzio nesaugo ir nespausdina.
"""
import argparse
import base64
import getpass
import json
from pathlib import Path
import statistics
import time
import urllib.error
import urllib.request


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--base-url', default='http://localhost:8080')
    parser.add_argument('--report', default='results-local/performance-after.json')
    parser.add_argument('--username', default='orgA_perf01')
    args = parser.parse_args()

    report_path = Path(args.report)
    if not report_path.is_file():
        raise SystemExit(f'Nerastas {report_path}. Pirma paleisk perf_100.py.')
    report = json.loads(report_path.read_text(encoding='utf-8'))
    code = report.get('room_code')
    if not code:
        raise SystemExit('Ataskaitoje truksta room_code. Neradau, kuri kambari tikrinti.')
    print('Kambario kodas is ataskaitos:', code)

    import os
    secret = os.environ.get('MOVIE_DEMO_PASSWORD') or getpass.getpass('Demo slaptazodis: ')
    encoded = base64.b64encode(f'{args.username}:{secret}'.encode('utf-8')).decode('ascii')

    def measure(path):
        req = urllib.request.Request(args.base_url.rstrip('/') + path,
                                     headers={'Authorization': 'Basic ' + encoded})
        start = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                resp.read()
        except urllib.error.HTTPError as error:
            print('HTTP klaida:', error.code, path)
            raise SystemExit('Patikrink naudotoja, slaptazodi ir kambari.')
        return round((time.perf_counter() - start) * 1000, 2)

    tests = [
        ('Tik prisijungimas', '/api/auth/me'),
        ('Kambario perziura', f'/api/v2/rooms/{code}'),
        ('Rekomendaciju balai (explain)', f'/api/v2/rooms/{code}/recommendations/explain'),
        ('Rekomendacijos su Movie JSON', f'/api/v2/rooms/{code}/recommendations'),
    ]
    print('Matavimai milisekundemis; kiekvienam adresui 1 apsilimas + 5 bandymai:')
    for name, path in tests:
        measure(path)
        measurements = [measure(path) for _ in range(5)]
        print(f'{name:33s} mediana {statistics.median(measurements):8.1f} ms  '
              f'min {min(measurements):8.1f} ms  max {max(measurements):8.1f} ms')

    print('Jei net /api/auth/me letas -> problema gali buti autentifikavime ar Docker resursuose.')
    print('Jei auth greitas, bet room/explain letas -> tirk SQL / dalyviu uzklausas.')
    print('Jei explain greitas, o Movie JSON letas -> tirk Movie JPA/serializavima.')


if __name__ == '__main__':
    main()
