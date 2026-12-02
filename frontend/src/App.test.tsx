import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeEach, expect, test, vi } from "vitest";
import { App } from "./App";

const id = "00000000-0000-0000-0000-000000000001";
const candidate = {
  workId: "OL1W",
  editionId: null,
  title: "Test Book",
  authors: ["Test Author"],
  firstPublishYear: 2001,
  editionCount: 2,
  publicationDate: null,
};
function view(path = "/") {
  return render(
    <QueryClientProvider
      client={
        new QueryClient({
          defaultOptions: {
            queries: { retry: false },
            mutations: { retry: false },
          },
        })
      }
    >
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
function json(value: unknown, status = 200) {
  return new Response(JSON.stringify(value), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
beforeEach(() => vi.stubGlobal("fetch", vi.fn()));
test("homepage search sends combined title and author with explicit mode", async () => {
  vi.mocked(fetch).mockResolvedValue(
    json({ results: [], total: 0, page: 1, size: 20 }),
  );
  view();
  const u = userEvent.setup();
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
    "Understand more.",
  );
  expect(screen.getByRole("button", { name: "Music" })).toBeEnabled();
  await u.type(screen.getByLabelText("Book title"), "Dune");
  await u.type(screen.getByLabelText("Narrow by author (optional)"), "Herbert");
  await u.click(screen.getByRole("button", { name: "Search books" }));
  await waitFor(() =>
    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("author=Herbert"),
      expect.anything(),
    ),
  );
  expect(
    screen.getByRole("heading", { name: "Results for “Dune”" }),
  ).toBeVisible();
});
test("explicit ISBN and author modes change accessible inputs", async () => {
  view();
  const u = userEvent.setup();
  await u.selectOptions(screen.getByLabelText("Search mode"), "ISBN");
  expect(screen.getByLabelText("ISBN")).toBeVisible();
  expect(
    screen.queryByLabelText("Narrow by author (optional)"),
  ).not.toBeInTheDocument();
  await u.selectOptions(screen.getByLabelText("Search mode"), "AUTHOR");
  expect(screen.getByLabelText("Author name")).toBeVisible();
});
test("search renders candidates, selection calls backend, details expose sources and missing metadata", async () => {
  vi.mocked(fetch).mockImplementation(async (path, init) => {
    if (String(path).includes("/search?"))
      return json({ results: [candidate], total: 1, page: 1, size: 20 });
    if (init?.method === "POST") return json({ id });
    if (String(path).endsWith("/sources"))
      return json([
        {
          id: "source",
          externalId: "OL1W",
          provider: "OPEN_LIBRARY",
          url: "https://openlibrary.org/works/OL1W",
          retrievedAt: "2026-11-29T00:00:00Z",
          policy: "facts",
          evidence: [
            {
              field: "title",
              value: "Test Book",
              evidenceType: "SOURCE_SUPPORTED_METADATA",
            },
          ],
        },
      ]);
    return json({
      id,
      workId: "OL1W",
      title: "Test Book",
      authors: [{ authorId: "OL2A", name: "Test Author" }],
      editions: [],
      firstPublication: null,
      retrievedAt: "2026-11-29T00:00:00Z",
    });
  });
  view("/search?q=Test&mode=TITLE");
  const u = userEvent.setup();
  expect(await screen.findByText("Test Author")).toBeVisible();
  await u.click(screen.getByRole("button", { name: "Explore Test Book" }));
  expect(
    await screen.findByRole("heading", { level: 1, name: "Test Book" }),
  ).toBeVisible();
  expect(screen.getByText("Not supplied by source")).toBeVisible();
  await u.click(await screen.findByText("Work record · OL1W"));
  expect(
    screen.getByRole("link", { name: "View on Open Library" }),
  ).toHaveAttribute("href", "https://openlibrary.org/works/OL1W");
  expect(
    vi
      .mocked(fetch)
      .mock.calls.find(([, init]) => init?.method === "POST")?.[1],
  ).toMatchObject({
    headers: { "X-ShapShan-Guest": "1", "Content-Type": "application/json" },
  });
});
test("loading is announced and real empty state is distinct", async () => {
  let resolve!: (r: Response) => void;
  vi.mocked(fetch).mockReturnValue(
    new Promise((r) => {
      resolve = r;
    }),
  );
  view("/search?q=None");
  expect(screen.getByRole("status")).toHaveTextContent(
    "Searching Open Library",
  );
  resolve(json({ results: [], total: 0, page: 1, size: 20 }));
  expect(await screen.findByText("No matches on this page.")).toBeVisible();
});
test("provider errors present a retry action, never fabricated results", async () => {
  vi.mocked(fetch).mockResolvedValue(
    json({ detail: "Provider unavailable." }, 503),
  );
  view("/search?q=Test");
  expect(await screen.findByRole("alert")).toHaveTextContent(
    "Provider unavailable.",
  );
  expect(screen.getByRole("button", { name: "Try again" })).toBeEnabled();
  expect(
    screen.queryByRole("button", { name: "Explore Test Book" }),
  ).not.toBeInTheDocument();
});
test("retry after disables retries while provider is paused", async () => {
  vi.mocked(fetch).mockResolvedValue(
    new Response(JSON.stringify({ detail: "Paused" }), {
      status: 503,
      headers: { "Retry-After": "3" },
    }),
  );
  view("/search?q=Test");
  expect(
    await screen.findByRole("button", { name: "Retry in 3s" }),
  ).toBeDisabled();
});
test("unavailable author and publication metadata remain explicit", async () => {
  vi.mocked(fetch).mockResolvedValue(
    json({
      results: [
        {
          ...candidate,
          authors: [],
          firstPublishYear: null,
          editionCount: null,
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    }),
  );
  view("/search?q=Test");
  expect(
    await screen.findByText("Author information unavailable"),
  ).toBeVisible();
  expect(screen.getByText("Publication date unavailable")).toBeVisible();
});
test("pagination calls backend using next page", async () => {
  vi.mocked(fetch).mockResolvedValue(
    json({ results: [candidate], total: 21, page: 1, size: 20 }),
  );
  view("/search?q=Test");
  await screen.findByText("Test Author");
  const u = userEvent.setup();
  await u.click(screen.getByRole("button", { name: "Next" }));
  await waitFor(() =>
    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("page=2"),
      expect.anything(),
    ),
  );
});
test("unknown routes have an accessible recovery link", () => {
  view("/not-here");
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
    "Let’s find another way.",
  );
  expect(
    screen.getByRole("link", { name: "Back to discovery" }),
  ).toHaveAttribute("href", "/");
});
