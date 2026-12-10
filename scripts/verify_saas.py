#!/usr/bin/env python3
"""Rankine tikrinimo procedura: 200/403, role, org konfiguracija, kambariai.
Pakeitimui naudoja tik org A settings, po to juos atstato.
"""
import base64
import getpass
import json
import os
import urllib.request
import urllib.error

BASE = os.getenv('MOVIE_API_BASE_URL', 'http://localhost:8080').rstrip('/')
PASS = os.getenv('MOVIE_DEMO_PASSWORD') or getpass.getpass('Demo slaptazodis: ')
ORG_A = int(os.getenv('MOVIE_ORG_A_ID', '1'))
ORG_B = int(os.getenv('MOVIE_ORG_B_ID', '2'))


def call(user, method, path, payload=None):
    auth = base64.b64encode(f'{user}:{PASS}'.encode()).decode()
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method,
                                 headers={'Authorization': 'Basic ' + auth,
                                          'Content-Type': 'application/json'})
    try:
        with urllib.request.urlopen(req, timeout=10) as res:
            raw = res.read()
            return res.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        return error.code, None


def expect(label, actual, wanted):
    if actual != wanted:
        raise AssertionError(f'{label}: tiketasi {wanted}, gauta {actual}')
    print('OK:', label, 'HTTP', actual)


status, original_a = call('orgA_admin', 'GET', f'/api/organizations/{ORG_A}/settings')
expect('Admin A skaito A settings', status, 200)
status, original_b = call('orgB_admin', 'GET', f'/api/organizations/{ORG_B}/settings')
expect('Admin B skaito B settings', status, 200)
status, _ = call('orgA_member', 'GET', f'/api/organizations/{ORG_B}/settings')
expect('A narys negali skaityti B settings', status, 403)
status, _ = call('orgA_member', 'PUT', f'/api/organizations/{ORG_A}/settings',
                 {'genrePoints': 7, 'moodPoints': 5})
expect('MEMBER negali keisti A settings', status, 403)

try:
    changed = {'genrePoints': 7, 'moodPoints': 5}
    status, actual_a = call('orgA_admin', 'PUT', f'/api/organizations/{ORG_A}/settings', changed)
    expect('ADMIN gali keisti A settings', status, 200)
    assert actual_a['genrePoints'] == 7 and actual_a['moodPoints'] == 5
    status, unchanged_b = call('orgB_admin', 'GET', f'/api/organizations/{ORG_B}/settings')
    expect('B settings vis dar prieinami', status, 200)
    assert unchanged_b == original_b, 'Pakeisti B settings - tenant izoliacijos klaida!'
finally:
    restore = {'genrePoints': original_a['genrePoints'], 'moodPoints': original_a['moodPoints']}
    status, _ = call('orgA_admin', 'PUT', f'/api/organizations/{ORG_A}/settings', restore)
    expect('Atstatyti A settings', status, 200)

status, room = call('orgA_admin', 'POST', '/api/v2/rooms')
expect('Sukurti A kambari', status, 200)
code = room['code']
status, _ = call('orgB_member', 'POST', f'/api/v2/rooms/{code}/join')
expect('B negali jungtis prie A kambario', status, 403)
status, joined = call('orgA_member', 'POST', f'/api/v2/rooms/{code}/join')
expect('A narys gali jungtis prie A kambario', status, 200)
status, _ = call('orgB_member', 'GET', f'/api/v2/rooms/{code}')
expect('B negali matyti A kambario', status, 403)
status, _ = call('orgB_member', 'GET', f'/api/v2/rooms/{code}/recommendations')
expect('B negali gauti A rekomendaciju', status, 403)
status, _ = call('orgA_member', 'PUT',
                 f'/api/v2/rooms/{code}/participants/{room["participantId"]}/ready?ready=true')
expect('A narys negali keisti kito dalyvio ready', status, 403)
status, _ = call('orgA_member', 'PUT',
                 f'/api/v2/rooms/{code}/participants/{joined["participantId"]}/ready?ready=true')
expect('A narys gali keisti SAVO ready', status, 200)
print('\nVisi patikrinimai praejo. Irodymui kambario kodas:', code)
print('Papildomai: perkrauk app ir pakartok GET /api/v2/rooms/' + code)
