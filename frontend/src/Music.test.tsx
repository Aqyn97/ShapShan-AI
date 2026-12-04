import { render, screen, cleanup } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { test, expect, vi, afterEach } from "vitest";
import { App } from "./App";
import { MusicResults, MusicDetailsPage, artistLine, duration } from "./Music";
import { ResearchReportPage } from "./Research";
afterEach(cleanup);
function view(component: React.ReactNode, path = "/") {
  return render(
    <QueryClientProvider
      client={
        new QueryClient({ defaultOptions: { queries: { retry: false } } })
      }
    >
      <MemoryRouter initialEntries={[path]}>{component}</MemoryRouter>
    </QueryClientProvider>,
  );
}
const artist = [
  {
    artistId: "artist",
    artistName: "Canonical",
    creditedName: "Credited",
    joinPhrase: " feat. ",
  },
  {
    artistId: "featured",
    artistName: "Featured",
    creditedName: "Guest",
    joinPhrase: "",
  },
];
const recording = {
  id: "content",
  contentType: "MUSIC",
  recordingId: "11111111-1111-4111-8111-111111111111",
  title: "Fixture Song",
  durationMs: 240123,
  disambiguation: "recording disambiguation",
  artistCredits: artist,
  works: [
    {
      id: "work",
      title: "Composition",
      performance: { attributes: ["instrumental"] },
    },
  ],
  releases: [
    {
      id: "release",
      title: "Album",
      date: "2011",
      releaseGroupId: "group",
      releaseGroupTitle: "Album group",
      primaryType: "Album",
    },
  ],
  credits: [],
  coverage: ["Sampled relationships"],
  retrievedAt: "2026-12-02T00:00:00Z",
};
test("category switching changes search controls without provider fanout", async () => {
  vi.stubGlobal("fetch", vi.fn());
  view(<App />);
  await userEvent.click(screen.getByRole("button", { name: "Music" }));
  expect(screen.getByRole("button", { name: "Music" })).toHaveAttribute(
    "aria-pressed",
    "true",
  );
  expect(screen.getByLabelText("Song title")).toBeVisible();
  expect(
    screen.queryByLabelText("ISBN", { exact: true }),
  ).not.toBeInTheDocument();
  expect(fetch).not.toHaveBeenCalled();
  await userEvent.click(screen.getByRole("button", { name: "Books" }));
  expect(screen.getByLabelText("Search mode")).toBeVisible();
});
test("title and artist search retains Unicode and selects exact recording", async () => {
  const mock = vi.fn(
    async (_path: string, init?: RequestInit) =>
      new Response(
        JSON.stringify(
          init?.method === "POST"
            ? { id: "content" }
            : {
                contentType: "MUSIC",
                results: [recording],
                total: 1,
                page: 1,
                size: 10,
              },
        ),
      ),
  );
  vi.stubGlobal("fetch", mock);
  view(
    <Routes>
      <Route path="/music/search" element={<MusicResults />} />
      <Route path="/music/:id" element={<p>Selected exact recording</p>} />
    </Routes>,
    "/music/search?q=Fixture&artist=Bj%C3%B6rk&size=3",
  );
  expect(await screen.findByText("Credited feat. Guest")).toBeVisible();
  await userEvent.click(
    screen.getByRole("button", { name: "Explore recording: Fixture Song" }),
  );
  expect(await screen.findByText("Selected exact recording")).toBeVisible();
  const call = mock.mock.calls.find((c) => c[1]?.method === "POST");
  expect(JSON.parse(String(call?.[1]?.body))).toEqual({
    recordingId: recording.recordingId,
  });
  expect(String(mock.mock.calls[0][0])).toContain("artist=Bj%C3%B6rk");
  expect(String(mock.mock.calls[0][0])).toContain("size=3");
});
test("credits are not inferred from artist names and year precision remains visible", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async (path: string) =>
        new Response(
          JSON.stringify(path.endsWith("/sources") ? [] : recording),
        ),
    ),
  );
  view(
    <Routes>
      <Route path="/music/:id" element={<MusicDetailsPage />} />
    </Routes>,
    "/music/content",
  );
  expect(
    await screen.findByRole("heading", { name: "Fixture Song" }),
  ).toBeVisible();
  expect(screen.getByText("2011", { exact: true })).toBeVisible();
  expect(
    screen.getByText(
      "Songwriter and producer credits unavailable; none are inferred.",
    ),
  ).toBeVisible();
  expect(screen.queryByText("2011-01-01")).not.toBeInTheDocument();
});
test("music provider failure remains announced and recoverable", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(JSON.stringify({ detail: "MusicBrainz unavailable" }), {
          status: 503,
        }),
    ),
  );
  view(<MusicResults />, "/music/search?q=Fixture");
  expect(await screen.findByRole("alert")).toHaveTextContent(
    "MusicBrainz unavailable",
  );
  expect(screen.getByRole("button", { name: "Try again" })).toBeEnabled();
});
test("empty music results are honest", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(
          JSON.stringify({
            contentType: "MUSIC",
            results: [],
            total: 0,
            page: 1,
            size: 10,
          }),
        ),
    ),
  );
  view(<MusicResults />, "/music/search?q=none");
  expect(
    await screen.findByText("No matching recordings on this page."),
  ).toBeVisible();
});
test("music report preserves composition scope and sources in facts-only mode", async () => {
  const report = {
    id: "r",
    contentId: "content",
    contentType: "MUSIC",
    title: "Fixture Song",
    version: 1,
    generationMode: "FACTS_ONLY",
    createdAt: "2026-12-02T00:00:00Z",
    limitation: "No mood evidence",
    claims: [
      {
        id: "f",
        field: "credit.WORK.0",
        value: { scope: "WORK", artistName: "Composer", role: "composer" },
        url: "https://musicbrainz.org/work/44444444-4444-4444-8444-444444444444",
        policy: "MUSICBRAINZ_CORE_CC0_2026_12_02",
        retrievedAt: "2026-12-02T00:00:00Z",
        category: "CONTEXT",
      },
    ],
  };
  vi.stubGlobal(
    "fetch",
    vi.fn(async () => new Response(JSON.stringify(report))),
  );
  view(
    <Routes>
      <Route path="/reports/:id" element={<ResearchReportPage />} />
    </Routes>,
    "/reports/r",
  );
  expect(await screen.findByText("Facts-only report")).toBeVisible();
  await userEvent.click(
    screen.getByText("Inspect all source-supported facts", { exact: true }),
  );
  expect(
    screen.getByRole("heading", { name: "Composition evidence" }),
  ).toBeVisible();
  expect(screen.getByText("Composer · work-level credit")).toBeVisible();
  expect(
    screen.getByRole("link", { name: "Back to recording" }),
  ).toHaveAttribute("href", "/music/content");
  expect(
    screen.getByRole("link", { name: "Inspect composition source" }),
  ).toHaveAttribute("href", report.claims[0].url);
});
test("ordered credited names and missing duration are explicit", () => {
  expect(artistLine(artist)).toBe("Credited feat. Guest");
  expect(artistLine([])).toBe("Artist credit unavailable");
  expect(duration(null)).toBe("Duration unavailable");
  expect(duration(240123)).toBe("4:00");
});

