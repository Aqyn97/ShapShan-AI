// Opt-in normal-stack verification. No model call is requested; never run by CI.
import assert from "node:assert/strict";
import { mkdir, writeFile } from "node:fs/promises";
import { chromium } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
const AxeBuilder = AxeModule.default ?? AxeModule;
const origin = "http://127.0.0.1:5173";
const browser = await chromium.launch();
try {
  const context = await browser.newContext();
  const page = await context.newPage();
  page.setDefaultTimeout(30000);
  const hosts = new Set();
  page.on("request", (request) => hosts.add(new URL(request.url()).hostname));
  const selected = await page.request.post(
    origin + "/api/v1/catalog/books/resolve",
    {
      headers: { "X-ShapShan-Guest": "1" },
      data: { workId: "OL45804W", editionId: "OL7353617M" },
    },
  );
  assert.equal(selected.status(), 200);
  const { id: contentId } = await selected.json();
  await page.goto(origin + "/books/" + contentId);
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(/\/reports\/[0-9a-f-]+$/);
  await page.getByText("Facts-only report", { exact: true }).waitFor();
  const reportId = new URL(page.url()).pathname.split("/").at(-1);
  const response = await page.request.get(
    origin + "/api/v1/reports/" + reportId,
  );
  assert.equal(response.status(), 200);
  const report = await response.json();
  assert.equal(report.contentId, contentId);
  assert.equal(report.generationMode, "FACTS_ONLY");
  assert.ok(report.claims.length > 0);
  assert.ok(
    report.claims.every(
      (c) =>
        c.url.startsWith("https://") &&
        c.policy &&
        Number.isFinite(Date.parse(c.retrievedAt)),
    ),
  );
  assert.ok(
    report.claims.some(
      (c) => c.field === "title" && /Fantastic Mr/.test(c.value),
    ),
  );
  await mkdir("../docs/screenshots", { recursive: true });
  const scans = [];
  for (const [name, width, height] of [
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
    assert.equal(await page.locator("img").count(), 0);
    const scan = await new AxeBuilder({ page }).analyze();
    assert.deepEqual(scan.violations, []);
    scans.push({ viewport: name, accessibilityViolations: 0 });
    await page.screenshot({
      path: `../docs/screenshots/research-live-${name}.png`,
      fullPage: true,
    });
  }
  await page.reload();
  await page.getByText("Facts-only report", { exact: true }).waitFor();
  await page.getByRole("link", { name: "Back to book", exact: true }).click();
  await page
    .getByRole("button", { name: "Research this book", exact: true })
    .click();
  await page.waitForURL(origin + "/reports/" + reportId);
  assert.deepEqual([...hosts], ["127.0.0.1"]);
  const result = {
    verifiedAt: new Date().toISOString(),
    contentId,
    reportId,
    mode: report.generationMode,
    claims: report.claims.length,
    sourceUrls: [...new Set(report.claims.map((c) => c.url))],
    policies: [...new Set(report.claims.map((c) => c.policy))],
    repeatedRequestSameReport: true,
    scans,
    liveInferenceRequested: false,
  };
  await writeFile(
    "../.local/week2-live-report.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
