#!/usr/bin/env python3
"""Importe les images soa_data dans un volume Docker et crée un produit par image.

À exécuter depuis le projet avec le stack Docker démarré et un compte ADMIN configuré.
Les noms/prix sont des données de démonstration neutres et restent modifiables dans le backoffice.
"""
from __future__ import annotations
import argparse
import getpass
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
import urllib.error
import urllib.parse
import urllib.request
from collections import defaultdict
from decimal import Decimal
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PARTNERS = {
    "lune-modeste": "Lune Modeste",
    "atelier-nova": "Atelier Nova",
    "maison-eclat": "Maison Éclat",
}
CATEGORY_CONFIG = {
    "hijab": {"label": "Hijab", "code": "HIJAB", "low": 15, "high": 40, "partner": "lune-modeste"},
    "pantalons": {"label": "Pantalon", "code": "BOTTOM", "low": 45, "high": 90, "partner": "lune-modeste"},
    "pulls": {"label": "Pull", "code": "TOP", "low": 35, "high": 80, "partner": "lune-modeste"},
    "sacs": {"label": "Sac", "code": "BAG", "low": 35, "high": 100, "partner": "atelier-nova"},
    "total looks": {"label": "Total Look", "code": "DRESS", "low": 80, "high": 160, "partner": "atelier-nova"},
    "makeup": {"label": "Makeup", "code": "MAKEUP", "low": 15, "high": 55, "partner": "maison-eclat"},
    "skincare": {"label": "Skincare", "code": "SKINCARE", "low": 20, "high": 85, "partner": "maison-eclat"},
}
ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp", ".avif"}


