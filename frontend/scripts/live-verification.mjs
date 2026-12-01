// Opt-in verification against an already running NORMAL stack. Never called by CI.
// Uses real Open Library metadata; no route mocking or fixture server is installed.
import assert from "node:assert/strict";
import { mkdir, writeFile } from "node:fs/promises";
import { chromium } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
const AxeBuilder = AxeModule.default ?? AxeModule;
const origin = "http://127.0.0.1:5173";
const workId = "OL45804W";
const editionId = "OL7353617M";
const isbn = "9780140328721";
const browser = await chromium.launch();
const observedHosts = new Set();
await mkdir("../docs/screenshots", { recursive: true });
await mkdir("../.local", { recursive: true });
try {
  const context = await browser.newContext({
    viewport: { width: 1280, height: 800 },
  });
  const page = await context.newPage();
  page.setDefaultTimeout(30_000);
  page.on("request", (request) =>
    observedHosts.add(new URL(request.url()).hostname),
  );
  await page.goto(origin);
  await page.getByLabel("Search mode").selectOption("ISBN");
  await page.getByLabel("ISBN", { exact: true }).fill(isbn);
  await page.getByRole("button", { name: "Search books" }).click();
  const explore = page.getByRole("button", {
    name: "Explore Fantastic Mr. Fox",
    exact: true,
  });
  await explore.waitFor();
  await page.screenshot({
    path: "../docs/screenshots/search-live.png",
    fullPage: true,
  });
  await explore.click();
  await page.waitForURL(/\/books\/[0-9a-f-]+$/);
  const canonicalId = new URL(page.url()).pathname.split("/").at(-1);
  assert.match(canonicalId, /^[0-9a-f-]{36}$/);
  const read = async (path) => {
    const response = await page.request.get(origin + "/api/v1" + path);
    assert.equal(response.status(), 200);
    return response.json();
  };
  const book = await read("/content/" + canonicalId);
  const sources = await read("/content/" + canonicalId + "/sources");
  await page
    .getByRole("heading", { level: 1, name: book.title, exact: true })
    .waitFor();
  assert.equal(book.workId, workId);
  assert.ok(book.authors.some((author) => author.name === "Roald Dahl"));
  const edition = book.editions.find((item) => item.editionId === editionId);
  assert.ok(edition);
  assert.ok(edition.isbn13.includes(isbn));
  assert.ok(sources.some((source) => source.externalId === workId));
  assert.ok(sources.some((source) => source.externalId === editionId));
  for (const source of sources) {
    assert.match(
      source.url,
      source.provider === "WIKIDATA"
        ? /^https:\/\/www\.wikidata\.org\/wiki\/Q\d+$/
        : source.provider === "CURATED"
          ? /^https:\/\/openlibrary\.org\/dev\/docs\/api\/books$/
          : /^https:\/\/openlibrary\.org\/(works|books|authors)\/OL\d+[WMA]$/,
    );
    assert.ok(Number.isFinite(Date.parse(source.retrievedAt)));
    assert.ok(source.evidence.length > 0);
    assert.ok(
      source.evidence.every(
        (e) => e.evidenceType === "SOURCE_SUPPORTED_METADATA",
      ),
    );
  }
  await page.getByText("Work record · " + workId, { exact: true }).click();
  await page
    .getByText("Edition record · " + editionId, { exact: true })
    .click();
  assert.equal(
    await page.locator("img").count(),
    0,
    "No third-party artwork may be fetched",
  );
  const desktopScan = await new AxeBuilder({ page }).analyze();
  assert.deepEqual(desktopScan.violations, []);
  assert.ok(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  );
  await page.screenshot({
    path: "../docs/screenshots/book-live.png",
    fullPage: true,
  });
  await page.setViewportSize({ width: 390, height: 844 });
  assert.ok(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  );
  const mobileScan = await new AxeBuilder({ page }).analyze();
  assert.deepEqual(mobileScan.violations, []);
  await page.screenshot({
    path: "../docs/screenshots/book-live-mobile.png",
    fullPage: true,
  });
  // Repeat the real UI selection. The UUID must remain the same.
  await page.goto(origin);
  await page.getByLabel("Search mode").selectOption("ISBN");
  await page.getByLabel("ISBN", { exact: true }).fill(isbn);
  await page.getByRole("button", { name: "Search books" }).click();
  await page
    .getByRole("button", { name: "Explore Fantastic Mr. Fox", exact: true })
    .click();
  await page.waitForURL("**/books/" + canonicalId);
  const repeatedSources = await read("/content/" + canonicalId + "/sources");
  assert.equal(repeatedSources.length, sources.length);
  assert.deepEqual([...observedHosts], ["127.0.0.1"]);
  const result = {
    verifiedAt: new Date().toISOString(),
    workId,
    editionId,
    canonicalId,
    title: book.title,
    authors: book.authors.map((a) => a.name),
    publicationDate: edition.publicationDate,
    isbn13: edition.isbn13,
    sourceCount: sources.length,
    repeatedSelectionSameId: true,
    desktopAccessibilityViolations: desktopScan.violations.length,
    mobileAccessibilityViolations: mobileScan.violations.length,
    rawHtmlOrThirdPartyArtworkUsed: false,
  };
  await writeFile(
    "../.local/live-verification.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
