import { Understanding, Feedback } from "./Understanding";
import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useMutation, useQuery } from "@tanstack/react-query";
import { api } from "./api";
interface Ticket {
  jobId: string | null;
  reportId: string | null;
  state: string;
}
interface Job {
  id: string;
  state: string;
  reportId: string | null;
  failure: string | null;
}
export interface Fact {
  id: string;
  field: string;
  value: unknown;
  url: string;
  category: string;
  policy: string;
  retrievedAt: string;
}
export interface Report {
  contentType?: "BOOK" | "MUSIC";
  id: string;
  contentId: string;
  title: string;
  version: number;
  generationMode: string;
  createdAt: string;
  limitation: string;
  claims: Fact[];
}
function factValue(value: unknown): string {
  if (value === null || value === undefined || value === "")
    return "Not supplied by source";
  if (Array.isArray(value))
    return value.length
      ? value.map(factValue).join("; ")
      : "Not supplied by source";
  if (typeof value === "object") {
    const data = value as Record<string, unknown>;
    if ("value" in data) return factValue(data.value);
    if (typeof data.id === "string") return "Wikidata " + data.id;
    if (typeof data.time === "string") return data.time;
    return JSON.stringify(value);
  }
  return String(value);
}
export function ResearchAction({
  contentId,
  contentType = "BOOK",
}: {
  contentId: string;
  contentType?: "BOOK" | "MUSIC";
}) {
  const navigate = useNavigate();
  const [ticket, setTicket] = useState<Ticket | null>(null);
  const submit = useMutation({
    mutationFn: (enrich: boolean) =>
      api<Ticket>("/research", {
        method: "POST",
        body: JSON.stringify({ contentId, enrich }),
      }),
    onSuccess: setTicket,
  });
  const job = useQuery({
    queryKey: ["research-job", ticket?.jobId],
    queryFn: ({ signal }) =>
      api<Job>("/research/jobs/" + ticket!.jobId, { signal }),
    enabled: !!ticket?.jobId && !ticket.reportId,
    refetchInterval: (q) =>
      q.state.status === "error" ||
      (q.state.data && ["COMPLETED", "FAILED"].includes(q.state.data.state))
        ? false
        : 2000,
    retry: false,
  });
  const report = ticket?.reportId || job.data?.reportId;
  useEffect(() => {
    if (report) navigate("/reports/" + report);
  }, [report, navigate]);
  const state = job.data?.state || ticket?.state;
  const busy =
    submit.isPending || (!!state && !["COMPLETED", "FAILED"].includes(state));
  return (
    <section className="future-strip small">
      <div>
        <p className="eyebrow">
          {contentType === "MUSIC" ? "MUSIC INTELLIGENCE" : "BOOK INTELLIGENCE"}
        </p>
        <h2>Follow the evidence.</h2>
        <p>
          Create a persistent facts-only research report. Unsupported summaries
          and interpretations are omitted. No AI key is required.
        </p>
        <button
          className="button primary"
          disabled={busy}
          onClick={() => submit.mutate(false)}
        >
          {busy
            ? "Research in progress…"
            : contentType === "MUSIC"
              ? "Research this recording"
              : "Research this book"}
        </button>
        <button
          className="button"
          disabled={busy}
          onClick={() => submit.mutate(true)}
        >
          Organize approved context with AI
        </button>
        {state && (
          <p role="status" aria-live="polite">
            {(
              {
                QUEUED: "Waiting to begin",
                FETCHING: "Collecting available evidence",
                GENERATING: "Organizing approved context",
                VALIDATING: "Checking source references",
                COMPLETED: "Report ready",
                FAILED: "Research could not finish",
              } as Record<string, string>
            )[state] || "Research in progress"}
            {state === "FAILED" ? ": " + job.data?.failure : ""}
          </p>
        )}
        {job.error && (
          <button className="button" onClick={() => void job.refetch()}>
            Retry status
          </button>
        )}
        {(submit.error || job.error) && (
          <p role="alert">{(submit.error || job.error)?.message}</p>
        )}
      </div>
    </section>
  );
}
export function ResearchReportPage() {
  const { id } = useParams();
  const report = useQuery({
    queryKey: ["report", id],
    queryFn: ({ signal }) => api<Report>("/reports/" + id, { signal }),
    retry: false,
  });
  if (report.isPending)
    return (
      <section className="page-section">
        <h1 tabIndex={-1} className="page-title">
          Opening research
        </h1>
        <p role="status">Loading published evidence…</p>
      </section>
    );
  if (report.error)
    return (
      <section className="page-section">
        <h1 tabIndex={-1} className="page-title">
          Report unavailable
        </h1>
        <p role="alert">{report.error.message}</p>
        <button className="button" onClick={() => void report.refetch()}>
          Try again
        </button>
      </section>
    );
  const r = report.data;
  return (
    <article className="page-section">
      <Link
        className="back-link"
        to={(r.contentType === "MUSIC" ? "/music/" : "/books/") + r.contentId}
      >
        {r.contentType === "MUSIC" ? "Back to recording" : "Back to book"}
      </Link>
      <div className="report-art" aria-hidden="true">
        <span>Ideas, with a source.</span>
      </div>
      <p className="eyebrow">PUBLISHED RESEARCH · VERSION {r.version}</p>
      <h1 tabIndex={-1} className="page-title">
        {r.title}
      </h1>
      <p className="supported-badge">
        {r.generationMode === "FACTS_ONLY"
          ? "Facts-only report"
          : "AI-organized evidence"}
      </p>
      <p>
        Generated{" "}
        {new Date(r.createdAt).toLocaleString("en-GB", { timeZone: "UTC" })} UTC
      </p>
      {r.limitation.startsWith("Synthetic deterministic AI fixture") && (
        <p className="state-box">
          Synthetic deterministic AI fixture; no live inference.
        </p>
      )}
      <Understanding report={r} />
      <details className="state-box report-boundaries">
        <summary>How this report was prepared</summary>
        <h2>Evidence boundaries</h2>
        <p>
          {r.limitation.replace(
            "Synthetic deterministic AI fixture; no live inference. ",
            "",
          )}
        </p>
        <p>
          Source-supported information is attributed, not independently
          verified.
        </p>
      </details>
      <details className="detailed-evidence">
        <summary>Inspect all source-supported facts</summary>
        {r.contentType === "MUSIC" ? (
          <MusicFacts facts={r.claims} />
        ) : (
          <section className="sources-panel">
            <h2>Source-supported facts</h2>
            <div className="research-facts">
              {r.claims.map((fact, i) => (
                <article
                  className="edition"
                  id={"claim-" + fact.id}
                  key={fact.id}
                >
                  <p className="small-label">
                    {fact.url.includes("/books/")
                      ? "Edition metadata"
                      : fact.url.includes("/authors/")
                        ? "Author metadata"
                        : fact.category === "CONTEXT"
                          ? "Curated context"
                          : fact.category === "CLASSIFICATION"
                            ? "Documented classification"
                            : "Work metadata"}
                  </p>
                  <h3>
                    {(
                      {
                        title: "Title",
                        name: "Author",
                        firstPublication: "First publication",
                        publicationDate: "Edition publication",
                        isbn13: "ISBN-13",
                        publishers: "Publisher",
                        languages: "Language codes",
                        workId: "Work identifier",
                        editionId: "Edition identifier",
                        authorId: "Author identifier",
                        authors: "Author references",
                        P31: "Work classification",
                        P136: "Genre classification",
                        P921: "Documented subject",
                        P364: "Original language",
                        P577: "Publication statement",
                        P166: "Documented award",
                        identityContext: "Work and edition context",
                      } as Record<string, string>
                    )[fact.field] || fact.field.replace(/([A-Z])/g, " $1")}
                  </h3>
                  <p className="research-value">{factValue(fact.value)}</p>
                  {fact.category === "CLASSIFICATION" && (
                    <details className="statement-details">
                      <summary>Statement data and references</summary>
                      <pre>{JSON.stringify(fact.value, null, 2)}</pre>
                    </details>
                  )}
                  <a
                    className="text-link"
                    href={fact.url}
                    target="_blank"
                    rel="noreferrer"
                  >
                    Source {i + 1} · Inspect evidence
                  </a>
                  <p className="small-label">
                    {fact.category} ·{" "}
                    {fact.category === "CONTEXT" ? "Reviewed" : "Retrieved"}{" "}
                    {new Date(fact.retrievedAt).toISOString()}
                  </p>
                </article>
              ))}
            </div>
          </section>
        )}
      </details>
      <Feedback reportId={r.id} />
      {!r.claims.length && (
        <p>No eligible evidence was available for publication.</p>
      )}
    </article>
  );
}

