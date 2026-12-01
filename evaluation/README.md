# Deterministic evaluation

`cases.jsonl` contains 40 synthetic book-related adversarial contract cases with explicit synthetic book scenarios and scoped allowed IDs. These are developer-authored machine checks, not human-reviewed book quality judgements. They test the constrained evidence-selection contract; no malformed example is published. Tests run in `AiSelectionValidatorTest` during normal Maven verification. Copy under test resources is the executable fixture; keep both files identical.

Actual human semantic review and live-model quality evaluation remain pending. Citation membership does not establish factual truth. Java renders approved snapshot values and the model cannot supply claims, quotations, URLs, summaries or recommendations. These tests do not measure comprehensive book understanding or production accuracy. No live inference occurs in CI.

Each case records implementing-agent review and date, requested work, permitted IDs and expected contract outcome. This review checks the fixture and oracle; it is not human literary review. Ambiguous-title/edition scenarios exercise reference scope only; exact canonical identity and cross-content constraints are separately verified in PostgreSQL integration tests.
