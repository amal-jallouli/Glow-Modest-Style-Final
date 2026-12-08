#!/usr/bin/env python3
"""Configure secrets for the Dockerized Glow backoffice without overwriting other .env values."""
from __future__ import annotations
import getpass
import os
import secrets
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ENV_FILE = ROOT / ".env"


def main() -> int:
    existing: dict[str, str] = {}
    lines: list[str] = []
    if ENV_FILE.exists():
        lines = ENV_FILE.read_text(encoding="utf-8").splitlines()
        for line in lines:
            stripped = line.strip()
            if not stripped or stripped.startswith("#") or "=" not in stripped:
                continue
            key, value = stripped.split("=", 1)
            existing[key.strip()] = value.strip().strip('"').strip("'")
    else:
        example = ROOT / ".env.example"
        if example.exists():
            lines = example.read_text(encoding="utf-8").splitlines()

    email = input("E-mail administrateur [admin@gmail.com] : ").strip() or "admin@gmail.com"
    password = getpass.getpass("Mot de passe administrateur (12 caractères minimum, vide = générer) : ")
    if password and len(password) < 12:
        print("Erreur : le mot de passe doit contenir au moins 12 caractères.")
        return 2
    generated = not password
    if generated:
        password = secrets.token_urlsafe(20)
    secret = secrets.token_hex(32)

    values = {
        "GLOW_JWT_SECRET": secret,
        "ADMIN_EMAIL": email,
        "ADMIN_PASSWORD": password,
        "ADMIN_NAME": existing.get("ADMIN_NAME", "Administrateur Glow"),
    }
    written: set[str] = set()
    updated: list[str] = []
    for line in lines:
        stripped = line.strip()
        if stripped and not stripped.startswith("#") and "=" in stripped:
            key = stripped.split("=", 1)[0].strip()
            if key in values:
                updated.append(f"{key}={values[key]}")
                written.add(key)
                continue
        updated.append(line)
    for key, value in values.items():
        if key not in written:
            updated.append(f"{key}={value}")
    ENV_FILE.write_text("\n".join(updated).rstrip() + "\n", encoding="utf-8")
    os.chmod(ENV_FILE, 0o600)

    print("\nConfiguration enregistrée dans .env (permissions 600).")
    print(f"Administrateur : {email}")
    if generated:
        print(f"Mot de passe initial généré (à conserver en lieu sûr) : {password}")
    else:
        print("Mot de passe administrateur enregistré sans l'afficher.")
    print("Le secret JWT a été généré. Ne partage pas le fichier .env.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
