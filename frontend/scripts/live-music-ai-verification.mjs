// Opt-in acceptance against a previously published REAL AI-organized report.
// No inference is requested on page load. The single explicit POST must hit cache.
import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { readFile, writeFile } from "node:fs/promises";
import { chromium, expect } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
const AxeBuilder = AxeModule.default ?? AxeModule;
const audit = JSON.parse(
  await readFile("../.local/week3-live-music-inference.json", "utf8"),
);
assert.equal(audit.generationMode, "AI_ORGANIZED");
assert.ok(audit.selectedCount > 0);
const origin = "http://127.0.0.1:5173";
const browser = await chromium.launch();
try {
  const context = await browser.newContext({
    viewport: { width: 1280, height: 800 },
  });
  const page = await context.newPage();
  const hosts = new Set();
  let submissions = 0;
  page.on("request", (request) => {
    hosts.add(new URL(request.url()).hostname);
    if (
      request.method() === "POST" &&
      new URL(request.url()).pathname === "/api/v1/research"
    )
      submissions++;
  });
  const read = async (path) => {
    const response = await page.request.get(origin + "/api/v1" + path);
    assert.equal(response.status(), 200);
    return response.json();
  };
  const report = await read("/reports/" + audit.reportId);
  assert.equal(report.generationMode, "AI_ORGANIZED");
  const selected = report.claims.slice(0, audit.selectedCount);
  assert.equal(
    createHash("sha256")
      .update(selected.map((f) => f.id).join(","))
      .digest("hex"),
    audit.selectionFingerprint,
  );
  assert.ok(
    selected.every(
      (f) =>
        f.aiEligible &&
        ["CONTEXT"].includes(f.category) &&
        [
          "MUSICBRAINZ_CORE_CC0_2026_12_02",
          "CURATED_MUSIC_ORIGINAL_2026_12_02",
        ].includes(f.policy),
    ),
  );
  await page.goto(origin + "/music/" + report.contentId);
  await expect(
    page.getByRole("heading", { level: 1, name: report.title, exact: true }),
  ).toBeVisible();
  await page.waitForTimeout(500);
  assert.equal(submissions, 0, "Recording view must not submit research");
  await page.goto(origin + "/reports/" + report.id);
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  assert.equal(submissions, 0, "Report view must not submit research");
  assert.equal(await page.locator("img").count(), 0, "No third-party artwork");
  const scans = [];
  for (const [name, width, height] of [
    ["desktop", 1280, 800],
    ["mobile", 390, 844],
  ]) {
    await page.setViewportSize({ width, height });
    assert.ok(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
    const scan = await new AxeBuilder({ page }).analyze();
    assert.deepEqual(scan.violations, []);
    scans.push({ viewport: name, width, height, axeViolations: 0 });
    await page.screenshot({
      path: `../docs/screenshots/week3-music-ai-live-${name}.png`,
      fullPage: true,
    });
  }
  await page
    .getByText("Inspect all source-supported facts", { exact: true })
    .click();
  let keyboardSourceReached = false;
  const firstSource = page
    .getByRole("link", {
      name: "Inspect recording source",
      exact: true,
    })
    .first();
  for (let i = 0; i < 20; i++) {
    await page.keyboard.press("Tab");
    if (
      await firstSource.evaluate(
        (element) => element === document.activeElement,
      )
    ) {
      keyboardSourceReached = true;
      break;
    }
  }
  assert.ok(
    keyboardSourceReached,
    "Keyboard navigation must reach report evidence",
  );
  await page.reload();
  await expect(
    page.getByText("AI-organized evidence", {
      exact: true,
    }),
  ).toBeVisible();
  assert.equal(submissions, 0, "Reload must not submit research");
  assert.deepEqual(await read("/reports/" + report.id), report);
  await page
    .getByRole("link", { name: "Back to recording", exact: true })
    .click();
  const responsePromise = page.waitForResponse(
    (r) =>
      new URL(r.url()).pathname === "/api/v1/research" &&
      r.request().method() === "POST",
  );
  await page
    .getByRole("button", {
      name: "Organize approved context with AI",
      exact: true,
    })
    .click();
  const cached = await responsePromise;
  assert.equal(
    cached.status(),
    200,
    "Explicit repeat must return cached report",
  );
  assert.equal((await cached.json()).reportId, report.id);
  await page.waitForURL(origin + "/reports/" + report.id);
  assert.equal(submissions, 1);
  assert.deepEqual([...hosts], ["127.0.0.1"]);
  const result = {
    verifiedAt: new Date().toISOString(),
    reportId: report.id,
    contentId: report.contentId,
    title: report.title,
    mode: report.generationMode,
    selectedCount: audit.selectedCount,
    selectionFingerprintVerified: true,
    keyboardSourceReached,
    noSubmissionOnViewOrReload: true,
    explicitCacheHttpStatus: 200,
    scans,
    thirdPartyArtworkUsed: false,
    syntheticOutputUsed: false,
  };
  await writeFile(
    "../.local/week3-live-ai-browser.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
