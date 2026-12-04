import { expect, test } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";

test("actual Java + PostgreSQL + deterministic provider: search, select, provenance and responsive layout", async ({
  page,
}, testInfo) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1 })).toContainText(
    "Understand more.",
  );
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBeTruthy();
  if (
    process.env.CAPTURE_SCREENSHOTS === "1" &&
    testInfo.project.name === "desktop"
  )
    await page.screenshot({
      path: "../docs/screenshots/homepage.png",
      fullPage: true,
    });
  const homeScan = await new AxeBuilder({ page }).analyze();
  expect(homeScan.violations).toEqual([]);
  await page.getByLabel("Book title", { exact: true }).fill("Fixture Book");
  await page.getByRole("button", { name: "Search books" }).click();
  await expect(
    page.getByRole("button", { name: "Explore Fixture Book", exact: true }),
  ).toBeVisible();
  await page
    .getByRole("button", { name: "Explore Fixture Book", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { level: 1, name: "Fixture Book" }),
  ).toBeVisible();
  await expect(
    page.getByText("Source-supported metadata", { exact: true }),
  ).toBeVisible();
  await page.getByText("Work record · OL1W").click();
  await expect(
    page.getByRole("link", { name: "View on Open Library" }),
  ).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBeTruthy();
  if (
    process.env.CAPTURE_SCREENSHOTS === "1" &&
    testInfo.project.name === "desktop"
  )
    await page.screenshot({
      path: "../docs/screenshots/book-fixture.png",
      fullPage: true,
    });
  const detailScan = await new AxeBuilder({ page }).analyze();
  expect(detailScan.violations).toEqual([]);
});
test("actual backend: ISBN selection retains edition identity", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByLabel("Search mode").selectOption("ISBN");
  await page.getByLabel("ISBN", { exact: true }).fill("0306406152");
  await page.getByRole("button", { name: "Search books" }).click();
  await page
    .getByRole("button", { name: "Explore Fixture Edition", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Fixture Edition", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("article").getByText("9780306406157", { exact: true }),
  ).toBeVisible();
});
test("actual backend: author search is supported", async ({ page }) => {
  await page.goto("/");
  await page.getByLabel("Search mode").selectOption("AUTHOR");
  await page.getByLabel("Author name").fill("Fixture Author");
  await page.getByRole("button", { name: "Search books" }).click();
  await expect(page.getByText("Fixture Author", { exact: true })).toBeVisible();
});
test("keyboard navigation reaches search controls", async ({ page }) => {
  await page.goto("/");
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("link", { name: "Skip to content" }),
  ).toBeFocused();
  await page.keyboard.press("Enter");
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("link", { name: "Explore a prepared Book or Music report" }),
  ).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("button", { name: "Books", exact: true }),
  ).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("button", { name: "Music", exact: true }),
  ).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByLabel("Search mode")).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByLabel("Book title", { exact: true })).toBeFocused();
});
test("mocked API: provider failure is announced and recoverable", async ({
  page,
}) => {
  await page.route("**/api/v1/search?**", (route) =>
    route.fulfill({
      status: 503,
      contentType: "application/problem+json",
      body: JSON.stringify({
        detail: "Open Library is temporarily unavailable.",
      }),
    }),
  );
  await page.goto("/search?q=unavailable");
  await expect(page.getByRole("alert")).toContainText(
    "Open Library is temporarily unavailable.",
  );
  await expect(page.getByRole("button", { name: "Try again" })).toBeEnabled();
});
test("actual backend: empty query result and invalid ISBN remain distinct", async ({
  page,
}) => {
  await page.goto("/search?q=empty");
  await expect(page.getByText("No matches on this page.")).toBeVisible();
  await page.goto("/search?mode=ISBN&q=123");
  await expect(page.getByRole("alert")).toContainText("valid ISBN");
});

