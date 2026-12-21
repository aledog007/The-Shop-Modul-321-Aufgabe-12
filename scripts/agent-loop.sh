#!/usr/bin/env bash
# Agent implements one task against a red test written by a human. Never commits.
# Usage: ./scripts/agent-loop.sh <service> <TestClass> "<task>"
# Example: ./scripts/agent-loop.sh cart-service CartServiceTest "reject quantity <= 0 with 400"
set -euo pipefail
svc="$1"; test="$2"; task="$3"
cd "$(git rev-parse --show-toplevel)/services/$svc"

[ "$(git branch --show-current)" != main ] || { echo "Not allowed on main"; exit 1; }
[ -z "$(git status --porcelain src/test)" ] || { echo "Commit the red test first"; exit 1; }
if ./mvnw -q test -Dtest="$test" > /dev/null 2>&1; then echo "$test is already green: write a test first"; exit 1; fi

claude -p "Follow ../../AGENTS.md. In $svc: $task. Make $test pass. Do not touch src/test. Do not commit." \
  --permission-mode acceptEdits --allowedTools "Read" "Edit" "Write" "Glob" "Grep" "Bash(./mvnw:*)"

[ -z "$(git status --porcelain src/test)" ] || { echo "Agent changed tests: rejected"; exit 1; }
./mvnw -q verify && echo "All green. Read the diff, then commit yourself."
