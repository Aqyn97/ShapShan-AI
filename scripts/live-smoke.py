#!/usr/bin/env python3
"""Opt-in, small live smoke through the running Java API. Never used by CI.
Requires the operator contact User-Agent and the normal (not fixture) profile.
"""
import json, time, urllib.request, urllib.parse, urllib.error
checks = [('TITLE','The Left Hand of Darkness'),('AUTHOR','Ursula K. Le Guin'),('ISBN','9780140328721')]
failed = False
for mode,q in checks:
    url = 'http://127.0.0.1:8081/api/v1/search?' + urllib.parse.urlencode({'mode':mode,'q':q,'size':2})
    try:
        with urllib.request.urlopen(url,timeout=30) as response:
            data=json.load(response)
            print(f'{mode}: HTTP {response.status}; matches={data["total"]}; returned={len(data["results"])}')
            if not data['results']: failed=True
    except urllib.error.HTTPError as error:
        print(f'{mode}: HTTP {error.code}; live verification failed'); failed=True
    except Exception as error:
        print(f'{mode}: {type(error).__name__}; live verification blocked'); failed=True
    time.sleep(1.1)
raise SystemExit(1 if failed else 0)
