#!/usr/bin/env python3
"""Run Playwright against actual Java + disposable PostgreSQL + synthetic upstream.
Requires a built backend jar, npm ci, Docker, and installed Playwright Chromium.
Only the container created by this process is removed; no shared volumes are touched.
"""
import os, secrets, socket, subprocess, sys, time, urllib.request
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
processes = []
name = "shapshan-e2e-" + secrets.token_hex(4)
env = dict(os.environ, POSTGRES_PASSWORD=secrets.token_urlsafe(24))
container_started = False
log = None
try:
    for port in (55433, 18082, 8081, 5173):
        with socket.socket() as sock:
            if sock.connect_ex(("127.0.0.1", port)) == 0: raise RuntimeError(f"Port {port} is in use; stop the related process before e2e.")
    subprocess.run(["docker", "run", "--rm", "-d", "--name", name, "-e", "POSTGRES_PASSWORD", "-e", "POSTGRES_USER=shapshan", "-e", "POSTGRES_DB=shapshan", "-p", "127.0.0.1:55433:5432", "--memory=384m", "postgres:17.12-alpine"], env=env, check=True, stdout=subprocess.DEVNULL)
    container_started = True
    for _ in range(60):
        if subprocess.run(["docker", "exec", name, "pg_isready", "-h", "127.0.0.1", "-U", "shapshan"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0: break
        time.sleep(1)
    else: raise RuntimeError("PostgreSQL did not become ready")
    processes.append(subprocess.Popen([sys.executable, str(ROOT / "scripts/provider-fixture.py")]))
    env.update(SPRING_DATASOURCE_URL="jdbc:postgresql://127.0.0.1:55433/shapshan", SPRING_DATASOURCE_USERNAME="shapshan", SPRING_DATASOURCE_PASSWORD=env["POSTGRES_PASSWORD"], SERVER_PORT="8081", FRONTEND_PORT="5173", DB_PORT="55433", POSTGRES_USER="shapshan", POSTGRES_DB="shapshan", SPRING_PROFILES_ACTIVE="fixture", PROVIDER_BASE_URL="http://127.0.0.1:18082", PROVIDER_INTERVAL="10ms", GUEST_REQUESTS_PER_MINUTE="600", MUSICBRAINZ_BASE_URL="http://127.0.0.1:18082/ws/2/", MUSICBRAINZ_INTERVAL="10ms")
    (ROOT/".local").mkdir(exist_ok=True)
    log = (ROOT/".local/fixture-backend.log").open("w")
    processes.append(subprocess.Popen(["java", "-Xmx384m", "-jar", str(ROOT/"backend/target/shapshan-api-1.0.0-rc.1.jar")], env=env, stdout=log, stderr=subprocess.STDOUT))
    for _ in range(90):
        try:
            with urllib.request.urlopen("http://127.0.0.1:8081/api/v1/health", timeout=2) as r:
                if r.status == 200: break
        except Exception: pass
        if processes[-1].poll() is not None: raise RuntimeError("Backend exited. Inspect .local/fixture-backend.log")
        time.sleep(1)
    else: raise RuntimeError("Backend did not become ready")
    if "--performance" in sys.argv:
        perfenv=dict(env,SHAPSHAN_PERF_FIXTURE="1",PERF_JAVA_PID=str(processes[-1].pid))
        subprocess.run([sys.executable,str(ROOT/"scripts/performance.py")],env=perfenv,check=True)
    result = subprocess.run(["npm", "run", "test:browser"], cwd=ROOT/"frontend", env=env)
    sys.exit(result.returncode)
finally:
    for process in reversed(processes):
        process.terminate()
        try: process.wait(timeout=10)
        except subprocess.TimeoutExpired: process.kill(); process.wait()
    if container_started: subprocess.run(["docker", "stop", "-t", "3", name], stdout=subprocess.DEVNULL)
    if log: log.close()
