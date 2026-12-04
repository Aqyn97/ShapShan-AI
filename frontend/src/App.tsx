import { Demo } from "./Demo";
import { Failure } from "./Failure";
import type { Recording } from "./Music";
import { SourcePanel, date } from "./Sources";
import { MusicSearchForm, MusicResults, MusicDetailsPage } from "./Music";
import { ResearchAction, ResearchReportPage } from "./Research";
import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  Link,
  NavLink,
  Route,
  Routes,
  useLocation,
  useNavigate,
  useParams,
  useSearchParams,
} from "react-router-dom";
import { useMutation, useQuery } from "@tanstack/react-query";
import {
  ArrowUpRight,
  ArrowRight,
  Search,
  BookOpen,
  Music2,
  Layers3,
  ShieldCheck,
  ExternalLink,
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  LoaderCircle,
  Fingerprint,
} from "lucide-react";
import {
  api,
  type Book,
  type Candidate,
  type Mode,
  type SearchResult,
} from "./api";

function RouteFocus() {
  const location = useLocation();
  const current = location.pathname + location.search;
  const previous = useRef(current);
  useEffect(() => {
    if (previous.current === current) return;
    previous.current = current;
    document.querySelector<HTMLElement>("h1")?.focus();
    window.scrollTo(0, 0);
  }, [current]);
  return null;
}
function SearchForm({ compact = false }: { compact?: boolean }) {
  const [params] = useSearchParams();
  const [mode, setMode] = useState<Mode>(
    (["TITLE", "AUTHOR", "ISBN"].includes(params.get("mode") || "")
      ? params.get("mode")
      : "TITLE") as Mode,
  );
  const [q, setQ] = useState(params.get("q") || "");
  const [author, setAuthor] = useState(params.get("author") || "");
  const navigate = useNavigate();
  function submit(e: FormEvent) {
    e.preventDefault();
    if (!q.trim()) return;
    const query = new URLSearchParams({ q: q.trim(), mode });
    if (mode === "TITLE" && author.trim()) query.set("author", author.trim());
    navigate(`/search?${query}`);
  }
  return (
    <form
      className={`search-form ${compact ? "compact" : ""}`}
      onSubmit={submit}
      aria-label="Book search"
    >
      <div className="search-controls">
        <label className="mode-label">
          Search by
          <select
            aria-label="Search mode"
            value={mode}
            onChange={(e) => setMode(e.target.value as Mode)}
          >
            <option value="TITLE">Title</option>
            <option value="AUTHOR">Author</option>
            <option value="ISBN">ISBN</option>
          </select>
        </label>
        <div className="query-input">
          <Search size={22} aria-hidden="true" />
          <label className="sr-only" htmlFor="book-query">
            {mode === "ISBN"
              ? "ISBN"
              : mode === "AUTHOR"
                ? "Author name"
                : "Book title"}
          </label>
          <input
            id="book-query"
            autoComplete="off"
            maxLength={200}
            required
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder={
              mode === "ISBN"
                ? "Enter an ISBN-10 or ISBN-13"
                : mode === "AUTHOR"
                  ? "Whose work are you curious about?"
                  : "A title you’ve been meaning to explore…"
            }
          />
        </div>
        <button type="submit" className="button primary">
          Search books <ArrowRight size={18} />
        </button>
      </div>
      {mode === "TITLE" && (
        <label className="author-filter">
          Narrow by author <span>(optional)</span>
          <input
            aria-label="Narrow by author (optional)"
            maxLength={200}
            value={author}
            onChange={(e) => setAuthor(e.target.value)}
            placeholder="e.g. Ursula K. Le Guin"
          />
        </label>
      )}
    </form>
  );
}
function Artwork() {
  return (
    <div className="artwork" aria-hidden="true">
      <div className="art-grid" />
      <div className="orbit orbit-one" />
      <div className="orbit orbit-two" />
      <div className="orb" />
      <div className="art-label">THE WORLD BETWEEN THE LINES</div>
      <div className="book-shape book-one">
        <span>EXPLORATION</span>
      </div>
      <div className="book-shape book-two">
        <span>IDEAS THAT STAY</span>
      </div>
      <div className="book-shape book-three">
        <span>NEW PERSPECTIVES</span>
      </div>
      <div className="art-index">01 / A little more understanding</div>
    </div>
  );
}
function Home() {
  const [params, setParams] = useSearchParams();
  const category = params.get("category") === "MUSIC" ? "MUSIC" : "BOOK";
  return (
    <>
      <section className="hero">
        <div className="eyebrow">
          <span className="live-dot" /> A clearer way to discover
        </div>
        <div className="hero-grid">
          <div>
            <h1 tabIndex={-1}>
              Understand more.
              <br />
              <span>Search less.</span>
            </h1>
            <p className="hero-copy">
              Good discoveries begin with a little context.
              <br className="desktop-break" /> Explore books and music, connect
              the facts, and follow the sources.
            </p>
            <div className="hero-note">
              <ShieldCheck size={16} /> Real metadata. Visible sources. Your
              curiosity.
            </div>
          </div>
          <Artwork />
        </div>
        <p className="demo-entry">
          <Link className="text-link" to="/demo">
            Explore a prepared Book or Music report <ArrowRight size={16} />
          </Link>
          <span>Previously retrieved sources. No account or AI request.</span>
        </p>
        <div className="discovery-panel">
          <div className="category-row">
            <button
              className={"category " + (category === "BOOK" ? "active" : "")}
              aria-pressed={category === "BOOK"}
              onClick={() => setParams({ category: "BOOK" })}
            >
              <BookOpen size={17} />
              Books
            </button>
            <button
              className={"category " + (category === "MUSIC" ? "active" : "")}
              aria-pressed={category === "MUSIC"}
              onClick={() => setParams({ category: "MUSIC" })}
            >
              <Music2 size={17} />
              Music
            </button>
            <span className="panel-index">START WITH A QUESTION</span>
          </div>
          {category === "MUSIC" ? <MusicSearchForm /> : <SearchForm />}
          <div className="examples">
            <span>Try a little curiosity</span>
            {category === "MUSIC"
              ? [
                  ["Midnight City", "M83"],
                  ["Instant Crush", "Daft Punk"],
                  ["Bohemian Rhapsody", "Queen"],
                ].map(([title, artist]) => (
                  <Link
                    key={title}
                    to={
                      "/music/search?" +
                      new URLSearchParams({ q: title, artist })
                    }
                  >
                    {title} · {artist}
                    <ArrowUpRight size={13} />
                  </Link>
                ))
              : ["The Left Hand of Darkness", "Atomic Habits", "Dune"].map(
                  (q) => (
                    <Link
                      key={q}
                      to={`/search?mode=TITLE&q=${encodeURIComponent(q)}`}
                    >
                      {q}
                      <ArrowUpRight size={13} />
                    </Link>
                  ),
                )}
          </div>
        </div>
      </section>
      <section className="method-section">
        <div className="section-intro">
          <p className="eyebrow">CURIOSITY, WITH CONTEXT</p>
          <h2>Less noise. More perspective.</h2>
          <Link className="text-link" to="/methodology">
            How we work <ArrowUpRight size={16} />
          </Link>
        </div>
        <div className="principle-grid">
          <article>
            <span className="principle-num">01</span>
            <Layers3 />
            <h3>Find the right version</h3>
            <p>
              Separate works from editions, recordings from compositions. Search
              books or music without losing the details.
            </p>
          </article>
          <article>
            <span className="principle-num">02</span>
            <Fingerprint />
            <h3>See where facts come from</h3>
            <p>
              Source-supported metadata, with a clear trail back to Open Library
              and MusicBrainz. Nothing quietly invented.
            </p>
          </article>
          <article>
            <span className="principle-num">03</span>
            <BookOpen />
            <h3>Make room for discovery</h3>
            <p>
              No account to create. No conversation to start. Just an open door
              to your next interesting read.
            </p>
          </article>
        </div>
      </section>
      <section className="future-strip">
        <div>
          <span className="eyebrow">SOURCE-LINKED REPORTS</span>
          <h2>Keep the source in sight.</h2>
          <p>
            Open a report for essential facts, reviewed context where available,
            and the full source trail. Missing information stays clear.
          </p>
        </div>
        <span className="outline-badge">
          Stories and sounds. Sources always.
        </span>
      </section>
    </>
  );
}
function Loading({ label }: { label: string }) {
  return (
    <div aria-live="polite" role="status" className="loading">
      <LoaderCircle className="spinner" size={20} />
      {label}
      <div className="skeleton" />
      <div className="skeleton" />
      <div className="skeleton" />
    </div>
  );
}
function BookArt({ title, index }: { title: string; index: number }) {
  return (
    <div aria-hidden="true" className={`book-tile tint-${index % 4}`}>
      <div className="tile-lines" />
      <span>{title.slice(0, 1)}</span>
    </div>
  );
}
function Results() {
  const [params, setParams] = useSearchParams();
  const navigate = useNavigate();
  const q = params.get("q") || "";
  const mode = params.get("mode") || "TITLE";
  const page = Math.max(1, Number(params.get("page")) || 1);
  const queryParams = new URLSearchParams({ q, mode, page: String(page) });
  if (params.get("author")) queryParams.set("author", params.get("author")!);
  const result = useQuery({
    queryKey: ["search", queryParams.toString()],
    queryFn: ({ signal }) =>
      api<SearchResult>(`/search?${queryParams}`, { signal }),
  });
  const selection = useMutation({
    mutationFn: (candidate: Candidate) =>
      api<{ id: string }>("/catalog/books/resolve", {
        method: "POST",
        body: JSON.stringify({
          workId: candidate.workId,
          editionId: candidate.editionId,
        }),
      }),
    onSuccess: (data) => navigate(`/books/${data.id}`),
  });
  function go(next: number) {
    const value = new URLSearchParams(params);
    value.set("page", String(next));
    setParams(value);
  }
  return (
    <section className="page-section">
      <Link to="/" className="back-link">
        <ArrowLeft size={15} /> Back to discovery
      </Link>
      <p className="eyebrow">THE BOOK CATALOG</p>
      <h1 className="page-title" tabIndex={-1}>
        Follow your curiosity.
      </h1>
      <SearchForm key={`${q}:${mode}:${params.get("author")}`} compact />
      <div className="results-header">
        <h2>Results for “{q}”</h2>
        <span>
          {mode.toLowerCase()} search · Page {page}
        </span>
      </div>
      {result.isPending && <Loading label="Searching Open Library…" />}
      {result.error && (
        <Failure
          key={`${result.error.message}:${result.errorUpdatedAt}`}
          error={result.error}
          retry={() => void result.refetch()}
        />
      )}
      {selection.error && (
        <Failure
          key={selection.submittedAt}
          error={selection.error}
          retry={() => {
            if (selection.variables) selection.mutate(selection.variables);
          }}
        />
      )}
      {selection.isPending && (
        <p role="status" className="selection-status">
          Resolving the selected identity and saving its sources. This can take
          a few seconds…
        </p>
      )}
      {result.data?.retrievedAt && (
        <p className="small-label">
          Provider snapshot retrieved {result.data.retrievedAt}. Cached for up
          to 10 minutes; report source dates remain separate.
        </p>
      )}
      {result.data && (
        <>
          <p className="results-note">
            {result.data.total.toLocaleString()} source matches · Choose the
            work or edition you mean. Metadata may be incomplete.
          </p>
          {result.data.results.length === 0 ? (
            <div className="state-box">
              <BookOpen size={32} />
              <h2>No matches on this page.</h2>
              <p>
                Try another title, author, or ISBN. Check the spelling or return
                to page 1.
              </p>
            </div>
          ) : (
            <div className="results-list">
              {result.data.results.map((book, i) => (
                <article
                  className="result-card"
                  key={`${book.workId}:${book.editionId || ""}`}
                >
                  <BookArt title={book.title} index={i} />
                  <div className="result-body">
                    <div className="small-label">
                      {book.editionId ? "SPECIFIC EDITION" : "LITERARY WORK"} ·
                      OPEN LIBRARY
                    </div>
                    <h3>{book.title}</h3>
                    <p>
                      {book.authors.length
                        ? book.authors.join(", ")
                        : "Author information unavailable"}
                    </p>
                    <div className="result-meta">
                      <span>
                        {book.publicationDate ||
                          (book.firstPublishYear
                            ? `First published ${book.firstPublishYear}`
                            : "Publication date unavailable")}
                      </span>
                      {book.editionCount != null && (
                        <span>{book.editionCount} editions indexed</span>
                      )}
                      <span>{book.editionId || book.workId}</span>
                    </div>
                  </div>
                  <button
                    className="button select-book"
                    disabled={selection.isPending}
                    onClick={() => selection.mutate(book)}
                    aria-label={`Explore ${book.title}`}
                  >
                    Explore <ArrowUpRight size={16} />
                  </button>
                </article>
              ))}
            </div>
          )}
          <nav className="pagination" aria-label="Search pagination">
            <button
              className="button"
              disabled={page <= 1}
              onClick={() => go(page - 1)}
            >
              <ChevronLeft size={16} /> Previous
            </button>
            <span>Page {page}</span>
            <button
              className="button"
              disabled={
                page >= 100 || page * result.data.size >= result.data.total
              }
              onClick={() => go(page + 1)}
            >
              Next <ChevronRight size={16} />
            </button>
          </nav>
        </>
      )}
    </section>
  );
}
function Details() {
  const { id = "" } = useParams();
  const book = useQuery({
    queryKey: ["book", id],
    queryFn: ({ signal }) =>
      api<Book | Recording>(`/content/${id}`, { signal }),
  });
  if (book.isPending)
    return (
      <section className="page-section">
        <h1 tabIndex={-1} className="page-title">
          Opening your discovery.
        </h1>
        <Loading label="Loading book metadata…" />
      </section>
    );
  if (book.error)
    return (
      <section className="page-section">
        <h1 tabIndex={-1} className="page-title">
          Book unavailable
        </h1>
        <Failure error={book.error} retry={() => void book.refetch()} />
      </section>
    );
  const b = book.data;
  if (b.contentType === "MUSIC")
    return (
      <section className="page-section">
        <h1>Music recording</h1>
        <Link to={"/music/" + id}>Open recording details</Link>
      </section>
    );
  return (
    <section className="page-section">
      <Link className="back-link" to="/search?mode=TITLE&q=books">
        <ArrowLeft size={15} /> Explore the catalog
      </Link>
      <div className="detail-hero">
        <BookArt title={b.title} index={1} />
        <div>
          <p className="eyebrow">LITERARY WORK · {b.workId}</p>
          <h1 className="page-title" tabIndex={-1}>
            {b.title}
          </h1>
          <p className="detail-author">
            {b.authors.length
              ? b.authors
                  .map((a) => a.name || `Name unavailable (${a.authorId})`)
                  .join(", ")
              : "Author information unavailable"}
          </p>
          <span className="supported-badge">
            <ShieldCheck size={15} /> Source-supported metadata
          </span>
        </div>
      </div>
      <dl className="facts">
        <div>
          <dt>First publication · work</dt>
          <dd>{b.firstPublication || "Not supplied by source"}</dd>
        </div>
        <div>
          <dt>Last retrieved · work</dt>
          <dd>{date(b.retrievedAt)}</dd>
        </div>
        <div>
          <dt>Canonical ID</dt>
          <dd className="mono">{b.id}</dd>
        </div>
      </dl>
      <section className="editions">
        <h2>Work & editions</h2>
        <p>
          A work represents the underlying book. An edition is a particular
          publication, translation, or format.
        </p>
        {!b.editions.length && (
          <p className="notice">
            No specific edition selected. Search by ISBN to discover an edition
            and its publication details.
          </p>
        )}
        {b.editions.map((e) => (
          <article className="edition" key={e.editionId}>
            <p className="small-label">EDITION · {e.editionId}</p>
            <h3>{e.title}</h3>
            <dl className="facts">
              <div>
                <dt>Publication date</dt>
                <dd>{e.publicationDate || "Not supplied by source"}</dd>
              </div>
              <div>
                <dt>ISBN-13</dt>
                <dd>{e.isbn13.join(", ") || "Not supplied by source"}</dd>
              </div>
              <div>
                <dt>Language codes</dt>
                <dd>{e.languages.join(", ") || "Not supplied by source"}</dd>
              </div>
              <div>
                <dt>Publisher</dt>
                <dd>{e.publishers.join(", ") || "Not supplied by source"}</dd>
              </div>
              <div>
                <dt>Edition retrieved</dt>
                <dd>{date(e.retrievedAt)}</dd>
              </div>
            </dl>
          </article>
        ))}
      </section>
      <SourcePanel id={id} />
      <ResearchAction key={id} contentId={id} />
      <section className="future-strip small">
        <div>
          <span className="eyebrow">FOLLOW THE EVIDENCE</span>
          <h2>Context, with its sources.</h2>
          <p>
            Research this book to read its saved fact sheet. Reviewed contextual
            explanations are available for selected exact identities; missing
            information stays explicit.
          </p>
        </div>
      </section>
    </section>
  );
}
const supporting = {
  about: {
    title: "A little context goes a long way.",
    lead: "ShapShan AI helps you understand content before investing your time.",
    paragraphs: [
      "Our first chapter is book discovery: real bibliographic metadata, distinct work and edition identities, and a visible source trail. MusicBrainz recording discovery shares the same research engine; AI selects eligible evidence instead of writing unrestricted interpretations.",
      "Built by Tulegen Yerassyl at SDU University, Kazakhstan. Public guest access requires no account. Optional AI organization is disabled by default. When an operator enables it on a confirmed free-only account, only eligible contextual evidence is sent to Groq; search queries are not sent to a model.",
    ],
  },
  methodology: {
    title: "Follow the facts back to their source.",
    lead: "Trust begins with knowing where information comes from.",
    paragraphs: [
      "Book candidates come from Open Library; music candidates come from MusicBrainz. Select an exact work/edition or recording. Matching titles never merge identities. A composition and a recording are separate, and release-level credits do not establish recording-level production roles.",
      "Each saved factual field has a provider record, retrieval timestamp, source URL and normalized evidence value. Open Library and MusicBrainz are community catalogs. “Source-supported” describes attribution, not independent verification. Missing information is labeled explicitly.",
      "Search responses are cached for 10 minutes. Resolved provider metadata is cached for one hour. Saved canonical records keep their original snapshot. We do not display or retain cover images, descriptions, book texts or lyrics. Unrelated fields in upstream records are discarded. Optional AI only selects and orders eligible evidence; Java preserves source values. MusicBrainz supplementary tags, genres, ratings and annotations are excluded. No audio analysis is performed.",
    ],
  },
  privacy: {
    title: "Curiosity without an account.",
    lead: "We collect only what this discovery experience needs.",
    paragraphs: [
      "Your search query and optional author or artist are sent to our Java backend and the selected category provider, Open Library or MusicBrainz, when a cached response is unavailable. Search terms appear in the browser URL and may remain in browser history. Avoid entering sensitive personal information.",
      "Queries are kept in bounded in-memory caches for up to 10 minutes. The backend uses the direct connection IP for temporary abuse prevention, for up to two minutes of inactivity. We do not trust forwarded IP headers or log raw search terms. No analytics, advertising cookies or user accounts are implemented. Research admission uses a salted hash of the direct client address for persistent hourly limits. If optional free-only inference is enabled, eligible evidence may be processed by Groq under its data policy; raw prompts and model responses are not retained by ShapShan.",
      "Report feedback stores only a predefined category and salted admission hash. The retention target is 90 days and requires operator cleanup. Feedback is private to the operator. Selecting a result saves source-supported book/author or recording/artist/composition/release metadata and provenance in PostgreSQL, without a user profile. Published reports and their evidence are retained for audit; corrections use new versions or administrative withdrawal. Open Library, MusicBrainz and optional Groq process requests under their own policies. This is a local development application; no public deployment is claimed.",
    ],
  },
};
function Supporting({ page }: { page: keyof typeof supporting }) {
  const text = supporting[page];
  return (
    <article className="page-section prose">
      <p className="eyebrow">SHAPSHAN AI / {page.toUpperCase()}</p>
      <h1 tabIndex={-1} className="page-title">
        {text.title}
      </h1>
      <p className="lead">{text.lead}</p>
      {text.paragraphs.map((p) => (
        <p key={p}>{p}</p>
      ))}
      {page === "methodology" && (
        <a
          href="https://openlibrary.org/developers/api"
          target="_blank"
          rel="noreferrer"
          className="text-link"
        >
          Open Library API documentation <ExternalLink size={15} />
        </a>
      )}
      <Link className="button" to="/">
        Back to discovery <ArrowRight size={16} />
      </Link>
    </article>
  );
}
export function App() {
  return (
    <>
      <a href="#main" className="skip-link">
        Skip to content
      </a>
      <header className="site-header">
        <Link to="/" className="wordmark" aria-label="ShapShan AI home">
          <span className="brand-mark" aria-hidden="true">
            <span />
            <span />
            <span />
          </span>
          shapshan<span className="ai">AI</span>
        </Link>
        <nav aria-label="Main navigation">
          <NavLink to="/" end>
            Discover
          </NavLink>
          <NavLink to="/methodology">Our sources</NavLink>
          <NavLink to="/about">
            About <ArrowUpRight size={13} />
          </NavLink>
        </nav>
        <span className="header-caption">Made for the curious.</span>
      </header>
      <main id="main" tabIndex={-1}>
        <RouteFocus />
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/search" element={<Results />} />
          <Route path="/demo" element={<Demo />} />
          <Route path="/books/:id" element={<Details />} />
          <Route path="/music/search" element={<MusicResults />} />
          <Route path="/music/:id" element={<MusicDetailsPage />} />
          <Route path="/reports/:id" element={<ResearchReportPage />} />
          <Route path="/about" element={<Supporting page="about" />} />
          <Route
            path="/methodology"
            element={<Supporting page="methodology" />}
          />
          <Route path="/privacy" element={<Supporting page="privacy" />} />
          <Route
            path="*"
            element={
              <section className="page-section">
                <p className="eyebrow">404 / A PAGE UNWRITTEN</p>
                <h1 className="page-title" tabIndex={-1}>
                  Let’s find another way.
                </h1>
                <p>This page could not be found.</p>
                <Link to="/" className="button primary">
                  Back to discovery <ArrowRight size={16} />
                </Link>
              </section>
            }
          />
        </Routes>
      </main>
      <footer className="site-footer">
        <div>
          <Link className="footer-brand" to="/">
            shapshan AI
          </Link>
          <p>Understand more. Search less.</p>
        </div>
        <div>
          <span>
            Book metadata from{" "}
            <a href="https://openlibrary.org" target="_blank" rel="noreferrer">
              Open Library <ExternalLink size={12} />
            </a>
            {" · Music metadata from "}
            <a href="https://musicbrainz.org" target="_blank" rel="noreferrer">
              MusicBrainz <ExternalLink size={12} />
            </a>
          </span>
          <nav aria-label="Footer navigation">
            <Link to="/methodology">Methodology</Link>
            <Link to="/privacy">Privacy</Link>
            <span>© {new Date().getFullYear()} ShapShan AI</span>
          </nav>
        </div>
      </footer>
    </>
  );
}