test("actual durable research publishes facts-only report and reuses it after reload", async ({
  page,
}, testInfo) => {
  await page.goto("/search?mode=TITLE&q=Fixture");
  await page
    .getByRole("button", { name: "Explore Fixture Book", exact: true })
    .click();
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  const url = page.url();
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await page
    .getByText("Inspect all source-supported facts", { exact: true })
    .click();
  await expect(
    page.getByRole("link", { name: "Source 1 · Inspect evidence" }),
  ).toBeVisible();
  const scan = await new AxeBuilder({ page }).analyze();
  expect(scan.violations).toEqual([]);
  if (process.env.CAPTURE_SCREENSHOTS === "1")
    await page.screenshot({
      path: `../docs/screenshots/research-fixture-${testInfo.project.name}.png`,
      fullPage: true,
    });
  await page.reload();
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Back to book", exact: true }).click();
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(url);
});

test("actual backend: deterministic AI organization is labeled and cached", async ({
  page,
}) => {
  await page.goto("/");
  const selected = await page.request.post("/api/v1/catalog/books/resolve", {
    headers: { "X-ShapShan-Guest": "1" },
    data: { workId: "OL45804W" },
  });
  expect(selected.status()).toBe(200);
  const { id } = await selected.json();
  await page.goto("/books/" + id);
  await page
    .getByRole("button", { name: "Organize approved context with AI" })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  await expect(
    page.getByText(/Synthetic deterministic AI fixture; no live inference/),
  ).toBeVisible();
  const url = page.url();
  await page.reload();
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  await page.goto("/books/" + id);
  await page
    .getByRole("button", { name: "Organize approved context with AI" })
    .click();
  await page.waitForURL(url);
});

