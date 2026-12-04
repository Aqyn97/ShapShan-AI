import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { api } from "./api";
interface Example {
  reportId: string;
  contentId: string;
  title: string;
  contentType: string;
  createdAt: string;
  disclosure: string;
}
export function Demo() {
  const examples = useQuery({
    queryKey: ["demo-reports"],
    queryFn: ({ signal }) => api<Example[]>("/demo/reports", { signal }),
    retry: false,
  });
  return (
    <section className="page-section">
      <p className="eyebrow">A SOURCE-LINKED WALKTHROUGH</p>
      <h1 className="page-title" tabIndex={-1}>
        Explore a prepared example.
      </h1>
      <p>
        These reports use explicitly reviewed, previously retrieved public
        metadata. They remain useful when discovery providers are unavailable.
        Opening an example never requests inference.
      </p>
      {examples.isPending && (
        <p role="status">Loading demonstration reports…</p>
      )}
      {examples.error && (
        <p role="alert">
          Examples are temporarily unavailable. Live discovery and existing
          report links remain separate.
        </p>
      )}
      {examples.data?.length === 0 && (
        <p className="state-box">
          No demonstration snapshots have been installed in this environment.
          Use live discovery or an existing report link.
        </p>
      )}
      <div className="demo-grid">
        {examples.data?.map((x) => (
          <article className="state-box" key={x.reportId}>
            <p className="small-label">
              {x.contentType} · previously retrieved
            </p>
            <h2>{x.title}</h2>
            <p>{x.disclosure}</p>
            <Link className="button primary" to={"/reports/" + x.reportId}>
              Read {x.title} report
            </Link>
          </article>
        ))}
      </div>
      <Link className="back-link" to="/">
        Search live sources
      </Link>
    </section>
  );
}
