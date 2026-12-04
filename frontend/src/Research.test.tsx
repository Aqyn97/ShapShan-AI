import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { test, expect, vi, afterEach } from "vitest";
import { cleanup } from "@testing-library/react";
import { ResearchAction, ResearchReportPage } from "./Research";
afterEach(cleanup);
function view(path = "/") {
  return render(
    <QueryClientProvider
      client={
        new QueryClient({ defaultOptions: { queries: { retry: false } } })
      }
    >
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/" element={<ResearchAction contentId="content" />} />
          <Route path="/reports/:id" element={<ResearchReportPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
const result = {
  id: "report",
  contentId: "content",
  title: "Book",
  version: 1,
  generationMode: "FACTS_ONLY",
  createdAt: "2026-12-01T00:00:00Z",
  limitation: "No contextual evidence.",
  claims: [
    {
      id: "evidence",
      field: "title",
      value: "Book",
      url: "https://openlibrary.org/works/OL1W",
      category: "BIBLIOGRAPHIC",
      policy: "facts",
      retrievedAt: "2026-12-01T00:00:00Z",
    },
  ],
};
test("explicit submission reuses published report and renders source", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async (path) =>
        new Response(
          JSON.stringify(
            String(path).endsWith("/research")
              ? { jobId: null, reportId: "report", state: "COMPLETED" }
              : result,
          ),
        ),
    ),
  );
  view();
  expect(fetch).not.toHaveBeenCalled();
  await userEvent.click(
    screen.getByRole("button", { name: "Research this book" }),
  );
  expect(await screen.findByText("Facts-only report")).toBeVisible();
  await userEvent.click(
    screen.getByText("Inspect all source-supported facts", { exact: true }),
  );
  expect(
    screen.getByRole("link", { name: "Source 1 · Inspect evidence" }),
  ).toHaveAttribute("href", result.claims[0].url);
});
test("queue failure remains accessible without fabricated progress", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(JSON.stringify({ detail: "Research queue is full." }), {
          status: 503,
        }),
    ),
  );
  view();
  await userEvent.click(
    screen.getByRole("button", { name: "Research this book" }),
  );
  expect(await screen.findByRole("alert")).toHaveTextContent(
    "Research queue is full.",
  );
  await waitFor(() =>
    expect(
      screen.getByRole("button", { name: "Research this book" }),
    ).toBeEnabled(),
  );
});
test("report fetch failure has recovery", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(JSON.stringify({ detail: "Withdrawn" }), { status: 404 }),
    ),
  );
  view("/reports/report");
  expect(await screen.findByRole("alert")).toHaveTextContent("Withdrawn");
});

test("polling pauses after an error and explicit status retry recovers", async () => {
  const fetchMock = vi.fn(async (path: string) => {
    if (String(path).endsWith("/research"))
      return new Response(
        JSON.stringify({ jobId: "job", reportId: null, state: "QUEUED" }),
      );
    if (String(path).includes("/jobs/"))
      return new Response(
        JSON.stringify({ detail: "Temporary status failure" }),
        { status: 503 },
      );
    return new Response(JSON.stringify(result));
  });
  vi.stubGlobal("fetch", fetchMock);
  view();
  await userEvent.click(
    screen.getByRole("button", { name: "Research this book" }),
  );
  expect(await screen.findByRole("alert")).toHaveTextContent(
    "Temporary status failure",
  );
  const count = fetchMock.mock.calls.length;
  await new Promise((resolve) => setTimeout(resolve, 2200));
  expect(fetchMock).toHaveBeenCalledTimes(count);
  fetchMock.mockImplementation(
    async (path: string) =>
      new Response(
        JSON.stringify(
          String(path).includes("/jobs/")
            ? { id: "job", state: "COMPLETED", reportId: "report" }
            : result,
        ),
      ),
  );
  await userEvent.click(screen.getByRole("button", { name: "Retry status" }));
  expect(await screen.findByText("Facts-only report")).toBeVisible();
});
