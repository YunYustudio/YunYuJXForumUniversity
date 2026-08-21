#!/usr/bin/env bash
set -euo pipefail
repo_root="$(git rev-parse --show-toplevel)"
cd "$repo_root"
git apply --reverse --check --ignore-space-change --ignore-whitespace yunyucompus/DIFF_FILE.patch
git apply --reverse --ignore-space-change --ignore-whitespace yunyucompus/DIFF_FILE.patch
