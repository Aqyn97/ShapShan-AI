import { Failure } from "./Failure";
import { useState, type FormEvent } from "react";
import {
  Link,
  useNavigate,
  useParams,
  useSearchParams,
  useLocation,
} from "react-router-dom";
import { useQuery, useMutation } from "@tanstack/react-query";
import { api } from "./api";
import { ResearchAction } from "./Research";
import { SourcePanel } from "./Sources";
export interface ArtistCredit {
  artistId: string;
  artistName: string;
  creditedName: string;
  joinPhrase: string;
}
interface Release {
  id: string;
  title: string;
  date: string | null;
  releaseGroupId: string | null;
  releaseGroupTitle: string | null;
  primaryType: string | null;
}
interface Work {
  id: string;
  title: string | null;
  performance: Record<string, unknown>;
}
interface Credit {
  scope: "RECORDING" | "WORK" | "RELEASE";
  entityId: string;
  artistId: string;
  artistName: string;
  role: string;
  direction: string;
  sourceCredit: string;
  targetCredit: string;
  attributes: string[];
  attributeValues: Record<string, string>;
  attributeCredits: Record<string, string>;
  begin: string | null;
  end: string | null;
}
export interface Recording {
  id: string;
  contentType: "MUSIC";
  recordingId: string;
  title: string;
  durationMs: number | null;
  disambiguation: string | null;
  artistCredits: ArtistCredit[];
  works: Work[];
  releases: Release[];
  credits: Credit[];
  coverage: string[];
  retrievedAt: string;
}
interface Candidate {
  recordingId: string;
  title: string;
  durationMs: number | null;
  disambiguation: string | null;
  artistCredits: ArtistCredit[];
  releases: Release[];
}
interface Results {
  retrievedAt?: string;
  contentType: "MUSIC";
  results: Candidate[];
  total: number;
  page: number;
  size: number;
}
export function artistLine(credits: ArtistCredit[]) {
  return credits.length
    ? credits.map((a) => a.creditedName + a.joinPhrase).join("")
    : "Artist credit unavailable";
}
export function duration(value: number | null) {
  return value === null
    ? "Duration unavailable"
    : `${Math.floor(value / 60000)}:${String(Math.floor(value / 1000) % 60).padStart(2, "0")}`;
}
function MusicArt() {
  return (
    <div className="music-art" aria-hidden="true">
      <div className="vinyl-disc" />
      <span>THE DETAILS BEHIND THE SOUND</span>
    </div>
  );
}
export function MusicSearchForm() {
  const [params] = useSearchParams();
  const [q, setQ] = useState(params.get("q") || "");
  const [artist, setArtist] = useState(params.get("artist") || "");
  const [size, setSize] = useState(params.get("size") || "10");
  const navigate = useNavigate();
  const [error, setError] = useState("");
  function submit(e: FormEvent) {
    e.preventDefault();
    if (!q.trim() && !artist.trim()) {
      setError("Enter a song title or artist name.");
      return;
    }
    setError("");
    navigate(
      "/music/search?" +
        new URLSearchParams({ q: q.trim(), artist: artist.trim(), size }),
    );
  }
  return (
    <form className="search-form" aria-label="Music search" onSubmit={submit}>
      {error && <p role="alert">{error}</p>}
      <div className="search-controls">
        <label className="query-input music-query">
          Song title
          <input
            aria-label="Song title"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            maxLength={200}
            placeholder="A song you want to understand…"
          />
        </label>
        <button className="button primary" type="submit">
          Search music
        </button>
      </div>
      <label className="author-filter">
        Artist <span>(optional; artist-only search is supported)</span>
        <input
          aria-label="Artist name"
          value={artist}
          onChange={(e) => setArtist(e.target.value)}
          maxLength={200}
          placeholder="e.g. M83"
        />
      </label>
      <label className="author-filter">
        Results per page
        <select
          aria-label="Results per page"
          value={size}
          onChange={(e) => setSize(e.target.value)}
        >
          <option value="3">3</option>
          <option value="10">10</option>
          <option value="20">20</option>
        </select>
      </label>
    </form>
  );
}
export function MusicResults() {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") || "",
    artist = params.get("artist") || "",
    page = Number(params.get("page") || 1),
    size = Number(params.get("size") || 10);
  const location = useLocation();
  const navigate = useNavigate();
  const results = useQuery({
    queryKey: ["music-search", q, artist, page, size],
    queryFn: ({ signal }) =>
      api<Results>(
        "/music/search?" +
          new URLSearchParams({
            q,
            artist,
            page: String(page),
            size: String(size),
          }),
        { signal },
      ),
    enabled: !!(q.trim() || artist.trim()),
    retry: false,
  });
  const selection = useMutation({
    mutationFn: (recordingId: string) =>
      api<{ id: string }>("/catalog/music/resolve", {
        method: "POST",
        body: JSON.stringify({ recordingId }),
      }),
    onSuccess: (data) =>
      navigate("/music/" + data.id, {
        state: { from: location.pathname + location.search },
      }),
  });
  function move(next: number) {
    const p = new URLSearchParams(params);
    p.set("page", String(next));
    setParams(p);
  }
  return (
    <section className="page-section">
      <Link className="back-link" to="/?category=MUSIC">
        Discover music
      </Link>
      <p className="eyebrow">RECORDINGS, WITH CONTEXT</p>
      <h1 tabIndex={-1} className="page-title">
        Find the recording you mean.
      </h1>
      <MusicSearchForm key={q + "|" + artist + "|" + size} />
      <p className="supporting-copy">
        Recording identities distinguish covers, edits and performances. Search
        order is not popularity. Select an exact candidate; ShapShan does not
        stream audio.
      </p>
      {results.isFetching && <p role="status">Searching MusicBrainz…</p>}
      {results.error && (
        <Failure error={results.error} retry={() => void results.refetch()} />
      )}
      {selection.error && (
        <Failure
          error={selection.error}
          retry={() => selection.mutate(selection.variables!)}
        />
      )}
      {results.data && !results.data.results.length && (
        <p className="state-box">No matching recordings on this page.</p>
      )}
      {results.data?.retrievedAt && (
        <p className="small-label">
          Provider snapshot retrieved {results.data.retrievedAt}. Cached for up
          to 10 minutes; persisted reports have their own original source dates.
        </p>
      )}
      <div className="music-results">
        {results.data?.results.map((r) => (
          <article className="music-result" key={r.recordingId}>
            <MusicArt />
            <div>
              <p className="small-label">MUSICBRAINZ RECORDING</p>
              <h2>{r.title}</h2>
              <p>{artistLine(r.artistCredits)}</p>
              <p>{duration(r.durationMs)}</p>
              <p>{r.disambiguation || "No version disambiguation supplied"}</p>
              {r.releases.map((x) => (
                <p className="small-label" key={x.id}>
                  {x.title} · {x.date || "Date unavailable"}
                </p>
              ))}
              <details>
                <summary>Exact identity</summary>
                <code>{r.recordingId}</code>
              </details>
              <button
                className="button primary"
                disabled={selection.isPending}
                onClick={() => selection.mutate(r.recordingId)}
              >
                Explore recording: {r.title}
              </button>
            </div>
          </article>
        ))}
      </div>
      {results.data && (
        <nav className="pagination" aria-label="Music pages">
          <button
            className="button"
            disabled={page <= 1}
            onClick={() => move(page - 1)}
          >
            Previous
          </button>
          <span>
            Page {page} · {results.data.total} provider matches
          </span>
          <button
            className="button"
            disabled={page >= 100 || page * size >= results.data.total}
            onClick={() => move(page + 1)}
          >
            Next
          </button>
        </nav>
      )}
    </section>
  );
}
export function MusicDetailsPage() {
  const { id } = useParams();
  const location = useLocation();
  const result = useQuery({
    queryKey: ["music", id],
    queryFn: ({ signal }) => api<Recording>("/content/" + id, { signal }),
    retry: false,
  });
  if (result.isPending)
    return (
      <section className="page-section">
        <h1 tabIndex={-1}>Opening recording</h1>
        <p role="status">Loading source-supported metadata…</p>
      </section>
    );
  if (result.error)
    return (
      <section className="page-section">
        <h1 tabIndex={-1}>Recording unavailable</h1>
        <p role="alert">{result.error.message}</p>
      </section>
    );
  const r = result.data;
  if (r.contentType !== "MUSIC")
    return (
      <section className="page-section">
        <h1>Book record</h1>
        <Link to={"/books/" + id}>Open book details</Link>
      </section>
    );
  const from = (location.state as { from?: string } | null)?.from;
  return (
    <section className="page-section">
      <Link
        className="back-link"
        to={from?.startsWith("/music/search?") ? from : "/music/search"}
      >
        Back to music results
      </Link>
      <div className="detail-hero music-detail-hero">
        <MusicArt />
        <div>
          <p className="eyebrow">MUSICBRAINZ RECORDING</p>
          <h1 tabIndex={-1} className="page-title">
            {r.title}
          </h1>
          <p className="detail-author">{artistLine(r.artistCredits)}</p>
          <span className="supported-badge">
            Source-supported music metadata
          </span>
        </div>
      </div>
      <dl className="facts">
        <div>
          <dt>Duration</dt>
          <dd>{duration(r.durationMs)}</dd>
        </div>
        <div>
          <dt>Provider disambiguation</dt>
          <dd>{r.disambiguation || "Not supplied"}</dd>
        </div>
        <div>
          <dt>Recording MBID</dt>
          <dd className="mono">{r.recordingId}</dd>
        </div>
      </dl>
      <p>
        No audio playback or audio analysis is performed. A composition is a
        separate musical work; this page identifies one recording.
      </p>
      <section className="sources-panel">
        <h2>Linked compositions</h2>
        {r.works.length ? (
          r.works.map((w) => (
            <article className="edition" key={w.id}>
              <h3>{w.title || "Title unavailable"}</h3>
              <a
                className="text-link"
                href={"https://musicbrainz.org/work/" + w.id}
                target="_blank"
                rel="noreferrer"
              >
                Composition source
              </a>
              <p className="small-label">
                {Array.isArray(w.performance.attributes) &&
                w.performance.attributes.length
                  ? w.performance.attributes.join(", ")
                  : "Performance link; no version qualifiers supplied"}
              </p>
            </article>
          ))
        ) : (
          <p>Composition links unavailable.</p>
        )}
      </section>
      <section className="sources-panel">
        <h2>Sampled releases</h2>
        <p>
          Dates keep provider precision. These samples do not establish the
          earliest release.
        </p>
        {r.releases.length ? (
          r.releases.map((x) => (
            <article className="edition" key={x.id}>
              <h3>{x.title}</h3>
              <p>{x.date || "Release date unavailable"}</p>
              <p>
                {x.releaseGroupTitle || "Release group unavailable"}
                {x.primaryType ? " · " + x.primaryType : ""}
              </p>
              <a
                className="text-link"
                href={"https://musicbrainz.org/release/" + x.id}
                target="_blank"
                rel="noreferrer"
              >
                Release source
              </a>
            </article>
          ))
        ) : (
          <p>Release information unavailable.</p>
        )}
      </section>
      <section className="sources-panel">
        <h2>Documented contributors</h2>
        <p>
          Primary artist credits do not establish songwriting or production
          roles.
        </p>
        {r.credits.length ? (
          r.credits.map((c, i) => (
            <article className="edition" key={i}>
              <h3>
                {c.artistName} · {c.role}
              </h3>
              <p>{c.scope.toLowerCase()}-level credit</p>
              <p>{c.attributes.join(", ")}</p>
              {(c.sourceCredit || c.targetCredit) && (
                <p>
                  Relationship credit text: {c.sourceCredit} / {c.targetCredit}
                </p>
              )}
              <a
                className="text-link"
                href={
                  "https://musicbrainz.org/" +
                  c.scope.toLowerCase() +
                  "/" +
                  c.entityId
                }
                target="_blank"
                rel="noreferrer"
              >
                Inspect scoped credit
              </a>
            </article>
          ))
        ) : (
          <p>Songwriter and producer credits unavailable; none are inferred.</p>
        )}
      </section>
      <section className="state-box">
        <h2>Coverage boundaries</h2>
        {r.coverage.map((c, i) => (
          <p key={i}>{c}</p>
        ))}
        <p>Retrieved {new Date(r.retrievedAt).toISOString()}</p>
        <p>
          Mood, listening suggestions and meaning are unavailable without
          approved contextual evidence.
        </p>
      </section>
      <SourcePanel id={r.id} />
      <ResearchAction key={r.id} contentId={r.id} contentType="MUSIC" />
    </section>
  );
}
