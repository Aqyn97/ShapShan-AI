# Public portfolio release: owner runbook

Current-state note (2026-12-14): GitHub reports the repository as public; the preparation observations below are dated December 4. Public application deployment, licensing and hosting-account decisions remain separate owner gates. See [FINAL_ACCEPTANCE_AUDIT.md](FINAL_ACCEPTANCE_AUDIT.md) for current verification.

Prepared 2026-12-04 for approved **1.0.0-rc.1**, implementation commit `d087580e41920aaf7fa7c5a3399978f9538913c8`, [successful hosted verification](https://github.com/Aqyn97/ShapShan-AI/actions/runs/47307858776). No public service, registry publication, visibility change, license grant or payment action has been performed. This document prepares those decisions; account contents, actual signup eligibility and public HTTPS behavior remain unverified.

## Owner actions in order

1. Complete the practical checks in HUMAN_REVIEW.md; record real findings privately and distinguish owner review from independent external review. The published-sample target is not already satisfied.
2. Choose whether this is a viewable portfolio with rights reserved or a reusable open-source project; select a license only if desired. Confirm rights to original contributions. Do not call unlicensed code open source.
3. Personally create/review the Free accounts below, accept their terms if acceptable and verify no payment method, trial credits or paid upgrade. Report a card requirement as a blocker; do not add a card.
4. Register the Open Library use case and resolve its single-IP condition before enabling hosted Book discovery. Confirm MusicBrainz non-commercial compatibility before enabling hosted Music discovery. Both providers remain off initially.
5. Explicitly authorize **public application deployment** with the exact hosting/database plan and provider flags. Repository visibility is a separate decision and is not needed to deploy from an authorized private repo.
6. After authorized deployment and external acceptance, decide separately whether to publish the repository and an RC prerelease. Do not publish a stable v1.0.0 or claim independent human accuracy prematurely.

## Current $0 candidate

Official pages rechecked December 4, 2026. These are advertised limits; the owner's dashboard and eligibility must match before creating resources.

| Candidate | Relevant current constraints | Owner billing check |
| --- | --- | --- |
| Render Hobby workspace + one **Free Web Service** | 0.1 CPU, 512 MB; 750 instance hours/workspace/calendar month; 15-minute idle sleep, about one-minute cold start; ephemeral disk; no Free persistent disk, shell or one-off jobs | Hobby $0; compute must explicitly say **Free**, not Starter. 5 GB included outbound bandwidth and 500 Starter pipeline minutes/month; no payment method. Exhaustion suspends services or pauses builds rather than buying overages when no payment method is attached |
| Neon **Free** project | 100 CU-hours/project/month, 1 GB/project and 20 GB account total; 5 GB/project transfer; 10 branches/project; compute can scale to zero after five minutes; no fixed expiry advertised | Free $0/no card/no time limit. Do not select Launch, Scale, trial credits, AI Gateway credits, replicas or paid add-ons. Compute/transfer exhaustion suspends/restricts service; storage growth operations fail at limits; no automatic free-tier data deletion is promised as a backup |

Sources: [Render compute](https://render.com/docs/compute-plans), [Free restrictions](https://render.com/docs/free), [billing behavior](https://render.com/docs/faq), [pipeline allowance](https://render.com/docs/build-pipeline), [Hobby limits](https://render.com/docs/new-workspace-plans), [Neon pricing](https://neon.com/pricing), [current plan/quota table](https://neon.com/docs/introduction/plans). The older indexed Neon 0.5 GB statement is superseded by the current December 1 plan page and pricing page, both specifying 1 GB.

**Availability constraints:** Render may suspend unusually heavy service-initiated traffic, including external databases/APIs. Other services in the workspace share allowances. Neon quotas cover the project, not each connection. The Java workers poll PostgreSQL every second while the process is awake; an idle browser does not imply an idle database. At fixed 0.25 CU, 100 CU-hours covers at most 400 active hours/month, below continuous 31-day operation. This is an arithmetic ceiling, not a measured hosting bill. Accept quota suspension; never bypass sleep with keep-alives or upgrade to preserve availability. Local 512 MiB verification is not a test of Render's 0.1 CPU or public load.

## Manual account setup: no public Render service yet

### Render

1. Open [Render signup](https://dashboard.render.com/register) yourself. Choose your own identity, complete verification and enable account MFA if available. Review [terms](https://render.com/terms) personally.
2. Use a personal **Hobby** workspace. In Billing verify the plan, no payment method, remaining free hours/bandwidth/build minutes and absence of paid services/add-ons. Use only the default Starter build tier; this build tier is distinct from the **paid Starter web compute** plan.
3. Under account Git Deployment Credentials/connected Git provider, authorize Render's GitHub app for **only Aqyn97/ShapShan-AI** if choosing a Git-backed deployment. Review requested permissions yourself. No organization-wide access is needed. [Git provider instructions](https://render.com/docs/git-provider).
4. Stop before **New Web Service → Deploy/Create** until you explicitly authorize public deployment. Creating a service begins its initial deployment; turning auto-deploy off does not make that first creation private or non-deploying.
5. If signup/service creation demands a card, charge, paid tier or terms you do not accept, stop and report the exact requirement without entering payment data. Public documentation cannot establish your account-specific eligibility.

### Neon

1. Open [Neon signup](https://console.neon.tech/signup) yourself; review its terms/privacy, verify the account and keep the organization on **Free** with no payment method. Do not connect a paid marketplace subscription.
2. When you approve creating the isolated database, create project `shapshan-portfolio`, select **PostgreSQL 17** if offered and a region close to your future Render region. If 17 is unavailable, report it before substituting another major version. Do not import any dump or clone another project.
3. Use a new root/main branch and database `shapshan_portfolio`, with a project-scoped login that owns this database/schema and can execute Flyway DDL/functions/triggers. Do not reuse another project's credentials. The current app runs Flyway and runtime queries with the same role; splitting those roles would require separate work.
4. Choose the smallest fixed compute (0.25 CU if the UI offers it), no replicas, and retain Free scale-to-zero. Confirm actual storage/transfer/compute allowances in the dashboard.
5. Click **Connect**, select the new database/role and disable **Connection pooling** for the displayed connection. Use the direct host, without `-pooler`: one service with five Hikari connections does not need a second pooler, and direct connections avoid session-lock/migration ambiguity. [Connection options](https://neon.com/docs/connect/connection-pooling).
6. Keep the generated password privately in a password manager or ignored owner-only release configuration. Do not paste it, its connection URL, a dashboard screenshot or an API key into chat/Git/issues. No Neon API key is needed for JDBC. A managed PG17 patch level is provider-controlled; verify the actual version after authorized connection.

## Provider compliance before enablement

### Open Library: real owner registration and unresolved egress condition

From [Open Library's current API page](https://openlibrary.org/developers/api), follow **Registering Your Application** to the official [registration form](https://docs.google.com/forms/d/1119CgdEWHtaAy2lOpUmtbe4S-w6xhJUin-nqP7Bl1XQ/viewform). The form asks for application URL, short description, private contact, User-Agent, APIs used, nature of use, and acknowledgments. Choose Personal or Academic only if accurate; do not claim Free & Open Source while no project license has been selected. The current form does not mark its application-URL field required: before launch leave it blank, or give the existing repository URL explicitly labeled private/not deployed. Add the actual service URL only after it is assigned; never invent one. Registration is not individual approval or an SLA. Do not request featuring the app without deciding to do so.

Suggested factual description: “Personal educational portfolio for human-initiated title, author and ISBN lookup; bounded factual metadata and cached exact-ID book reports; no bulk harvesting, covers, descriptions or book text; AI disabled publicly.” List search.json, work/author JSON and ISBN/edition lookup. Supply the operator contact privately and the app/version User-Agent privately; never copy the real contact into docs. Retain one-second application pacing, caching and Retry-After handling; the larger allowance for identified requests is not permission to increase this app's rate.

**Verified incompatibility requiring clarification:** the form asks the operator to agree to a single IP at a time. [Render documents](https://render.com/docs/outbound-ip-addresses) that a service may use any IP in shared regional ranges. A single Java instance and PostgreSQL pacing do not guarantee one egress IP. The owner must ask Open Library through its official support/contact route whether this ordinary shared-egress deployment is acceptable. Do not sign an acknowledgment you cannot satisfy. Keep `OPEN_LIBRARY_ENABLED=false` unless this condition is resolved. No paid dedicated IP, proxy, alternate IPs or rate-limit workaround is approved. A facts-only prepared Book demo can remain available meanwhile.

### MusicBrainz

Read the [API policy](https://musicbrainz.org/doc/MusicBrainz_API), [rate/User-Agent rules](https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting) and [data license](https://musicbrainz.org/doc/About/Data_License). Read-only lookup currently needs no API key or app registration; use a meaningful app/version/contact User-Agent and at most one request/second. Shared Render egress may inherit other tenants' IP throttling, so availability is not guaranteed and 503/backoff must remain visible.

The owner must confirm the actual personal educational, non-monetized use fits non-commercial API access. If employment/organizational use, advertising or other commercial intent makes this unclear, ask MetaBrainz through its official contact route before enabling; do not buy a plan. Core CC0 data permission and free API access are separate questions. Retain core-only storage: no supplementary tags/genres/ratings/annotations, lyrics/audio or third-party covers. Attribution and exact recording/composition/release links remain visible. Keep `MUSICBRAINZ_ENABLED=false` until this owner decision is complete.

## Exact deployment after explicit authorization

### Preferred path: build the existing production Dockerfile on Render

The existing local tag is not a registry publication. Render requires **linux/amd64** for prebuilt images; a local Apple-Silicon arm64 digest must not be entered as if it were a remotely pullable compatible artifact. The approved GitHub workflow already builds/verifies the existing Dockerfile on its Linux runner. The minimal path is Render building that same recipe; no new registry or infrastructure is necessary. [Docker deployments](https://render.com/docs/docker), [prebuilt requirements](https://render.com/docs/deploying-an-image).

After owner authorization:

1. Confirm the selected commit's CI is green. In Render select **New → Web Service → Git Provider**, choose only this repo, runtime **Docker**, branch `main`. Set name `shapshan-ai-portfolio` or an available variant, approved region, root directory blank/repository root, Dockerfile `./Dockerfile`, build context repository root. Select **Free** web compute; one service/instance. Use the existing Docker CMD/ENTRYPOINT, not npm dev or a separate frontend service. No disk, cron, background-worker service, paid pre-deploy job or extra database.
2. Set auto-deploy **Off**, preview environments **Off**, and health path `/api/v1/health`. For an existing service pin **Manual Deploy → Deploy a specific commit** to the reviewed SHA. For first creation ensure `main` still equals the reviewed head at the instant you click Deploy. Do not invent a Render Docker build command; Render uses the Dockerfile with BuildKit.
3. Enter the settings in `infra/production/render.env.example` individually in the **private Environment** panel. Enter `APP_PUBLIC_ORIGIN` literally as `${RENDER_EXTERNAL_URL}`: Spring resolves Render's built-in assigned HTTPS URL. This avoids guessing the service hostname; its exact production behavior is exercised by the local production harness. Use `PORT=10000`, `SPRING_PROFILES_ACTIVE=prod`, and leave forwarding strategy `none`.
4. Build the JDBC URL from the **direct host and database only**: `jdbc:postgresql://DIRECT_HOST:5432/shapshan_portfolio?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory`. Supply username/password separately. Never downgrade to `sslmode=require` or use a nonvalidating factory. Set `PRIVATE_DATABASE_CONFIRMED=true` only after checking the new separate project/database. Preserve the existing private development `.env` unchanged.
5. Set `DEMO_SEED_ENABLED=true`; `AI_ENABLED=false`, `AI_FREE_ONLY_CONFIRMED=false`; do not configure `GROQ_API_KEY`. Keep both discovery flags and optional Wikidata false initially. Do not import the development dump, jobs, admission hashes or quota reservations. The reviewed Book/Music JSON resources seed through Java/Flyway/normal research into **two new facts-only reports**; IDs are generated in the new database. Historical AI examples remain in their preserved development database and scoped review JSON; do not promise their old URLs in this new database.
6. Check the entire cost summary again, then click **Deploy** only under the explicit public-deployment authorization. The first click exposes a public origin. Flyway runs at startup; no separate paid job. Review redacted startup errors, never share full environment/credential output.
7. Wait for health and `/api/v1/demo/reports` to show two entries. If startup fails, fix the verified configuration or suspend the service; never disable TLS, migrations, source validation or limits, and never upgrade to fix a $0 resource failure.

If exact prebuilt-image reuse is preferred, it first requires an authorized accessible registry, a verified `linux/amd64` build and an immutable registry digest. None is published by this task. A registry upload, credentials/billing review and service creation need owner authorization. Do not upload the existing arm64 local image or use a mutable `latest` tag. Render must be able to pull the image again on restart; registry access must remain valid.

### External acceptance, rollback and operating limits

From an external browser after authorized deployment, verify the actual HTTPS origin/certificate, health, homepage, `/demo`, direct report routes, sources, refresh, mobile/keyboard behavior and headers/CSP. Confirm facts-only labels and zero new AI reservations. Privately check `pg_stat_ssl` for application connections, migration version 4, two seeded canonical categories and report persistence; no development quota/client history should exist. Restart the Render service and compare the saved report UUIDs/values. Revisit both demos during provider-disabled discovery; failures must be explicit, never empty fabricated results. If providers are separately approved, enable each independently and perform only a bounded title/author/ISBN or title/artist campaign with canonical reuse and backoff.

Reverse-proxy client identity is not certified: forwarded headers remain untrusted and users may share the proxy's direct-IP quotas. Verify this boundary before expanding traffic. Render-local read-only/capability guarantees are platform-specific; do not assume the loopback Compose security options are enforced by Render. No public penetration test or capacity guarantee has occurred.

Before schema-affecting releases take a private managed-database export with credentials in owner-only connection files, never shell arguments or Git. Restore into an isolated database and compare reports/evidence/quotas. Neon Free currently advertises six hours of instant restore, limited by change-history allowance; that is not a substitute for independent private recovery copies. Keep originals off the public repository and public release assets. For rollback, suspend/redeploy the prior available image/commit, preserve the database, and remember application rollback does not reverse Flyway migrations. Do not delete a managed project or development volume to retry.

## Licensing decision for portfolio use

A project license is not mandatory merely to show your own portfolio source or host your own application. Without a grant, rights remain reserved; GitHub's public-repository terms still allow viewing/forking. Public visibility is persistent exposure: existing clones/forks cannot be recalled. To describe the code as open source or permit normal reuse, choose a real license. [GitHub licensing guidance](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/licensing-a-repository).

| Owner objective | Option and consequence |
| --- | --- |
| Recruiters may inspect; no broad reuse grant | Keep no project license and retain the explicit README notice. Public viewing/forking still applies |
| Simple permissive reuse | [MIT](https://choosealicense.com/licenses/mit/): permits commercial reuse/modification/distribution while requiring notices |
| Permissive reuse with an explicit contributor patent grant | [Apache-2.0](https://choosealicense.com/licenses/apache-2.0/): additional notice/change obligations; no trademark license |
| Require shared source for redistributed derivatives | [GPL-3.0](https://choosealicense.com/licenses/gpl-3.0/): stronger distribution copyleft, not a general prohibition on commercial use |

MIT is a practical option if easy reuse is the goal; it is not applied here. Decide the grant's scope for original code, original artwork and editorial units, confirm authority to license contributions, and preserve dependency/provider notices. A project license cannot relicense third-party data or remove provider service conditions. Full locked frontend dependency notices ship at `/THIRD_PARTY_LICENSES.txt`; the build verifies their verbatim contents and versions. These mandatory upstream notices are independent of your original-code license decision. Maven Wrapper's Apache notices stay intact. Do not replace them or imply an original project license has already been selected.

## Ready-to-apply GitHub presentation: owner approval required

**Description:** `Source-linked Books and Music understanding with Java, React, PostgreSQL and constrained optional AI.`

**Topics:** `java`, `java21`, `spring-boot`, `postgresql`, `react`, `typescript`, `flyway`, `docker`, `musicbrainz`, `open-library`, `data-provenance`, `evidence-based-ai`.

**Website:** leave blank until an actual approved HTTPS deployment passes external verification. Never use localhost, an uncreated onrender hostname or a guessed URL.

**RC prerelease title:** `ShapShan AI 1.0.0-rc.1 — source-linked Books and Music`. Use the reviewed commit as target; mark **prerelease**, not stable/latest production release. Release body is in RELEASE_NOTES_1.0.0-rc.1.md. Before publication replace deployment/human-review status only with observed facts and attach only audited source/screenshots, never `.local`, backups, logs, private configs or image archives containing secrets. No tag/release is created by this preparation.

**Recruiter walkthrough (about three minutes):** open homepage, explain guest/no-account discovery and visible sources; select `/demo`, read Fantastic Mr Fox then Midnight City; expand attribution/evidence, show work/edition versus recording/composition scopes and explicit missing information; reload a report to show durable retrieval with no model call. Explain that public AI is disabled and examples are previously retrieved facts-only snapshots. Show architecture, lease/fence/quota design, real test evidence and limitations in README/PORTFOLIO. Demonstrate live discovery only if provider flags/compliance are approved and upstream is available; acknowledge outages without substituting fixtures. Do not call the app publicly deployed until its real URL is verified, or claim human-reviewed accuracy/production scale.

## Public privacy copy: owner decision before first exposure

The current `/privacy` page describes a local development application. That sentence is correct now and must be updated before an authorized public launch. The owner must first inspect the actual Render/Neon request-log fields, access controls and retention; the application does not control hosting-layer IP/query logging. Do not claim stack-wide absence of logs based only on Java's logging configuration. This is a remaining public-launch copy/privacy gate, not evidence of an existing public deployment.

Proposed replacement for the local-only sentence, **pending owner approval and actual provider settings**: “This personal portfolio demonstration uses Render for application hosting and a separate Neon PostgreSQL database for persisted metadata and operational records. These providers may process request and connection metadata under their own policies. Public AI is disabled. Please avoid submitting sensitive personal information.” Link the providers' actual privacy policies, retain the existing application-specific cache/hash/feedback disclosures, and state the owner's verified retention/correction contact procedure without exposing the private API operator email. Record the actual hosting-log retention separately; do not invent a period or independent compliance certification.

After approval, make only the necessary truthful copy/link update and rerun the relevant checks before exposing the service. Repository visibility, public application deployment and this operator privacy approval are separate decisions.
