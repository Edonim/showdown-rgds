#!/usr/bin/env python3
"""Builds the offline "ShowdownSprites" pack used by the Classic 2D sprite style.

The animated 2D (Gen 5 style) sprites come from the PokeAPI/sprites repository on GitHub
(sprites/pokemon/other/showdown). They are numbered by Pokedex id there, so this script renames them to the
Showdown sprite ids that the app asks for (garchomp.gif, charizard-megax.gif, ...).

Usage:
    python3 tools/build_sprite_pack.py --out ~/Desktop               # everything, about 540 MB
    python3 tools/build_sprite_pack.py --out ~/Desktop --no-shiny    # about 270 MB
    python3 tools/build_sprite_pack.py --out ~/Desktop --max-dex 649 # only Gen 1-5

Then copy the resulting "ShowdownSprites" folder to the root of the phone's internal storage or of the SD card.
The script can be interrupted and restarted: files that were already downloaded are skipped.
"""
import argparse
import json
import re
import sys
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

INDEX_URL = "https://raw.githubusercontent.com/PokeAPI/api-data/master/data/api/v2/pokemon/index.json"
SPRITE_ROOT = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/showdown/"
VARIANTS = [  # (url folder, pack folder, is_shiny)
    ("", "ani", False),
    ("back/", "ani-back", False),
    ("shiny/", "ani-shiny", True),
    ("back/shiny/", "ani-back-shiny", True),
]


def flat(text):
    return re.sub(r"[^a-z0-9]", "", text.lower())


def fetch(url, retries=4):
    last = None
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "showdown-sprite-pack"}), timeout=60) as response:
                return response.read()
        except urllib.error.HTTPError as error:
            if error.code == 404:
                return None
            last = error
        except Exception as error:  # network hiccup, retry
            last = error
    raise RuntimeError(f"{url}: {last}")


def showdown_ids(entries):
    """Maps PokeAPI pokemon id -> Showdown sprite id (species ids and forme ids)."""
    species = {}
    for entry in entries:
        pid = int(entry["url"].rstrip("/").split("/")[-1])
        if pid < 10000:
            species[entry["name"]] = pid
    prefixes = sorted(species, key=len, reverse=True)
    result = {}
    for entry in entries:
        name = entry["name"]
        pid = int(entry["url"].rstrip("/").split("/")[-1])
        if pid < 10000:
            result[pid] = flat(name)
            continue
        base = next((p for p in prefixes if name.startswith(p + "-")), None)
        if base is None:
            continue
        result[pid] = f"{flat(base)}-{flat(name[len(base) + 1:])}"
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--out", default=".", help="folder in which ShowdownSprites/ is created")
    parser.add_argument("--no-shiny", action="store_true")
    parser.add_argument("--max-dex", type=int, default=0, help="only species up to this Pokedex number (formes of them included)")
    parser.add_argument("--no-formes", action="store_true")
    parser.add_argument("--limit", type=int, default=0, help="only the first N sprites (for testing)")
    parser.add_argument("--workers", type=int, default=8)
    args = parser.parse_args()

    entries = json.loads(fetch(INDEX_URL))["results"]
    ids = showdown_ids(entries)
    species_by_name = {e["name"]: int(e["url"].rstrip("/").split("/")[-1]) for e in entries}
    base_dex = {}
    for entry in entries:
        pid = int(entry["url"].rstrip("/").split("/")[-1])
        if pid >= 10000:
            base = next((p for p in sorted(species_by_name, key=len, reverse=True) if species_by_name[p] < 10000 and entry["name"].startswith(p + "-")), None)
            if base:
                base_dex[pid] = species_by_name[base]
    selected = []
    for pid in sorted(ids):
        dex = pid if pid < 10000 else base_dex.get(pid, 0)
        if args.max_dex and dex > args.max_dex:
            continue
        if args.no_formes and pid >= 10000:
            continue
        selected.append(pid)
    if args.limit:
        selected = selected[: args.limit]

    root = Path(args.out).expanduser() / "ShowdownSprites" / "sprites"
    jobs = []
    for pid in selected:
        for folder, pack_folder, shiny in VARIANTS:
            if shiny and args.no_shiny:
                continue
            target = root / pack_folder / f"{ids[pid]}.gif"
            if not (target.is_file() and target.stat().st_size > 0):
                jobs.append((f"{SPRITE_ROOT}{folder}{pid}.gif", target))

    print(f"{len(selected)} sprites per variant, {len(jobs)} files to download into {root.parent}")
    done = missing = failed = 0
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = {pool.submit(fetch, url): (url, target) for url, target in jobs}
        for count, future in enumerate(as_completed(futures), 1):
            url, target = futures[future]
            try:
                data = future.result()
            except Exception as error:
                failed += 1
                print("failed:", error, file=sys.stderr)
                continue
            if data is None:
                missing += 1
            else:
                target.parent.mkdir(parents=True, exist_ok=True)
                tmp = target.with_suffix(".part")
                tmp.write_bytes(data)
                tmp.replace(target)
                done += 1
            if count % 200 == 0:
                print(f"  {count}/{len(jobs)}")
    total = sum(f.stat().st_size for f in root.rglob("*.gif")) / 1048576 if root.exists() else 0
    print(f"done: {done} downloaded, {missing} not available upstream, {failed} failed, pack size {total:.0f} MB")
    if failed:
        print("Run the script again to retry the failed files.")


if __name__ == "__main__":
    main()
