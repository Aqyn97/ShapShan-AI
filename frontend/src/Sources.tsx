import { Failure } from "./Failure";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { ExternalLink, ShieldCheck } from "lucide-react";
import { api, type Source } from "./api";
export function date(value: string) {
  return (
    new Date(value).toLocaleString("en-GB", {
      dateStyle: "medium",
      timeStyle: "short",
      timeZone: "UTC",
    }) + " UTC"
  );
}
function evidenceValue(value: unknown): string {
  return value === null
    ? "Not supplied by source"
    : Array.isArray(value)
      ? value.length
        ? value
            .map((v) => (typeof v === "object" ? JSON.stringify(v) : String(v)))
            .join(", ")
        : "Not supplied by source"
      : typeof value === "object"
        ? JSON.stringify(value)
        : String(value);
}
export function SourcePanel({ id }: { id: string }) {
  const sources = useQuery({
    queryKey: ["sources", id],
    queryFn: ({ signal }) =>
      api<Source[]>(`/content/${id}/sources`, { signal }),
  });
  return (
    <section className="sources-panel">
      <div className="section-heading">
        <ShieldCheck />
        <h2>The source trail</h2>
      </div>
      <p>
        Each record is attributed to its listed provider. Community metadata is
        source-supported, not independently verified.
      </p>
      {sources.isPending && <p role="status">Loading provenance…</p>}
      {sources.error && (
        <Failure error={sources.error} retry={() => void sources.refetch()} />
      )}
      {sources.data?.map((source) => (
        <details key={source.id}>
          <summary>
            <span>
              {source.provider === "EDITORIAL"
                ? "Project-authored context"
                : source.provider === "CURATED"
                  ? "Manually curated context"
                  : source.provider === "MUSICBRAINZ"
                    ? source.externalId.split(":")[0] + " record"
                    : source.provider === "WIKIDATA"
                      ? "Wikidata record"
                      : source.externalId.endsWith("A")
                        ? "Author record"
                        : source.externalId.endsWith("M")
                          ? "Edition record"
                          : "Work record"}{" "}
              · {source.externalId}
            </span>
          </summary>
          <a
            className="text-link source-link"
            href={source.url}
            target="_blank"
            rel="noreferrer"
          >
            {source.provider === "OPEN_LIBRARY"
              ? "View on Open Library"
              : source.provider === "MUSICBRAINZ"
                ? "View on MusicBrainz"
                : "View source documentation"}{" "}
            <ExternalLink size={14} />
          </a>
          <p className="small-label">
            {source.provider === "CURATED" ? "Reviewed" : "Retrieved"}{" "}
            {date(source.retrievedAt)}
          </p>
          <dl className="evidence-list">
            {source.evidence.map((e) => (
              <div key={e.field}>
                <dt>
                  {(
                    {
                      workId: "Open Library work",
                      editionId: "Open Library edition",
                      title: "Title",
                      firstPublication: "First publication",
                      authors: "Author identifiers",
                      authorId: "Open Library author",
                      name: "Name",
                      publicationDate: "Publication date",
                      languages: "Language codes",
                      publishers: "Publishers",
                      isbn13: "ISBN-13",
                    } as Record<string, string>
                  )[e.field] || e.field}
                </dt>
                <dd>{evidenceValue(e.value)}</dd>
              </div>
            ))}
          </dl>
          <p className="policy">
            Structured source-supported metadata ·{" "}
            <Link to="/methodology">Data methodology</Link>
          </p>
        </details>
      ))}
    </section>
  );
}