function musicValue(fact: Fact) {
  if (fact.field === "artistCredits" && Array.isArray(fact.value))
    return fact.value
      .map((a) => String(a.creditedName) + String(a.joinPhrase || ""))
      .join("");
  if (fact.field === "compositionLinks" && Array.isArray(fact.value))
    return fact.value.length
      ? fact.value.map((w) => String(w.title || w.id)).join("; ")
      : "No composition link supplied";
  return factValue(fact.value);
}
function MusicFacts({ facts }: { facts: Fact[] }) {
  const groups = new Map<string, { scope: string; values: Fact[] }>();
  for (const fact of facts) {
    const scope = fact.url.includes("/recording/")
      ? "Recording"
      : fact.url.includes("/work/")
        ? "Composition"
        : fact.url.includes("/release-group/")
          ? "Release group"
          : fact.url.includes("/release/")
            ? "Release"
            : "Curated context";
    groups.set(fact.url, {
      scope,
      values: [...(groups.get(fact.url)?.values || []), fact],
    });
  }
  return (
    <>
      {[...groups].map(([url, { scope, values }]) => (
        <section className="sources-panel" key={url}>
          <h2>{scope} evidence</h2>
          <p className="small-label">
            {(values.find((f) =>
              [
                "title",
                "workTitle",
                "releaseTitle",
                "releaseGroupTitle",
              ].includes(f.field),
            )?.value as string) || "Source entity"}{" "}
            · {url.split("/").at(-1)}
          </p>
          <div className="research-facts">
            {values.map((fact) => {
              const credit =
                fact.field.startsWith("credit.") &&
                typeof fact.value === "object" &&
                fact.value !== null
                  ? (fact.value as Record<string, unknown>)
                  : null;
              const labels: Record<string, string> = {
                recordingId: "Recording MBID",
                title: "Recording title",
                durationMs: "Duration in milliseconds",
                disambiguation: "Recording disambiguation",
                artistCredits: "Primary artist credits",
                compositionLinks: "Recording-to-composition links",
                workId: "Composition MBID",
                workTitle: "Composition title",
                releaseId: "Release MBID",
                releaseTitle: "Release title",
                releaseDate: "Release date · provider precision",
                releaseGroupTitle: "Release group title",
                releaseGroupId: "Release group MBID",
                releaseGroupType: "Release group type",
                coverage: "Collection coverage",
                musicIdentityContext: "Recording and credit scope",
              };
              return (
                <article
                  className="edition"
                  id={"claim-" + fact.id}
                  key={fact.id}
                >
                  <p className="small-label">{scope} · source-supported</p>
                  <h3>
                    {credit
                      ? String(credit.role)
                      : labels[fact.field] || fact.field}
                  </h3>
                  <p className="research-value">
                    {credit
                      ? String(credit.artistName) +
                        " · " +
                        String(credit.scope).toLowerCase() +
                        "-level credit"
                      : musicValue(fact)}
                  </p>
                  {typeof fact.value === "object" && fact.value !== null && (
                    <details className="statement-details">
                      <summary>Full scoped statement</summary>
                      <pre>{JSON.stringify(fact.value, null, 2)}</pre>
                    </details>
                  )}
                  <a
                    className="text-link"
                    href={fact.url}
                    target="_blank"
                    rel="noreferrer"
                  >
                    Inspect {scope.toLowerCase()} source
                  </a>
                  <p className="small-label">
                    {fact.policy.startsWith("CURATED")
                      ? "Reviewed"
                      : "Retrieved"}{" "}
                    {fact.retrievedAt}
                  </p>
                </article>
              );
            })}
          </div>
        </section>
      ))}
    </>
  );
}
