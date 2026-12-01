#!/usr/bin/env python3
"""Check tracked and untracked non-ignored files without printing sensitive matches."""
import pathlib, re, subprocess, sys
root = pathlib.Path(__file__).resolve().parents[1]
files = subprocess.check_output(["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z"], cwd=root).decode().split("\0")
patterns = [re.compile(p) for p in [r"gh[pousr]_[A-Za-z0-9]{30,}", r"github_pat_[A-Za-z0-9_]{40,}", r"AKIA[A-Z0-9]{16}", r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----", r"sk-[A-Za-z0-9]{32,}", r"gsk_[A-Za-z0-9]{20,}"]]
errors=[]
for name in sorted(set(files)):
    if not name: continue
    path = pathlib.Path(name)
    if any(p in {"node_modules", "target", ".idea", "dist", ".local", "__pycache__"} for p in path.parts) or (path.name.startswith(".env") and path.name != ".env.example") or path.suffix in {".log", ".iml", ".pyc"}: errors.append(name+": prohibited artifact")
    content = (root/path).read_bytes()
    if len(content)>2_000_000: errors.append(name+": oversized artifact")
    text=content.decode(errors="replace")
    if any(pattern.search(text) for pattern in patterns): errors.append(name+": possible credential")
if errors:
    print("\n".join(errors));sys.exit(1)
print(f"Repository policy checks passed ({len(set(files)-{''})} files). Pattern checks supplement manual review; they do not prove absence of every possible secret.")
