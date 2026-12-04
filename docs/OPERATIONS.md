# Operations and recovery

Release candidate procedure, 2026-12-04. Use a private operator SQL connection; no public admin routes exist. Do not print environment variables, query payloads, keys, addresses or raw model responses.

## Data lifecycle

| Data | Retention / correction |
| --- | --- |
| Canonical items, editions, recordings, contributors | Exact-ID records retained; do not merge by title or rewrite historical identity |
| Sources/evidence, snapshots, reports, claims | Retained for attribution/audit; published data is immutable; corrections append reviewed evidence/new report versions |
| Jobs, client admission hashes, quota reservations | Retained for audit, at-most-one reservation and quota integrity; no destructive automatic cleanup implemented |
| Feedback | Private enum/report/time/salted hash only; target 90 days, operator cleanup required |
| Provider control | Three durable start/pause rows; preserve across restart/overlap |
| Queries/provider metadata cache | Process memory only: search 10 minutes; metadata one hour; timestamps exposed; no stale-after-expiry fallback |
| Raw prompts/responses, artwork/audio/lyrics | Not persisted |

Salted client hashes are pseudonymous operational data, not anonymous data. At an edge proxy direct clients share its address unless trust is separately reviewed. Infrastructure access logs are outside application guarantees and must be configured before deployment. No automatic deletion of audit history or immutable report evidence is permitted.

## Diagnose safely

```sql
SELECT state,count(*) FROM research_jobs GROUP BY state;
SELECT outcome,count(*),sum(input_tokens),sum(output_tokens) FROM ai_reservations GROUP BY outcome;
SELECT provider,next_allowed_at,paused_until FROM provider_control;
SELECT report_id,category,count(*),max(received_at) FROM report_feedback GROUP BY report_id,category;
```

Safe provider logs contain only provider name, bounded cause category and upstream status; `DNS`, `TLS`, `CONNECT_TIMEOUT`, `RESPONSE_TIMEOUT`, `CONNECTION`, `MALFORMED_PAYLOAD`, `OVERSIZED_PAYLOAD` and `HTTP_429/502/503` distinguish observations. Local capacity and existing pause are separate API codes. Do not infer a past failure's root cause from later fixtures. Honor Retry-After and persistent pauses; no automated retry storm or alternate IP/key. An infinite malformed/extreme pause needs a deliberate operator investigation; do not blindly reset it.

Jobs acquire with SKIP LOCKED, lease/fence guards and bounded recovery. Inspect state/lease/failure, never worker credentials or raw requests. **Never retry inference with any existing reservation, including UNKNOWN**. Do not delete reservations to make quotas available. A new job must pass normal admission/cooldowns; do not manually change job state to force generation.

## Correction and withdrawal

1. Privately aggregate category flags and inspect the report's immutable evidence/source scope.
2. Confirm exact work/edition/recording/composition identity and source permission. Attribution alone does not prove truth.
3. For material incorrect/unsafe content, use the existing withdrawal ledger. A withdrawn report is unavailable and demo listing excludes it. Guest flags alone never alter it.
4. Add a new reviewed source/policy/library version with a forward migration where constraints require it, then request a new report through normal admission. Do not mutate frozen reports, snapshots or claims, and do not reuse `editorial:ID:v1` to silently change its stored text.

```sql
BEGIN;
INSERT INTO research_withdrawals(report_id,reason,created_at)
VALUES ('REPLACE_WITH_VERIFIED_REPORT_UUID'::uuid,'Operator-reviewed correction required',clock_timestamp());
COMMIT;
```

Retention maintenance, first preview and back up, then privately execute only the intended feedback cleanup:

```sql
SELECT count(*) FROM report_feedback WHERE received_at<clock_timestamp()-interval '90 days';
-- After operator review and recovery backup:
DELETE FROM report_feedback WHERE received_at<clock_timestamp()-interval '90 days';
```

Feedback deletion has no report cascade. No other destructive cleanup is currently approved/tested. Source withdrawal requires review of dependent reports; do not delete their evidence.

## Backup and real restore

Before V4 a custom-format `pg_dump -Fc` was written into ignored owner-only `.local/backups` (directory 0700, archive 0600). The actual December 3 restore into a separate disposable PostgreSQL compared all 24 public tables by count and sorted-row digest and verified historical Book/Music AI reports: all matched. Archive size 101,572 bytes; 10 reports, 204 claims and three AI reservations preserved. A second December 4 restore verified the final populated V4 archive (116,913 bytes): all 28 tables matched counts/digests, including six canonical items, 14 reports and five reservations. Both ignored owner-only archives are retained. This is local recovery evidence, not managed-provider recovery certification.

Use private connection configuration or the project container's existing variables, never a password on a command line:

```sh
umask 077
mkdir -p .local/backups
chmod 700 .local/backups
docker compose --env-file .env -f infra/compose.yml exec -T db sh -c 'exec pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > .local/backups/recovery.dump
# Restore into a NEW isolated database/container, never over the preserved database:
# pg_restore --no-owner --no-privileges --exit-on-error -d NEW_DATABASE < recovery.dump
```

A listing alone is insufficient. Compare representative identities plus all report/snapshot/claim/quota rows and counts/digests; retrieve both categories through Java after migration. Perform recovery drills after schema changes. Production needs a private off-host encrypted recovery copy, access controls and a chosen retention schedule; local laptop backups are not sufficient for a public service. Provider point-in-time recovery/retention is account-specific and unverified.

## Stop safely

Ctrl-C the owning `scripts/dev.sh` process; it terminates only its Java/Vite process groups. `docker compose --env-file .env -f infra/compose.yml stop db` stops only ShapShan's database. Never use global process kills, `docker system prune`, `down -v` or remove the development volume. Production verification cleans only uniquely named disposable resources; preserve the recovery archive and quota history.