test("actual MusicBrainz-shaped Java + PostgreSQL journey preserves identity, scope, sources and facts cache", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByRole("button", { name: "Music", exact: true }).click();
  await page.getByLabel("Song title", { exact: true }).fill("Fixture Song");
  await page.getByLabel("Artist name", { exact: true }).fill("Fixture Artist");
  await page.getByRole("button", { name: "Search music", exact: true }).click();
  const candidate = page
    .getByRole("article")
    .filter({ hasText: "studio recording" });
  await expect(candidate).toContainText("Fixture Artist feat. Featured Artist");
  await candidate
    .getByRole("button", {
      name: "Explore recording: Fixture Song",
      exact: true,
    })
    .click();
  await expect(
    page.getByRole("heading", { level: 1, name: "Fixture Song", exact: true }),
  ).toBeVisible();
  await expect(
    page
      .getByText("11111111-1111-4111-8111-111111111111", { exact: true })
      .first(),
  ).toBeVisible();
  await expect(
    page.getByText("work-level credit", { exact: true }).first(),
  ).toBeVisible();
  await expect(
    page.getByText("release-level credit", { exact: true }),
  ).toBeVisible();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  const detailUrl = page.url();
  await page
    .getByRole("button", { name: "Research this recording", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await page
    .getByText("Inspect all source-supported facts", { exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Composition evidence", exact: true }),
  ).toBeVisible();
  await expect(
    page
      .getByRole("link", { name: "Inspect composition source", exact: true })
      .first(),
  ).toHaveAttribute("href", /musicbrainz.org\/work\/44444444/);
  const reportUrl = page.url();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBeTruthy();
  await page.reload();
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await page.goto(detailUrl);
  await page
    .getByRole("button", { name: "Research this recording", exact: true })
    .click();
  await page.waitForURL(reportUrl);
});

test("actual Music AI uses shared quotas, labels synthetic organization and reuses published report", async ({
  page,
}) => {
  test.setTimeout(100000);
  await page.goto("/");
  const selected = await page.request.post("/api/v1/catalog/music/resolve", {
    headers: { "X-ShapShan-Guest": "1" },
    data: { recordingId: "11111111-1111-4111-8111-111111111111" },
  });
  expect(selected.status()).toBe(200);
  const { id } = await selected.json();
  const current = await page.request.get(`/api/v1/content/${id}/report`);
  const currentReport = current.ok() ? await current.json() : null;
  if (currentReport?.generationMode !== "AI_ORGANIZED") {
    // Respect the actual shared one-reservation/minute quota after the book AI journey.
    const book = await page.request.post("/api/v1/catalog/books/resolve", {
      headers: { "X-ShapShan-Guest": "1" },
      data: { workId: "OL45804W" },
    });
    const bookReport = await page.request.get(
      `/api/v1/content/${(await book.json()).id}/report`,
    );
    expect(bookReport.ok()).toBeTruthy();
    const wait =
      62000 - (Date.now() - Date.parse((await bookReport.json()).createdAt));
    if (wait > 0) await page.waitForTimeout(wait);
  }
  await page.goto("/music/" + id);
  await page
    .getByRole("button", { name: "Organize approved context with AI" })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  await expect(
    page.getByText(/Synthetic deterministic AI fixture; no live inference/),
  ).toBeVisible();
  const url = page.url();
  await page.reload();
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  await page.goto("/music/" + id);
  await page
    .getByRole("button", { name: "Organize approved context with AI" })
    .click();
  await page.waitForURL(url);
});

test("actual Music empty results and provider failures preserve book discovery", async ({
  page,
}) => {
  await page.goto("/music/search?q=empty");
  await expect(
    page.getByText("No matching recordings on this page."),
  ).toBeVisible();
  await page.goto("/music/search?q=unavailable");
  await expect(page.getByRole("alert")).toContainText(
    /MusicBrainz (is temporarily unavailable|requested a pause)/,
  );
  await expect(
    page.getByRole("button", { name: /Try again|Retry in/ }),
  ).toBeVisible();
  await page.goto("/search?q=Fixture");
  await expect(
    page.getByRole("button", { name: "Explore Fixture Book", exact: true }),
  ).toBeVisible();
});

test("Music controls support keyboard and accessible empty-form feedback", async ({
  page,
}) => {
  await page.goto("/?category=MUSIC");
  await page.getByRole("button", { name: "Search music", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("song title or artist");
  await page.getByLabel("Song title", { exact: true }).focus();
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("button", { name: "Search music", exact: true }),
  ).toBeFocused();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
});

test("actual report overview preserves honest missing information and expandable evidence", async ({
  page,
}) => {
  await page.goto("/search?q=Fixture");
  await page
    .getByRole("button", { name: "Explore Fixture Book", exact: true })
    .click();
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await expect(
    page.getByRole("heading", { name: "Quick understanding", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("heading", { name: "Missing information", exact: true }),
  ).toBeVisible();
  await page
    .getByText("Inspect all source-supported facts", { exact: true })
    .click();
  await expect(
    page.getByRole("link", {
      name: "Source 1 · Inspect evidence",
      exact: true,
    }),
  ).toBeVisible();
});
test("actual Java feedback is private, predefined and acknowledged", async ({
  page,
}) => {
  await page.goto("/search?q=Fixture");
  await page
    .getByRole("button", { name: "Explore Fixture Book", exact: true })
    .click();
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await page
    .getByLabel("Feedback category", { exact: true })
    .selectOption("BROKEN_SOURCE");
  await page
    .getByRole("button", { name: "Send feedback", exact: true })
    .click();
  await expect(page.getByRole("status")).toContainText("Feedback received");
  await expect(page.getByRole("textbox")).toHaveCount(0);
});
test("demo entry point honestly handles an environment without installed examples", async ({
  page,
}) => {
  await page.goto("/demo");
  await expect(
    page.getByRole("heading", {
      name: "Explore a prepared example.",
      exact: true,
    }),
  ).toBeVisible();
  await expect(
    page.getByText(
      "No demonstration snapshots have been installed in this environment. Use live discovery or an existing report link.",
    ),
  ).toBeVisible();
  await page.emulateMedia({ reducedMotion: "reduce" });
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
});
