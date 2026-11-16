import subprocess
import json

proc = subprocess.run(["git", "ls-tree", "-r", "--name-only", "00a1787", "backend/public/images/phones/"], capture_output=True, text=True)
files = [line.strip() for line in proc.stdout.splitlines() if line.strip().endswith('.png')]
print(f"Total images in commit 00a1787: {len(files)}")
for f in files:
    print(f)
