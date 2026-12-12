"""Update the existing RNR entry in the Steel Sky launcher manifest."""
import argparse
import json
import re
from datetime import datetime, timezone
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("jar", type=Path)
    parser.add_argument("repository", help="GitHub owner/repository for the mod")
    args = parser.parse_args()
    version = re.fullmatch(r"rnr_fun_items-(\d+\.\d+\.\d+)\.jar", args.jar.name)
    if not version or not re.fullmatch(r"[\w.-]+/[\w.-]+", args.repository):
        parser.error("Expected a versioned RNR JAR and an owner/repository")
    with args.manifest.open(encoding="utf-8-sig") as file:
        data = json.load(file)
    entries = [item for item in data["mods"] if item["filename"].startswith("rnr_fun_items-")]
    if len(entries) != 1:
        parser.error("Expected exactly one RNR Fun Items entry")
    url = f"https://github.com/{args.repository}/releases/download/v{version[1]}/{args.jar.name}"
    update = dict(filename=args.jar.name, download_url=url, size=args.jar.stat().st_size)
    if all(entries[0].get(key) == value for key, value in update.items()):
        return
    entries[0].update(update)
    data["last_updated"] = datetime.now(timezone.utc).isoformat(timespec="seconds")
    args.manifest.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
