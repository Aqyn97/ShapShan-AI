// Opt-in normal-stack browser acceptance. Facts-only; never calls inference.
import assert from "node:assert/strict";
import { readFile, writeFile } from "node:fs/promises";
import { chromium, expect } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
const AxeBuilder = AxeModule.default ?? AxeModule;
const audit = JSON.parse(
  await readFile("../.local/week3-live-music.json", "utf8"),
);
const origin = "http://127.0.0.1:5173";
const browser = await chromium.launch();
const scans = [];
try {
  const context = await browser.newContext({
    viewport: { width: 1280, height: 800 },
  });
  const page = await context.newPage();
  const hosts = new Set();
  page.on("request", (r) => hosts.add(new URL(r.url()).hostname));
  const capture = async (name) => {
    for (const [viewport, width, height] of [
      ["desktop", 1280, 800],
      ["tablet", 768, 1024],
      ["mobile", 390, 844],
    ]) {
      await page.setViewportSize({ width, height });
      assert.ok(
        await page.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth,
        ),
      );
      assert.equal(
        await page.locator("img").count(),
        0,
        "Only original CSS artwork",
      );
      const scan = await new AxeBuilder({ page }).analyze();
      assert.deepEqual(scan.violations, []);
      scans.push({ page: name, viewport, axeViolations: 0 });
      await page.screenshot({
        path: `../docs/screenshots/week3-${name}-live-${viewport}.png`,
        fullPage: true,
      });
    }
    await page.setViewportSize({ width: 1280, height: 800 });
  };
  await page.goto(origin + "/");
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  await capture("home");
  await page
    .getByLabel("Book title", { exact: true })
    .fill("The Left Hand of Darkness");
  await page.getByRole("button", { name: "Search books", exact: true }).click();
  await expect(
    page.getByRole("button", { name: /Explore / }).first(),
  ).toBeVisible({ timeout: 30000 });
  await capture("book-search");
  await page.goto(origin + "/?category=MUSIC");
  await page.getByLabel("Song title", { exact: true }).fill("Midnight City");
  await page.getByLabel("Artist name", { exact: true }).fill("M83");
  await page.getByLabel("Results per page", { exact: true }).selectOption("3");
  await page.getByRole("button", { name: "Search music", exact: true }).click();
  await expect(
    page
      .getByRole("button", {
        name: "Explore recording: Midnight City",
        exact: true,
      })
      .first(),
  ).toBeVisible({ timeout: 30000 });
  await capture("music-search");
  const candidate = page
    .getByRole("article")
    .filter({ has: page.getByText(audit.recordingId, { exact: true }) });
  await candidate
    .getByRole("button", {
      name: "Explore recording: Midnight City",
      exact: true,
    })
    .click();
  await page.waitForURL(origin + "/music/" + audit.contentId);
  await expect(
    page.getByRole("heading", { level: 1, name: "Midnight City", exact: true }),
  ).toBeVisible();
  await capture("music-details");
  await page
    .getByRole("button", { name: "Research this recording", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  const reusedReportId = new URL(page.url()).pathname.split("/").at(-1);
  await page.goto(origin + "/reports/" + audit.factsReportId);
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await capture("music-facts");
  await page.reload();
  await expect(
    page.getByText("Facts-only report", { exact: true }),
  ).toBeVisible();
  await page
    .getByRole("link", { name: "Back to recording", exact: true })
    .click();
  const cachedPromise = page.waitForResponse(
    (r) =>
      r.request().method() === "POST" &&
      new URL(r.url()).pathname === "/api/v1/research",
  );
  await page
    .getByRole("button", { name: "Research this recording", exact: true })
    .click();
  const cached = await cachedPromise;
  assert.equal(cached.status(), 200);
  assert.equal((await cached.json()).reportId, reusedReportId);
  await page.goto(origin + "/reports/0329dbdf-8506-4e6f-b112-276935d28c42");
  await expect(
    page.getByText("AI-organized evidence · Java-rendered facts", {
      exact: true,
    }),
  ).toBeVisible();
  const historical = await (
    await page.request.get(
      origin + "/api/v1/reports/0329dbdf-8506-4e6f-b112-276935d28c42",
    )
  ).json();
  assert.equal(historical.contentType, "BOOK");
  assert.equal(historical.claims.length, 17);
  assert.equal(historical.version, 4);
  assert.deepEqual([...hosts], ["127.0.0.1"]);
  const result = {
    verifiedAt: new Date().toISOString(),
    contentId: audit.contentId,
    recordingId: audit.recordingId,
    factsReportId: audit.factsReportId,
    scans,
    canonicalBrowserSelection: true,
    factsCacheStatus: 200,
    historicalBookReportPreserved: true,
    thirdPartyArtwork: false,
    liveInferenceRequested: false,
  };
  await writeFile(
    "../.local/week3-live-browser.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
