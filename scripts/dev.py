#!/usr/bin/env python3
"""Run host development processes; terminate only their owned process groups on exit."""
import os, signal, socket, subprocess, time
from pathlib import Path
root=Path(__file__).resolve().parents[1]
processes=[]
def stop(*_): raise KeyboardInterrupt()
signal.signal(signal.SIGTERM,stop)
try:
    for port in [int(os.environ.get("SERVER_PORT","8081")),int(os.environ.get("FRONTEND_PORT","5173"))]:
        with socket.socket() as sock:
            if sock.connect_ex(("127.0.0.1",port))==0: raise RuntimeError(f"Port {port} is already in use")
    for cwd,command in [("frontend",["npm","run","dev"]),("backend",["./mvnw","-ntp","spring-boot:run","-Dspring-boot.run.jvmArguments=-Xmx384m"])]:
        processes.append(subprocess.Popen(command,cwd=root/cwd,start_new_session=True))
    while all(p.poll() is None for p in processes): time.sleep(0.5)
    if any(p.returncode not in (None,0) for p in processes): raise RuntimeError("Development process exited with an error")
except KeyboardInterrupt: pass
finally:
    for process in processes:
        try: os.killpg(process.pid,signal.SIGTERM)
        except ProcessLookupError: pass
    for process in processes:
        try: process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            try: os.killpg(process.pid,signal.SIGKILL)
            except ProcessLookupError: pass
            process.wait()
