#!/usr/bin/env bash
# Checks that a running back end stores data and can read it back.
# Usage: deploy/verify-live.sh https://your-backend.onrender.com
# Creates one throwaway user (verify-<time>@example.com), saves a job, reads it back.
set -euo pipefail
API="${1:?give the back-end URL}"
EMAIL="verify-$(date +%s)@example.com"
PASS='Verify#2026x'
say() { printf '%s\n' "$*"; }
say "1. Health:"; curl -sf "$API/api/health"; echo
say "2. Register $EMAIL"
TOKEN=$(curl -sf -X POST "$API/api/auth/register" -H 'Content-Type: application/json' \
  -d "{\"name\":\"Verify Bot\",\"email\":\"$EMAIL\",\"password\":\"$PASS\",\"confirmPassword\":\"$PASS\"}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
JOB=$(curl -sf "$API/api/jobs?q=barista&size=1" | python3 -c 'import json,sys; print(json.load(sys.stdin)["results"][0]["job"]["id"])')
say "3. Save job $JOB"
curl -sf -X POST "$API/api/saved-jobs/$JOB" -H "Authorization: Bearer $TOKEN" >/dev/null
say "4. Log in again (new token) and read the saved list back:"
TOKEN2=$(curl -sf -X POST "$API/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASS\"}" | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
curl -sf "$API/api/saved-jobs" -H "Authorization: Bearer $TOKEN2" | python3 -c '
import json,sys; d=json.load(sys.stdin); print("   saved jobs:", len(d)); assert any(x["jobId"]=="'"$JOB"'" for x in d), "saved job missing"'
say "OK: the user and the saved job were stored and read back."
