import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { api } from "./api";
import type { Fact, Report } from "./Research";
import { Failure } from "./Failure";
interface Unit {
  evidenceId: string;
  text: string;
  kind: string;
  sourceUrl: string;
  retrievedAt: string;
  review: string;
}
interface Overview {
  quickUnderstanding: Unit[];
  documentedContext: Unit[];
  ideas: Unit[];
  suitability: Unit[];
  missingInformation: string[];
}
function Units({ items }: { items: Unit[] }) {
  return (
    <>
      {items.map((u) => (
        <article className="context-unit" key={u.evidenceId}>
          <p className="small-label">
            {u.kind === "EDITORIAL_SUGGESTION"
              ? "Project-authored editorial suggestion"
              : "Documented context · project-authored wording"}
          </p>
          <p>{u.text}</p>
          <a
            className="text-link"
            href={u.sourceUrl}
            target="_blank"
            rel="noreferrer"
          >
            Context source
          </a>
          <details>
            <summary>Attribution and review</summary>
            <p>{u.review}</p>
            <p>
              Source retrieved {u.retrievedAt}. Independent human review
              pending.
            </p>
          </details>
        </article>
      ))}
    </>
  );
}
function simple(f: Fact) {
  if (typeof f.value === "string" || typeof f.value === "number")
    return String(f.value);
  if (f.field === "artistCredits" && Array.isArray(f.value))
    return f.value
      .map((a) => String(a.creditedName) + String(a.joinPhrase || ""))
      .join("");
  if (Array.isArray(f.value) && f.value.every((v) => typeof v === "string"))
    return f.value.join(", ");
  return "Inspect source statement";
}
export function Understanding({ report }: { report: Report }) {
  const overview = useQuery({
    queryKey: ["understanding", report.id],
    queryFn: ({ signal }) =>
      api<Overview>(`/reports/${report.id}/understanding`, { signal }),
    retry: false,
  });
  const data = overview.data;
  const quick = Array.isArray(data?.quickUnderstanding)
    ? data.quickUnderstanding
    : [];
  const context = Array.isArray(data?.documentedContext)
    ? data.documentedContext
    : [];
  const ideas = Array.isArray(data?.ideas) ? data.ideas : [];
  const suggestions = Array.isArray(data?.suitability) ? data.suitability : [];
  const music = report.contentType === "MUSIC";
  const fields: Record<string, string> = music
    ? {
        artistCredits: "Main artist credits",
        durationMs: "Duration",
        disambiguation: "Recording distinction",
      }
    : {
        name: "Author",
        firstPublication: "Work publication",
        publicationDate: "Edition publication",
        publishers: "Edition publisher",
      };
  const essential = report.claims
    .filter(
      (f) =>
        fields[f.field] &&
        f.value !== null &&
        f.value !== "" &&
        !f.field.startsWith("editorial."),
    )
    .slice(0, 6);
  const missing = Array.isArray(data?.missingInformation)
    ? data.missingInformation
    : [
        "A contextual overview is not available for this snapshot. The detailed source trail is preserved.",
        music
          ? "No mood or audio analysis is asserted."
          : "No plot or literary interpretation is inferred from metadata.",
      ];
  return (
    <>
      <section
        className="understanding-lead"
        aria-labelledby="quick-understanding"
      >
        <p className="eyebrow">START HERE</p>
        <h2 id="quick-understanding">Quick understanding</h2>
        {overview.isPending ? (
          <p role="status">Preparing the source-linked overview…</p>
        ) : quick.length ? (
          <Units items={quick} />
        ) : (
          <p>
            This snapshot identifies{" "}
            {music
              ? "one exact recording"
              : "a book work and its selected publications"}
            . A contextual overview is unavailable; the essential information
            and original sources remain readable.
          </p>
        )}
      </section>
      <section className="sources-panel">
        <h2>Essential information</h2>
        <dl className="understanding-grid">
          {essential.map((f) => (
            <div key={f.id}>
              <dt>{fields[f.field]}</dt>
              <dd>
                {f.field === "durationMs" && typeof f.value === "number"
                  ? `${Math.floor(f.value / 60000)}:${String(Math.floor(f.value / 1000) % 60).padStart(2, "0")}`
                  : simple(f)}
              </dd>
              <dd>
                <a
                  className="text-link"
                  href={f.url}
                  target="_blank"
                  rel="noreferrer"
                >
                  Information source
                </a>
              </dd>
            </div>
          ))}
        </dl>
        {!essential.length && (
          <p>
            Inspect the detailed source statements below for available
            information.
          </p>
        )}
      </section>
      {!!context.length && (
        <section className="sources-panel">
          <h2>Documented context</h2>
          <Units items={context} />
        </section>
      )}
      {!!ideas.length && (
        <section className="sources-panel">
          <h2>Ideas and classifications</h2>
          <Units items={ideas} />
        </section>
      )}
      {!!suggestions.length && (
        <section className="sources-panel">
          <h2>
            {music ? "Listening context" : "Who might find this interesting"}
          </h2>
          <Units items={suggestions} />
        </section>
      )}
      <section className="state-box">
        <h2>Missing information</h2>
        {missing.map((text) => (
          <p key={text}>{text}</p>
        ))}
      </section>
    </>
  );
}
const categories = {
  INCORRECT_INFORMATION: "Incorrect information",
  WRONG_IDENTITY: "Wrong content identity",
  MISSING_INFORMATION: "Missing information",
  CONFUSING_EXPLANATION: "Confusing explanation",
  BROKEN_SOURCE: "Broken source",
};
export function Feedback({ reportId }: { reportId: string }) {
  const [category, setCategory] = useState("INCORRECT_INFORMATION");
  const send = useMutation({
    mutationFn: () =>
      api(`/reports/${reportId}/feedback`, {
        method: "POST",
        body: JSON.stringify({ category }),
      }),
  });
  return (
    <section className="feedback-panel">
      <h2>Help improve this report</h2>
      <p>
        Send a private category-only correction flag. No email or free text is
        collected. Flags do not modify the report.
      </p>
      {send.isSuccess ? (
        <p role="status">
          Feedback received. An operator can review it privately.
        </p>
      ) : (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            send.mutate();
          }}
        >
          <label htmlFor="report-feedback-category">Feedback category</label>
          <select
            id="report-feedback-category"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
          >
            {Object.entries(categories).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
          <button className="button" disabled={send.isPending}>
            Send feedback
          </button>
        </form>
      )}
      {send.error && <Failure error={send.error} retry={() => send.mutate()} />}
    </section>
  );
}
