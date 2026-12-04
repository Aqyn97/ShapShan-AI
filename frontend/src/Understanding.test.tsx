import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { test, expect, vi, afterEach } from "vitest";
import { Understanding, Feedback } from "./Understanding";
import type { Report } from "./Research";
afterEach(cleanup);
function view(node: React.ReactNode) {
  return render(
    <QueryClientProvider
      client={
        new QueryClient({ defaultOptions: { queries: { retry: false } } })
      }
    >
      {node}
    </QueryClientProvider>,
  );
}
const report: Report = {
  id: "r",
  contentId: "c",
  contentType: "BOOK",
  title: "Example",
  version: 1,
  generationMode: "FACTS_ONLY",
  createdAt: "2026-12-03T00:00:00Z",
  limitation: "No plot",
  claims: [],
};
test("original reviewed context and editorial suggestions remain explicitly distinguished", async () => {
  const u = {
    evidenceId: "e",
    text: "A source-supported contextual overview.",
    kind: "DOCUMENTED_CONTEXT",
    sourceUrl: "https://www.wikidata.org/wiki/Q2320903",
    retrievedAt: "2026-12-03T00:00:00Z",
    review: "Implementing-agent review",
  };
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(
          JSON.stringify({
            quickUnderstanding: [u],
            documentedContext: [],
            ideas: [],
            suitability: [
              {
                ...u,
                evidenceId: "s",
                kind: "EDITORIAL_SUGGESTION",
                text: "An editorial browsing suggestion.",
              },
            ],
            missingInformation: ["Plot unavailable"],
          }),
        ),
    ),
  );
  view(<Understanding report={report} />);
  expect(
    await screen.findByText("A source-supported contextual overview."),
  ).toBeVisible();
  expect(
    screen.getByText("Project-authored editorial suggestion"),
  ).toBeVisible();
  expect(screen.getByText("Plot unavailable")).toBeVisible();
  expect(
    screen.getAllByRole("link", { name: "Context source" })[0],
  ).toHaveAttribute("href", u.sourceUrl);
  expect(
    vi.mocked(fetch).mock.calls.every((c) => c[1]?.method !== "POST"),
  ).toBeTruthy();
});
test("missing context remains unavailable without blocking historical facts", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(
      async () =>
        new Response(
          JSON.stringify({
            quickUnderstanding: [],
            documentedContext: [],
            ideas: [],
            suitability: [],
            missingInformation: ["No reviewed context"],
          }),
        ),
    ),
  );
  view(<Understanding report={report} />);
  expect(await screen.findByText("No reviewed context")).toBeVisible();
  expect(
    screen.getByText(/A contextual overview is unavailable/),
  ).toBeVisible();
});
test("private feedback submits only a predefined category and announces receipt", async () => {
  const fetcher = vi.fn<typeof fetch>(
    async () =>
      new Response(JSON.stringify({ status: "RECEIVED" }), { status: 202 }),
  );
  vi.stubGlobal("fetch", fetcher);
  view(<Feedback reportId="r" />);
  await userEvent.selectOptions(
    screen.getByLabelText("Feedback category"),
    "BROKEN_SOURCE",
  );
  await userEvent.click(screen.getByRole("button", { name: "Send feedback" }));
  expect(await screen.findByRole("status")).toHaveTextContent(
    "Feedback received",
  );
  expect(JSON.parse(String(fetcher.mock.calls[0][1]?.body))).toEqual({
    category: "BROKEN_SOURCE",
  });
});
