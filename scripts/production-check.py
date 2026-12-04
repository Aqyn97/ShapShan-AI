#!/usr/bin/env python3
"""Local production-image verification. Isolated TLS PostgreSQL; no live providers or AI.
Requires the built shapshan-ai:1.0.0-rc.1 image, Docker, OpenSSL, Node/Chromium.
All generated credentials/certificates remain under ignored owner-only .local.
"""
from pathlib import Path
import os,secrets,subprocess,json,time,ssl,urllib.request,socket,sys
ROOT=Path(__file__).resolve().parents[1]
name='shapshan-prod-'+secrets.token_hex(4);network=name+'-net';db=name+'-db';app=name+'-app';bad=name+'-bad'
state=ROOT/'.local'/name;state.mkdir(mode=0o700,parents=True);os.chmod(state,0o700)
password=secrets.token_urlsafe(24);p12password=secrets.token_urlsafe(24)
env=dict(os.environ,TEST_P12_PASSWORD=p12password)
created=[];net=False;certvolume=name+'-certs';volume=False

def run(args,**kw):return subprocess.run(args,check=True,**kw)
def openssl(*args):run(['openssl',*args],env=env,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
def request(path,body=None):
 req=urllib.request.Request('https://127.0.0.1:18443'+path,data=None if body is None else json.dumps(body).encode(),headers={'Content-Type':'application/json','X-ShapShan-Guest':'1'})
 with urllib.request.urlopen(req,context=ssl.create_default_context(cafile=str(state/'ca.crt')),timeout=10) as r:return r.status,dict(r.headers),r.read()
def wait():
 for _ in range(180):
  try:
   if request('/api/v1/health')[0]==200 and len(json.loads(request('/api/v1/demo/reports')[2]))==2:return
  except Exception:pass
  time.sleep(.5)
 raise RuntimeError('Production application/demo did not become ready; inspect ignored logs')
try:
 with socket.socket() as sock:
  if sock.connect_ex(('127.0.0.1',18443))==0:raise RuntimeError('Production test port 18443 is already owned by another process')
 openssl('req','-x509','-newkey','rsa:2048','-nodes','-keyout',str(state/'ca.key'),'-out',str(state/'ca.crt'),'-days','2','-subj','/CN=ShapShan Local Verification CA')
 for target,extensions in [('db','subjectAltName=DNS:db\nextendedKeyUsage=serverAuth\n'),('app','subjectAltName=DNS:localhost,IP:127.0.0.1\nextendedKeyUsage=serverAuth\n')]:
  (state/(target+'.ext')).write_text(extensions)
  openssl('req','-newkey','rsa:2048','-nodes','-keyout',str(state/(target+'.key')),'-out',str(state/(target+'.csr')),'-subj','/CN='+('db' if target=='db' else 'localhost'))
  openssl('x509','-req','-in',str(state/(target+'.csr')),'-CA',str(state/'ca.crt'),'-CAkey',str(state/'ca.key'),'-CAcreateserial','-out',str(state/(target+'.crt')),'-days','2','-extfile',str(state/(target+'.ext')))
  os.chmod(state/(target+'.key'),0o600)
 openssl('pkcs12','-export','-in',str(state/'app.crt'),'-inkey',str(state/'app.key'),'-certfile',str(state/'ca.crt'),'-out',str(state/'app.p12'),'-passout','env:TEST_P12_PASSWORD')
 os.chmod(state/'ca.key',0o600);os.chmod(state/'app.p12',0o644) # encrypted bundle; its parent directory is 0700
 run(['docker','network','create',network],stdout=subprocess.DEVNULL);net=True
 run(['docker','volume','create',certvolume],stdout=subprocess.DEVNULL);volume=True
 helper=name+'-cert-copy'
 run(['docker','run','--rm','-d','--name',helper,'--network','none','-v',certvolume+':/certs','--entrypoint','sh','shapshan-ai:1.0.0-rc.1','-c','sleep 600'],stdout=subprocess.DEVNULL)
 try:
  for file in ['ca.crt','db.crt','db.key','app.p12']:run(['docker','cp',str(state/file),helper+':/certs/'+file],stdout=subprocess.DEVNULL)
  run(['docker','exec','-u','0',helper,'chmod','644','/certs/ca.crt','/certs/app.p12'],stdout=subprocess.DEVNULL)
 finally:subprocess.run(['docker','stop','-t','1',helper],stdout=subprocess.DEVNULL)

 dbenv=dict(os.environ,POSTGRES_PASSWORD=password)
 run(['docker','run','--rm','-d','--name',db,'--network',network,'--network-alias','db','--memory=384m','-e','POSTGRES_PASSWORD','-e','POSTGRES_USER=shapshan','-e','POSTGRES_DB=release','-v',certvolume+':/certs:ro','--entrypoint','sh','postgres:17.12-alpine','-c','cp /certs/db.key /tmp/server.key; cp /certs/db.crt /tmp/server.crt; chown postgres:postgres /tmp/server.key /tmp/server.crt; chmod 600 /tmp/server.key; exec docker-entrypoint.sh postgres -c ssl=on -c ssl_cert_file=/tmp/server.crt -c ssl_key_file=/tmp/server.key'],env=dbenv,stdout=subprocess.DEVNULL);created.append(db)
 for _ in range(60):
  if subprocess.run(['docker','exec',db,'pg_isready','-h','127.0.0.1','-U','shapshan'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL).returncode==0:break
  time.sleep(.5)
 else:raise RuntimeError('Production test database not ready')
 # Render supplies its assigned HTTPS origin at runtime. Exercise Spring's nested
 # placeholder resolution so the owner need not guess the URL before creation.
 values=dict(DATABASE_JDBC_URL='jdbc:postgresql://db:5432/release?sslmode=verify-full&sslrootcert=/run/release/ca.crt',DATABASE_USERNAME='shapshan',DATABASE_PASSWORD=password,APP_PUBLIC_ORIGIN='${RENDER_EXTERNAL_URL}',RENDER_EXTERNAL_URL='https://127.0.0.1:18443',PRIVATE_DATABASE_CONFIRMED='true',DEMO_SEED_ENABLED='true',OPEN_LIBRARY_ENABLED='false',MUSICBRAINZ_ENABLED='false',RESEARCH_WIKIDATA_ENABLED='false',AI_ENABLED='false',AI_FREE_ONLY_CONFIRMED='false',PORT='8443',SERVER_SSL_ENABLED='true',SERVER_SSL_KEY_STORE='file:/run/release/app.p12',SERVER_SSL_KEY_STORE_TYPE='PKCS12',SERVER_SSL_KEY_STORE_PASSWORD=p12password)
 envfile=state/'runtime.env';envfile.write_text(''.join(k+'='+v+'\n' for k,v in values.items()));os.chmod(envfile,0o600)
 mounts=['-v',certvolume+':/run/release:ro']
 common=['--network',network,'--env-file',str(envfile),*mounts,'--read-only','--tmpfs','/tmp:rw,nosuid,noexec,size=64m,mode=1777','--cap-drop','ALL','--security-opt','no-new-privileges:true','--pids-limit','128','--memory','512m']
 # Reject insecure TLS before connecting to PostgreSQL. No secrets are printed.
 invalid=subprocess.run(['docker','run','--rm','--name',bad,*common,'-e','DATABASE_JDBC_URL=jdbc:postgresql://db:5432/release?sslmode=require','shapshan-ai:1.0.0-rc.1'],capture_output=True,timeout=60)
 assert invalid.returncode!=0 and b'Production configuration rejected' in invalid.stdout+invalid.stderr
 assert b'HikariPool-1 - Starting' not in invalid.stdout+invalid.stderr
 run(['docker','run','--rm','-d','--name',app,*common,'-p','127.0.0.1:18443:8443','--health-cmd','wget --no-check-certificate -q -O /dev/null https://127.0.0.1:8443/api/v1/health || exit 1','shapshan-ai:1.0.0-rc.1'],stdout=subprocess.DEVNULL);created.append(app)
 wait();reports=json.loads(request('/api/v1/demo/reports')[2]);assert {r['contentType'] for r in reports}=={'BOOK','MUSIC'}
 user=subprocess.check_output(['docker','inspect',app,'--format','{{.Config.User}}']).decode().strip();assert user=='10001:10001'
 status,headers,html=request('/reports/'+reports[0]['reportId']);assert status==200 and b'<html' in html
 assert "script-src 'self'" in headers['Content-Security-Policy'] and 'unsafe-inline' not in headers['Content-Security-Policy']
 assert headers['X-Frame-Options']=='DENY' and 'max-age=' in headers['Strict-Transport-Security']
 notice_status,notice_headers,notice_body=request('/THIRD_PARTY_LICENSES.txt')
 assert notice_status==200 and 'text/plain' in notice_headers['Content-Type']
 for expected in [b'Permission is hereby granted',b'react@',b'lucide-react@']:
  assert expected in notice_body,'Packaged upstream license notice missing'
 for r in reports:
  assert json.loads(request('/api/v1/reports/'+r['reportId'])[2])['generationMode']=='FACTS_ONLY'
  assert json.loads(request('/api/v1/reports/'+r['reportId']+'/understanding')[2])['quickUnderstanding']
 def sql(q):return subprocess.check_output(['docker','exec','-i',db,'psql','-U','shapshan','-d','release','-At','-v','ON_ERROR_STOP=1'],input=q.encode()).decode().strip()
 assert sql('SELECT count(*) FROM ai_reservations;')=='0'
 assert sql("SELECT bool_and(ssl) FROM pg_stat_ssl WHERE pid IN (SELECT pid FROM pg_stat_activity WHERE application_name='PostgreSQL JDBC Driver');")=='t'
 stat=json.loads(subprocess.check_output(['docker','stats','--no-stream','--format','{{json .}}',app]).decode())
 browserenv=dict(os.environ,PRODUCTION_BASE_URL='https://127.0.0.1:18443')
 run(['node','scripts/production-verification.mjs'],cwd=ROOT/'frontend',env=browserenv)
 after_browser=json.loads(subprocess.check_output(['docker','stats','--no-stream','--format','{{json .}}',app]).decode())
 before={r['reportId']:json.loads(request('/api/v1/reports/'+r['reportId'])[2]) for r in reports}
 run(['docker','restart','-t','30',app],stdout=subprocess.DEVNULL);wait()
 for id,original in before.items():assert json.loads(request('/api/v1/reports/'+id)[2])==original
 assert sql('SELECT count(*) FROM ai_reservations;')=='0'
 result=dict(verifiedAt=time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime()),image='shapshan-ai:1.0.0-rc.1',runtimeUser=user,readOnlyRoot=True,capabilitiesDropped=True,privateTlsPostgresVerified=True,localHttpsVerified=True,renderOriginPlaceholderVerified=True,insecureConfigRejectedBeforeConnection=True,demoReports=reports,preservedAfterRestart=True,aiReservations=0,memorySamples=dict(afterSeed=stat,afterBrowser=after_browser),memoryLimitMiB=512,notPeakOrCapacityMeasurement=True,publicDeployment=False)
 (ROOT/'.local/week4-production-result.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k!='demoReports'},indent=2))
finally:
 for container in reversed(created):
  if container==app:
   with (state/'application.log').open('wb') as f:subprocess.run(['docker','logs',container],stdout=f,stderr=subprocess.STDOUT)
  subprocess.run(['docker','stop','-t','10',container],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
 if volume:subprocess.run(['docker','volume','rm',certvolume],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
 if net:subprocess.run(['docker','network','rm',network],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
