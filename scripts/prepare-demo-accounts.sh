#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
if [ ! -f .env ]; then echo "Le fichier .env est requis." >&2; exit 1; fi
python3 - <<'PYSEED'
import pathlib, secrets, re
p=pathlib.Path('.env'); s=p.read_text(); m=re.search(r'^GLOW_SEED_PASSWORD=([A-Za-z0-9_-]{16,48})$',s,re.M)
secret=m.group(1) if m else secrets.token_hex(12)
s=re.sub(r'^GLOW_SEED_(?:ACCOUNTS|PASSWORD)=.*\n?', '',s,flags=re.M)
p.write_text(s.rstrip()+'\nGLOW_SEED_ACCOUNTS=true\nGLOW_SEED_PASSWORD='+secret+'\n')
print('Identifiants proposés pour les nouveaux comptes uniquement :')
for email,suffix in [('atelier.nova@gmail.com','Nova'),('lune.modeste@gmail.com','Lune'),('maison.eclat@gmail.com','Eclat'),('ines.client@gmail.com','Ines'),('nour.client@gmail.com','Nour'),('lina.client@gmail.com','Lina')]:
 print(email, secret+'-'+suffix)
print('Un compte existant conserve son mot de passe. Garde ces identifiants privés.')
PYSEED
