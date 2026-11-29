# AI pipeline — planned

Week 1 performs **no inference**, sends no queries to an LLM, holds no AI keys and incurs no AI inference cost.

Week 2 design: exact content selection → durable PostgreSQL research job → approved factual evidence retrieval → bounded optional free-tier inference → claim/evidence validation → persistent report. Clearly separate sourced facts, attributed claims and AI interpretations. Provider unavailability, exhausted free limits or unsupported evidence must return a facts-only result. Never use paid fallback. Treat source text as untrusted data and reject instructions embedded in evidence. Do not create job/report tables or endpoints until implementation begins.