test("different release dates remain grouped with their exact source identities", async () => {
  const claims = [
    ["a", "releaseTitle", "First release", "one"],
    ["b", "releaseDate", "2011", "one"],
    ["c", "releaseTitle", "Second release", "two"],
    ["d", "releaseDate", "2012-08", "two"],
  ].map(([id, field, value, entity]) => ({
    id,
    field,
    value,
    url: "https://musicbrainz.org/release/" + entity,
    category: "BIBLIOGRAPHIC",
    policy: "MUSICBRAINZ_CORE_CC0_2026_12_02",
    retrievedAt: "2026-12-02T00:00:00Z",
  }));
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(
          JSON.stringify({
            id: "r",
            contentId: "content",
            contentType: "MUSIC",
            title: "Fixture Song",
            version: 1,
            generationMode: "FACTS_ONLY",
            createdAt: "2026-12-02T00:00:00Z",
            limitation: "No interpretations",
            claims,
          }),
        ),
    ),
  );
  view(
    <Routes>
      <Route path="/reports/:id" element={<ResearchReportPage />} />
    </Routes>,
    "/reports/r",
  );
  await screen.findByText("Facts-only report");
  await userEvent.click(
    screen.getByText("Inspect all source-supported facts", { exact: true }),
  );
  const sections = (
    await screen.findAllByRole("heading", { name: "Release evidence" })
  ).map((h) => h.closest("section")!);
  expect(sections).toHaveLength(2);
  expect(sections[0]).toHaveTextContent("First release");
  expect(sections[0]).toHaveTextContent("2011");
  expect(sections[0]).not.toHaveTextContent("2012-08");
  expect(sections[1]).toHaveTextContent("Second release");
  expect(sections[1]).toHaveTextContent("2012-08");
});
