"""Prepare a small, reviewable overlay for the launcher repository."""
import argparse
from pathlib import Path
from shutil import copyfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("deploy", type=Path, help="Original .github/workflows/deploy.yml")
parser.add_argument("output", type=Path, help="Empty staging directory")
args = parser.parse_args()
here = Path(__file__).resolve().parent
deploy = args.deploy.read_text(encoding="utf-8")
if deploy.count("\non:\n  push:") != 1 or "workflow_call:" in deploy:
    parser.error("Unexpected FTP workflow. Check its triggers first.")
if args.output.exists() and any(args.output.iterdir()):
    parser.error("Output must be empty")
directory = args.output / ".github" / "workflows"
directory.mkdir(parents=True, exist_ok=True)
trigger = """on:
  workflow_call:
    secrets:
      FTP_HOST:
        required: true
      FTP_USERNAME:
        required: true
      FTP_PASSWORD:
        required: true
  push:"""
deploy = deploy.replace("on:\n  push:", trigger)
deploy = deploy.replace("uses: actions/checkout@v4", "uses: actions/checkout@v4\n        with:\n          ref: main")
(directory / "deploy.yml").write_text(deploy, encoding="utf-8", newline="\n")
copyfile(here / "sync-rnr-fun-items.yml", directory / "sync-rnr-fun-items.yml")
copyfile(here.parent / "update_launcher_manifest.py", directory.parent / "update_launcher_manifest.py")