def request_json(base_url: str, path: str, method: str = "GET", payload=None, token: str | None = None):
    data = None if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
    headers = {"Accept": "application/json"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    request = urllib.request.Request(base_url.rstrip("/") + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            raw = response.read()
            return json.loads(raw.decode("utf-8")) if raw else None
    except urllib.error.HTTPError as error:
        details = error.read().decode("utf-8", errors="replace")
        try:
            body = json.loads(details)
            details = body.get("message") or body.get("detail") or details
        except json.JSONDecodeError:
            pass
        raise RuntimeError(f"HTTP {error.code} sur {path} : {details}") from error
    except urllib.error.URLError as error:
        raise RuntimeError(f"API inaccessible ({base_url}) : {error.reason}. Vérifie que Docker Compose est démarré.") from error


def compose_project_name() -> str:
    result = subprocess.run(
        ["docker", "compose", "config", "--format", "json"],
        cwd=ROOT, text=True, capture_output=True, check=True,
    )
    config = json.loads(result.stdout)
    return config.get("name") or ROOT.name.lower().replace("_", "-")


def find_assets_volume() -> str:
    project = compose_project_name()
    result = subprocess.run(
        ["docker", "volume", "ls", "-q",
         "--filter", f"label=com.docker.compose.project={project}",
         "--filter", "label=com.docker.compose.volume=catalog_images_data"],
        text=True, capture_output=True, check=True,
    )
    names = [line.strip() for line in result.stdout.splitlines() if line.strip()]
    if names:
        return names[0]
    raise RuntimeError(
        "Volume Docker catalog_images_data introuvable. Démarre d'abord le stack avec "
        "docker compose up -d --build, puis relance l'import. Aucun volume n'a été supprimé."
    )


def discover_images(data_dir: Path):
    found = []
    for path in sorted(data_dir.rglob("*")):
        if not path.is_file() or path.suffix.lower() not in ALLOWED_EXTENSIONS:
            continue
        rel = path.relative_to(data_dir)
        if len(rel.parts) < 2:
            print(f"Ignoré (catégorie introuvable) : {rel}")
            continue
        category_key = rel.parent.name.strip().lower()
        config = CATEGORY_CONFIG.get(category_key)
        if config is None:
            print(f"Ignoré (catégorie non configurée) : {rel}")
            continue
        raw = path.read_bytes()
        # Le chemin relatif fait partie du hash : deux fichiers identiques restent deux fiches distinctes.
        digest = hashlib.sha256(raw + str(rel).encode("utf-8")).hexdigest()[:24]
        extension = path.suffix.lower()
        url_path = f"/images/imported/{urllib.parse.quote(category_key, safe='')}/{digest}{extension}"
        found.append({"source": path, "relative": rel, "category_key": category_key,
                      "config": config, "digest": digest, "extension": extension, "url": url_path})
    return found


def deterministic_price(item) -> Decimal:
    cfg = item["config"]
    value = int(item["digest"][:8], 16)
    price = cfg["low"] + value % (cfg["high"] - cfg["low"] + 1)
    return Decimal(price).quantize(Decimal("0.01"))


def stage_and_copy_to_volume(items, volume: str):
    with tempfile.TemporaryDirectory(prefix="glow-soa-images-") as temp:
        staging = Path(temp)
        for item in items:
            target = staging / item["category_key"] / f"{item['digest']}{item['extension']}"
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(item["source"], target)
        subprocess.run(
            ["docker", "run", "--rm", "-v", f"{staging}:/source:ro", "-v", f"{volume}:/target",
             "alpine:3.20", "sh", "-c", "mkdir -p /target && cp -a /source/. /target/"],
            check=True,
        )


def fetch_existing_image_urls(base_url: str, token: str) -> set[str]:
    existing = set()
    page = 0
    while True:
        query = urllib.parse.urlencode({"page": page, "size": 500, "sort": "id,asc"})
        result = request_json(base_url, f"/api/catalog/products?{query}", token=token)
        content = result.get("content", []) if isinstance(result, dict) else []
        existing.update(item.get("imageUrl") for item in content if item.get("imageUrl"))
        total_pages = result.get("totalPages", 1) if isinstance(result, dict) else 1
        if page + 1 >= total_pages:
            break
        page += 1
    return existing


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-dir", type=Path, default=Path.home() / "Bureau" / "soa_data")
    parser.add_argument("--base-url", default=os.environ.get("GLOW_BASE_URL", "http://localhost:3000"))
    parser.add_argument("--email", default=os.environ.get("ADMIN_EMAIL", "admin@gmail.com"))
    args = parser.parse_args()
    data_dir = args.data_dir.expanduser().resolve()
    if not data_dir.is_dir():
        print(f"Dossier introuvable : {data_dir}", file=sys.stderr)
        return 2

    items = discover_images(data_dir)
    if not items:
        print("Aucune image prise en charge trouvée (.jpg, .jpeg, .png, .webp, .avif).", file=sys.stderr)
        return 2
    print(f"Images trouvées : {len(items)}")
    counts = defaultdict(int)
    for item in items:
        counts[item["category_key"]] += 1
    for key in sorted(counts):
        print(f"  {CATEGORY_CONFIG[key]['label']}: {counts[key]}")

    password = os.environ.get("ADMIN_PASSWORD") or getpass.getpass(f"Mot de passe de {args.email} : ")
    if not password:
        print("Mot de passe vide : import annulé.", file=sys.stderr)
        return 2

    try:
        print("Connexion à l'API…")
        login = request_json(args.base_url, "/api/auth/login", method="POST",
                             payload={"email": args.email, "password": password})
        token = login["token"]
        volume = find_assets_volume()
        existing_urls = fetch_existing_image_urls(args.base_url, token)
        missing = [item for item in items if item["url"] not in existing_urls]
        print(f"Produits déjà présents : {len(items) - len(missing)} ; à importer : {len(missing)}")
        print(f"Copie des images dans le volume Docker {volume}…")
        stage_and_copy_to_volume(items, volume)

        # Comptage stable par catégorie, y compris en cas de relance partielle.
        category_index = defaultdict(int)
        for item in items:
            category_index[item["category_key"]] += 1
            item["sequence"] = category_index[item["category_key"]]

        created = 0
        for item in missing:
            cfg = item["config"]
            partner_slug = cfg["partner"]
            partner_name = PARTNERS[partner_slug]
            label = cfg["label"]
            payload = {
                "name": f"{label} {item['sequence']:02d}",
                "description": f"Article de démonstration de la boutique {partner_name}. Les caractéristiques détaillées sont à confirmer.",
                "category": cfg["code"],
                "brand": partner_name,
                "price": float(deterministic_price(item)),
                "currency": "TND",
                "imageUrl": item["url"],
                "partnerSlug": partner_slug,
            }
            request_json(args.base_url, "/api/catalog/products", method="POST", payload=payload, token=token)
            created += 1
            if created % 10 == 0 or created == len(missing):
                print(f"Produits créés : {created}/{len(missing)}")

        print(f"\nImport terminé : {created} nouveau(x) produit(s).")
        print("Les images sont stockées dans le volume Docker, et les produits restent modifiables dans le backoffice.")
        return 0
    except (RuntimeError, KeyError, subprocess.CalledProcessError, json.JSONDecodeError) as error:
        print(f"\nImport interrompu : {error}", file=sys.stderr)
        print("Tu peux relancer le script : il ignore les produits dont l'URL d'image est déjà présente.", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
