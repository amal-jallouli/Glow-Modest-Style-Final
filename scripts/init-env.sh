#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
if [ -e .env ]; then echo 'Existing .env preserved'; exit 0; fi
umask 077
python3 - <<'ENV'
from pathlib import Path
import secrets
s=Path('.env.example').read_text()
s=s.replace('GLOW_JWT_SECRET=\n','GLOW_JWT_SECRET='+secrets.token_hex(32)+'\n').replace('ADMIN_PASSWORD=\n','ADMIN_PASSWORD='+secrets.token_hex(16)+'\n')
for name in ('PROFILE','CATALOG','PLANNER','FAVORITES','PARTNER','CHALLENGES'):
    s=s.replace(name+'_DB_PASSWORD=\n',name+'_DB_PASSWORD='+secrets.token_hex(20)+'\n')
Path('.env').write_text(s)
ENV
printf 'Created .env with generated local credentials. Set GEMINI_API_KEY privately.\n'
