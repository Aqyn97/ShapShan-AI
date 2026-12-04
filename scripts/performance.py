#!/usr/bin/env python3
"""Internal opt-in benchmark for e2e.py's disposable fixture stack, never live providers."""
import concurrent.futures,json,os,platform,statistics,subprocess,time,urllib.request,urllib.parse,urllib.error,math
from pathlib import Path
assert os.environ.get('SHAPSHAN_PERF_FIXTURE')=='1' and os.environ.get('PERF_JAVA_PID'),'Run only through scripts/e2e.py --performance'
root=Path(__file__).resolve().parents[1];base='http://127.0.0.1:8081/api/v1';samples={}
def call(path,body=None):
 req=urllib.request.Request(base+path,data=None if body is None else json.dumps(body).encode(),headers={'Content-Type':'application/json','X-ShapShan-Guest':'1'})
 with urllib.request.urlopen(req,timeout=15) as r:return r.status,json.load(r)
def ready(content):
 start=time.perf_counter();status,ticket=call('/research',dict(contentId=content,enrich=False));admission=(time.perf_counter()-start)*1000;acquisition=None
 for _ in range(100):
  if ticket.get('reportId'):return ticket['reportId'],admission,(time.perf_counter()-start)*1000,acquisition
  _,j=call('/research/jobs/'+ticket['jobId']);ticket['reportId']=j.get('reportId')
  if acquisition is None and j['state']!='QUEUED':acquisition=(time.perf_counter()-start)*1000
  time.sleep(.1)
 raise RuntimeError('Research publication not ready')
_,book=call('/catalog/books/resolve',dict(workId='OL1W'))
_,music=call('/catalog/music/resolve',dict(recordingId='11111111-1111-4111-8111-111111111111'))
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
 futures=[pool.submit(ready,c['id']) for c in [book,music]];published=[f.result() for f in futures]
def measure(label,fn,n=50,clients=2):
 timings=[];errors=[]
 def one(i):
  start=time.perf_counter()
  try:fn(i);return (time.perf_counter()-start)*1000,None
  except Exception as e:return (time.perf_counter()-start)*1000,type(e).__name__
 with concurrent.futures.ThreadPoolExecutor(max_workers=clients) as pool:
  for ms,error in pool.map(one,range(n)):
   timings.append(ms)
   if error:errors.append(error)
 ordered=sorted(timings)
 samples[label]=dict(samples=n,concurrentClients=clients,medianMs=round(statistics.median(timings),3),p95Ms=round(ordered[math.ceil(.95*n)-1],3),errors=len(errors),errorTypes=sorted(set(errors)))
measure('saved_report_warm',lambda i:call('/reports/'+published[i%2][0]))
measure('canonical_details_warm',lambda i:call('/content/'+[book,music][i%2]['id']))
measure('duplicate_research_submission',lambda i:call('/research',dict(contentId=[book,music][i%2]['id'],enrich=False)))
measure('uncached_fixture_search',lambda i:call('/search?'+urllib.parse.urlencode(dict(q='perf-unique-'+str(i),mode='TITLE',size=2))),20,2)
# An explicit upstream failure is measured once, then independent Book discovery is checked.
failure={};start=time.perf_counter()
try:call('/music/search?q=unavailable')
except urllib.error.HTTPError as e:failure=dict(status=e.code,code=json.load(e).get('code'),elapsedMs=round((time.perf_counter()-start)*1000,3))
assert failure.get('status')==503
assert call('/search?q=after-outage&size=2')[0]==200
rss=int(subprocess.check_output(['ps','-o','rss=','-p',os.environ['PERF_JAVA_PID']]).strip()) if platform.system()=='Darwin' else int(Path('/proc/'+os.environ['PERF_JAVA_PID']+'/status').read_text().split('VmRSS:')[1].split()[0])
if platform.system()=='Darwin':hardware=subprocess.check_output(['sysctl','-n','machdep.cpu.brand_string','hw.memsize','hw.ncpu']).decode().splitlines()
else:hardware=[platform.machine(),str(os.sysconf('SC_PAGE_SIZE')*os.sysconf('SC_PHYS_PAGES')),str(os.cpu_count())]
result=dict(verifiedAt=time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime()),hardware=hardware,os=platform.platform(),javaHeap='384 MiB',postgresLimit='384 MiB',hikariConnections=5,providerProfile='fixture only; 10 ms pacing; local HTTP server with no intentional latency',cacheState='reports persisted immediately before samples; source search keys unique/cold; repeated reads warm',samples=samples,mixedResearch=[dict(admissionMs=round(x[1],3),submissionThroughPublicationMs=round(x[2],3),firstNonQueuedObservedMs=None if x[3] is None else round(x[3],3),acquisitionObservationIsUpperBound=True) for x in published],javaRssSnapshotKiB=rss,providerFailure=failure,bookAvailableDuringMusicFailure=True,targets=dict(reportP95Ms=300,submissionP95Ms=500,uncachedSearchP95Ms=3000),notAProductionCapacityBenchmark=True)
(root/'.local/week4-performance.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps(result,indent=2))
assert all(x['errors']==0 for x in samples.values()),'Benchmark request errors must be investigated'
