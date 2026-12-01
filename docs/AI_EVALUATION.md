# Week 2 evaluation

`evaluation/cases.jsonl` contains 40 distinct synthetic contract cases; normal Maven execution runs them through AiSelectionValidatorTest. Additional tests cover duplicate/non-string IDs, evidence eligibility, HTTP failures, quota concurrency and deterministic AI publication/cache reuse. Test output uses JUnit XML in target/surefire-reports and target/failsafe-reports. Command: `cd backend && ./mvnw verify`.

Cases cover ordinary selection, abstention, sparse evidence, ambiguous identities, edition scopes, unknown/cross-content IDs, unsupported metadata, fabricated quotations, celebrity associations, injection, unsafe strings and schema/type violations. They are synthetic and not human-reviewed factual accuracy judgments. Invalid examples are never published. Local contract validity and reference isolation are measured; semantic source truth, useful literary coverage and independent human review are not inferred from citation presence.

Live Groq evaluation is pending owner free-only confirmation and private credentials. No live-model token count or quality score is claimed. Optional AI organizes source values rather than creating free-text interpretations. Full release quality evaluation remains Week 4 work.

Observed 2026-12-01: all 40 dataset contract cases passed (eight accepted selections/abstentions; 32 rejected outputs). The broader backend suite passed 96 unit/provider and 31 PostgreSQL integration tests. Human factual accuracy, literary usefulness and live provider token usage remain unmeasured. JUnit XML is the machine-readable result format; synthetic fixture token counts are not provider-reported live usage.
