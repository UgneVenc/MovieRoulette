#!/usr/bin/env python3
"""Parodo organizacijos nustatymu poveiki v2 rekomendacijoms (be isgalvotu rezultatu).
Org A nustatymai po bandymo atstatomi, org B tik skaitoma.
"""
import base64
import getpass
import json
import os
import urllib.error
import urllib.request

BASE = os.getenv('MOVIE_API_BASE_URL', 'http://localhost:8080').rstrip('/')
PASS = os.getenv('MOVIE_DEMO_PASSWORD') or getpass.getpass('Demo naudotoju slaptazodis: ')
A = int(os.getenv('MOVIE_ORG_A_ID', '1'))
B = int(os.getenv('MOVIE_ORG_B_ID', '2'))
GENRE = os.getenv('MOVIE_TEST_GENRE', 'Komedija')
MOOD = os.getenv('MOVIE_TEST_MOOD', 'Linksma')
PREFS = {'genres': [GENRE], 'mood': MOOD, 'maxDuration': 600, 'similarMovieIds': []}


def call(username, method, path, body=None):
    auth = base64.b64encode(f'{username}:{PASS}'.encode('utf-8')).decode()
    payload = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(BASE + path, data=payload, method=method,
                                     headers={'Authorization': 'Basic ' + auth,
                                              'Content-Type': 'application/json'})
    try:
        with urllib.request.urlopen(request, timeout=30) as reply:
            raw = reply.read().decode()
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as ex:
        raise RuntimeError(f'{method} {path}: HTTP {ex.code}: {ex.read().decode()[:200]}') from ex


def explain(user, org_id):
    return call(user, 'POST', f'/api/v2/recommendations/individual/explain?organizationId={org_id}', PREFS)


settings_a = call('orgA_admin', 'GET', f'/api/organizations/{A}/settings')
settings_b = call('orgB_admin', 'GET', f'/api/organizations/{B}/settings')
before_a = explain('orgA_admin', A)
before_b = explain('orgB_admin', B)
changed = {'genrePoints': 10 if settings_a['genrePoints'] != 10 else 1,
           'moodPoints': 10 if settings_a['moodPoints'] != 10 else 1}
print('Pries:', 'A', settings_a, 'B', settings_b)
print('A top3 pries:', [(m['title'], m['score']) for m in before_a['movies']])
print('B top3 pries:', [(m['title'], m['score']) for m in before_b['movies']])

try:
    call('orgA_admin', 'PUT', f'/api/organizations/{A}/settings', changed)
    after_a = explain('orgA_admin', A)
    after_b = explain('orgB_admin', B)
    print('Po A keitimo:', 'A', changed, 'B', settings_b)
    print('A top3 po:', [(m['title'], m['score']) for m in after_a['movies']])
    print('B top3 po:', [(m['title'], m['score']) for m in after_b['movies']])
    assert after_a['genrePoints'] == changed['genrePoints']
    assert after_a['moodPoints'] == changed['moodPoints']
    assert after_b['genrePoints'] == settings_b['genrePoints']
    assert after_b['moodPoints'] == settings_b['moodPoints']
    assert before_b['movies'] == after_b['movies'], 'B rekomendacijos pasikeite nors B nustatymai nepakito'
    if before_a['movies'] == after_a['movies']:
        print('PASTABA: pagal siuos norus rekomendacijos liko tokios pat. '\
              'Pasirink kitus zanrus/nuotaika per MOVIE_TEST_GENRE, MOVIE_TEST_MOOD, '\
              'kad butu matomas faktinis pokytis.')
    else:
        print('PATVIRTINTA: A rekomendaciju balai arba eile pasikeite, B rezultatai liko tie patys.')
finally:
    call('orgA_admin', 'PUT', f'/api/organizations/{A}/settings',
         {'genrePoints': settings_a['genrePoints'], 'moodPoints': settings_a['moodPoints']})
    print('Org A nustatymai atstatyti.')
