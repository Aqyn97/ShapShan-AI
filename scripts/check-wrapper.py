#!/usr/bin/env python3
"""Verify checked-in Maven Wrapper scripts and distribution settings before execution.
Update these hashes only after reviewing upstream wrapper changes.
"""
from pathlib import Path
import hashlib
root=Path(__file__).resolve().parents[1]
expected={'backend/mvnw': 'cae96cef89ebea3531221f4ae17c23cf8edf67d00eae8306d4186ae1bbed4d02', 'backend/mvnw.cmd': '46eedb8419bd14fe70d5bb2916d7b6f51806e51b39d5b76a42610384ca929c1c', 'backend/.mvn/wrapper/maven-wrapper.properties': 'db6a3c01d5a5d6ca468479d1d931109525fef82c3b788ec0c4d01f8a9029df99'}
for file, digest in expected.items():
    assert hashlib.sha256((root/file).read_bytes()).hexdigest() == digest, f"Wrapper changed: {file}"
print("Maven Wrapper scripts and pinned distribution settings verified.")
