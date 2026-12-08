#!/usr/bin/env bash
# Run only against the current local installation. Reads actual container configuration without printing passwords.
set -eu
cd "$(dirname "$0")/.."
python3 - <<'PYENV'
from pathlib import Path
import subprocess, json, re, os
p=Path('.env')
if not p.exists(): raise SystemExit('Restore your existing .env first.')
s=p.read_text()
for name,container in [('PROFILE','profile-db'),('CATALOG','catalog-db'),('PLANNER','planner-db'),('FAVORITES','favorites-db'),('PARTNER','partner-store-db'),('CHALLENGES','challenges-db')]:
    key=name+'_DB_PASSWORD'
    if re.search(r'^'+key+r'=.+$',s,re.M): continue
    env=json.loads(subprocess.check_output(['docker','inspect','--format','{{json .Config.Env}}',container],text=True))
    password=next((v.split('=',1)[1] for v in env if v.startswith('POSTGRES_PASSWORD=')),None)
    if not password or not re.fullmatch(r'[A-Za-z0-9_!@%+.:/-]+',password): raise SystemExit('Set '+key+' manually from existing container configuration.')
    s=re.sub(r'^'+key+r'=.*\n?', '',s,flags=re.M).rstrip()+'\n'+key+'='+password+'\n'
p.write_text(s);os.chmod(p,0o600)
print('Existing PostgreSQL configuration copied without modifying databases.')
PYENV
