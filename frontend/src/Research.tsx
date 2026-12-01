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
interface Fact {
  id: string;
  field: string;
  value: unknown;
  url: string;
  category: string;
  policy: string;
  retrievedAt: string;
}
interface Report {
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
  if (value === null || value === undefined) return "Not supplied by source";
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
export function ResearchAction({ contentId }: { contentId: string }) {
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
        <p className="eyebrow">BOOK INTELLIGENCE</p>
        <h2>Follow the evidence.</h2>
        <p>
          Create a persistent facts-only research report. Unsupported summaries
          and themes are omitted. No AI key is required.
        </p>
        <button
          className="button primary"
          disabled={busy}
          onClick={() => submit.mutate(false)}
        >
          {busy ? "Research in progress…" : "Research this book"}
        </button>
        <button
          className="button"
          disabled={busy}
          onClick={() => submit.mutate(true)}
        >
          Try eligible AI organization
        </button>
        {state && (
          <p role="status" aria-live="polite">
            {state.replaceAll("_", " ")}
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
      <Link className="back-link" to={"/books/" + r.contentId}>
        Back to book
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
          : "AI-organized evidence · Java-rendered facts"}
      </p>
      <p>
        Generated{" "}
        {new Date(r.createdAt).toLocaleString("en-GB", { timeZone: "UTC" })} UTC
      </p>
      <section className="state-box">
        <h2>Evidence boundaries</h2>
        <p>{r.limitation}</p>
        <p>
          Source-supported information is attributed, not independently
          verified.
        </p>
      </section>
      <section className="sources-panel">
        <h2>Source-supported facts</h2>
        <div className="research-facts">
          {r.claims.map((fact, i) => (
            <article className="edition" id={"claim-" + fact.id} key={fact.id}>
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
      {!r.claims.length && (
        <p>No eligible evidence was available for publication.</p>
      )}
    </article>
  );
}
