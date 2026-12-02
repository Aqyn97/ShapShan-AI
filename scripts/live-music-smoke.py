#!/usr/bin/env python3
"""Opt-in bounded live MusicBrainz checks through normal Java; no inference.
Never used by CI. Requires the private operator contact and a running normal stack.
"""
import argparse, json, time, urllib.request, urllib.parse
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
BASE = 'http://127.0.0.1:8081/api/v1'
def call(path, body=None):
    request = urllib.request.Request(BASE + path, data=None if body is None else json.dumps(body).encode(), headers={'Content-Type':'application/json','X-ShapShan-Guest':'1'})
    with urllib.request.urlopen(request, timeout=35) as response:
        return response.status,json.load(response)
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--recording',required=True,help='Exact recording MBID explicitly chosen from the combined search candidates')
selected_id=parser.parse_args().recording
checks = [('title','Midnight City',''),('artist','','M83'),('combined','Midnight City','M83'),('combined','Instant Crush','Daft Punk'),('combined','Bohemian Rhapsody','Queen')]
observations=[]
for kind,title,artist in checks:
    status,data=call('/music/search?'+urllib.parse.urlencode(dict(q=title,artist=artist,size=3)))
    assert status==200 and data['results'], 'Live discovery did not return usable candidates'
    observations.append(dict(kind=kind,title=title,artist=artist,total=data['total'],candidates=data['results']))
    print(f'{kind}: HTTP {status}; {data["total"]} provider matches; {len(data["results"])} candidates')
    time.sleep(1.1)
# Select exactly the inspected candidate, never title-based merging or an inferred studio identity.
selected=next((c for c in observations[2]['candidates'] if c['recordingId']==selected_id),None)
assert selected is not None, 'Selected MBID is not among the inspected combined-search candidates'
status,resolved=call('/catalog/music/resolve',dict(recordingId=selected['recordingId']))
_,again=call('/catalog/music/resolve',dict(recordingId=selected['recordingId']))
assert resolved==again
_,details=call('/content/'+resolved['id'])
assert details['recordingId']==selected['recordingId']
_,sources=call('/content/'+resolved['id']+'/sources')
assert sources and all(s['provider']=='MUSICBRAINZ' and s['policy']=='MUSICBRAINZ_CORE_CC0_2026_12_02' for s in sources)
_,ticket=call('/research',dict(contentId=resolved['id'],enrich=False))
for _ in range(45):
    if ticket.get('reportId'): break
    _,job=call('/research/jobs/'+ticket['jobId'])
    assert job['state']!='FAILED'
    ticket['reportId']=job.get('reportId')
    if ticket['reportId']: break
    time.sleep(1)
assert ticket.get('reportId'), 'Facts-only job did not finish'
_,report=call('/reports/'+ticket['reportId'])
assert report['generationMode']=='FACTS_ONLY' and report['contentType']=='MUSIC'
_,cached=call('/research',dict(contentId=resolved['id'],enrich=False))
assert cached['reportId']==report['id']
result=dict(verifiedAt=time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime()),searches=observations,contentId=resolved['id'],recordingId=selected['recordingId'],details=details,sources=sources,factsReportId=report['id'],factCount=len(report['claims']),canonicalReused=True,factsCacheReused=True,liveInferenceRequests=0)
(ROOT/'.local').mkdir(exist_ok=True)
(ROOT/'.local/week3-live-music.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps({k:result[k] for k in ['verifiedAt','contentId','recordingId','factsReportId','factCount','canonicalReused','factsCacheReused','liveInferenceRequests']}))
