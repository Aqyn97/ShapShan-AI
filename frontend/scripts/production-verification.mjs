// Actual locally built production image, HTTPS and isolated TLS PostgreSQL. No mocks/live inference.
import { chromium, expect } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
import assert from "node:assert/strict";
import { writeFile } from "node:fs/promises";
const AxeBuilder = AxeModule.default ?? AxeModule;
const origin = process.env.PRODUCTION_BASE_URL;
assert.equal(origin, "https://127.0.0.1:18443");
const browser = await chromium.launch();
const scans = [];
try {
  const context = await browser.newContext({ ignoreHTTPSErrors: true });
  const page = await context.newPage();
  let inferenceSubmissions = 0;
  page.on("request", (r) => {
    if (
      new URL(r.url()).pathname === "/api/v1/research" &&
      r.method() === "POST"
    )
      inferenceSubmissions++;
  });
  const response = await page.request.get(origin + "/api/v1/demo/reports");
  assert.equal(response.status(), 200);
  const examples = await response.json();
  assert.equal(examples.length, 2);
  for (const [label, width, height] of [
    ["desktop", 1280, 800],
    ["tablet", 768, 1024],
    ["mobile", 390, 844],
  ]) {
    await page.setViewportSize({ width, height });
    await page.goto(origin + "/demo");
    await expect(
      page.getByRole("heading", {
        level: 1,
        name: "Explore a prepared example.",
      }),
    ).toBeVisible();
    for (const e of examples) {
      await page.goto(origin + "/reports/" + e.reportId);
      await expect(
        page.getByRole("heading", { level: 1, name: e.title, exact: true }),
      ).toBeVisible();
      await expect(
        page.getByRole("heading", { name: "Quick understanding", exact: true }),
      ).toBeVisible();
      await expect(
        page.getByText("Facts-only report", { exact: true }),
      ).toBeVisible();
      assert.equal(await page.locator("img").count(), 0);
      assert.ok(
        await page.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth,
        ),
      );
      assert.deepEqual(
        (await new AxeBuilder({ page }).analyze()).violations,
        [],
      );
      scans.push({
        contentType: e.contentType,
        viewport: label,
        axeViolations: 0,
      });
      await page.screenshot({
        path: `../docs/screenshots/week4-${e.contentType.toLowerCase()}-release-${label}.png`,
        fullPage: true,
      });
      await page
        .getByText("Inspect all source-supported facts", { exact: true })
        .click();
      const source = page
        .getByRole("link", {
          name: /Source 1 · Inspect evidence|Inspect recording source/,
        })
        .first();
      await expect(source).toBeVisible();
      await page.reload();
      await expect(
        page.getByText("Facts-only report", { exact: true }),
      ).toBeVisible();
    }
  }
  await page.setViewportSize({ width: 1280, height: 800 });
  await page.goto(origin + "/");
  await page.screenshot({
    path: "../docs/screenshots/week4-home-release-desktop.png",
    fullPage: true,
  });
  const assets = await page
    .locator("script[src]")
    .evaluateAll((nodes) => nodes.map((n) => n.getAttribute("src")));
  assert.ok(assets.some((x) => x.startsWith("/assets/")));
  for (const path of assets) {
    const r = await page.request.get(origin + path);
    assert.equal(r.status(), 200);
    assert.match(r.headers()["content-type"], /javascript/);
    assert.match(r.headers()["cache-control"], /immutable/);
    assert.match(
      await r.text(),
      /Third-party notices: \/THIRD_PARTY_LICENSES[.]txt/,
    );
  }
  const missing = await page.request.get(
    origin + "/api/v1/not-a-real-endpoint",
  );
  assert.equal(missing.status(), 404);
  assert.match(missing.headers()["content-type"], /problem\+json/);
  const disabled = await page.request.get(
    origin + "/api/v1/music/search?q=example",
  );
  assert.equal(disabled.status(), 503);
  assert.equal((await disabled.json()).code, "PROVIDER_DISABLED");
  assert.equal(inferenceSubmissions, 0);
  const result = {
    verifiedAt: new Date().toISOString(),
    scans,
    directReportRoutes: true,
    hashedAssetsCacheImmutable: true,
    missingApiReturnsJson: true,
    disabledDiscoveryExplicit: true,
    noResearchOnDemoOrReload: true,
    syntheticProviderUsed: false,
    localProductionContainer: true,
  };
  await writeFile(
    "../.local/week4-production-browser.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
