// Opt-in current normal-stack acceptance; no mocks, submissions or live provider load.
import assert from "node:assert/strict";
import { readFile, writeFile } from "node:fs/promises";
import { chromium, expect } from "@playwright/test";
import AxeModule from "@axe-core/playwright";
const AxeBuilder = AxeModule.default ?? AxeModule;
const live = JSON.parse(
  await readFile("../.local/week4-live-acceptance.json", "utf8"),
);
const origin = "http://127.0.0.1:5173";
const browser = await chromium.launch();
const scans = [];
let submissions = 0;
let keyboardSourceReached = false;
try {
  const context = await browser.newContext();
  const page = await context.newPage();
  const hosts = new Set();
  page.on("request", (r) => {
    hosts.add(new URL(r.url()).hostname);
    if (r.method() === "POST") submissions++;
  });
  for (const entry of live.categories) {
    for (const [viewport, width, height] of [
      ["desktop", 1280, 800],
      ["tablet", 768, 1024],
      ["mobile", 390, 844],
    ]) {
      await page.setViewportSize({ width, height });
      await page.goto(origin + "/reports/" + entry.factsReportId);
      await page.waitForTimeout(3500); // Pace live journeys below the normal guest limit.
      await expect(
        page.getByRole("heading", { level: 1, name: entry.title, exact: true }),
      ).toBeVisible();
      await expect(
        page.getByText("Facts-only report", { exact: true }),
      ).toBeVisible();
      await expect(
        page.getByRole("link", { name: "Context source", exact: true }).first(),
      ).toBeVisible();
      assert.ok(
        await page.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth,
        ),
      );
      assert.equal(await page.locator("img").count(), 0);
      assert.deepEqual(
        (await new AxeBuilder({ page }).analyze()).violations,
        [],
      );
      scans.push({
        contentType: entry.contentType,
        viewport,
        axeViolations: 0,
      });
      await page.screenshot({
        path: `../docs/screenshots/week4-${entry.contentType.toLowerCase()}-live-${viewport}.png`,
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
      if (!keyboardSourceReached) {
        await page
          .getByRole("link", { name: "Skip to content", exact: true })
          .focus();
        for (let i = 0; i < 100; i++) {
          await page.keyboard.press("Tab");
          if (
            await page.evaluate(
              () =>
                document.activeElement?.tagName === "A" &&
                /Source 1 · Inspect evidence|Inspect recording source/.test(
                  document.activeElement.textContent ?? "",
                ),
            )
          ) {
            keyboardSourceReached = true;
            break;
          }
        }
      }
      await page.reload();
      await page.waitForTimeout(3500); // Pace live journeys below the normal guest limit.
      await expect(
        page.getByText("Facts-only report", { exact: true }),
      ).toBeVisible();
    }
    await page.goto(origin + "/reports/" + entry.historicalReportId);
    await page.waitForTimeout(3500); // Pace live journeys below the normal guest limit.
    await expect(
      page.getByText("AI-organized evidence", { exact: true }),
    ).toBeVisible();
    const ai = JSON.parse(
      await readFile(
        `../.local/week4-ai-${entry.contentType.toLowerCase()}.json`,
        "utf8",
      ),
    );
    assert.equal(ai.generationMode, "AI_ORGANIZED");
    await page.goto(origin + "/reports/" + ai.reportId);
    await page.waitForTimeout(3500); // Pace live journeys below the normal guest limit.
    await expect(
      page.getByText("AI-organized evidence", { exact: true }),
    ).toBeVisible();
    await page.reload();
    await page.waitForTimeout(3500); // Pace live journeys below the normal guest limit.
    await expect(
      page.getByRole("link", { name: "Context source", exact: true }).first(),
    ).toBeVisible();
  }
  assert.equal(submissions, 0);
  assert.deepEqual([...hosts], ["127.0.0.1"]);
  assert.ok(keyboardSourceReached);
  const result = {
    verifiedAt: new Date().toISOString(),
    scans,
    historicalAndNewAiReportsAccessible: true,
    keyboardSourceReached,
    noSubmissionOnViewOrReload: true,
    noThirdPartyArtwork: true,
    syntheticOutputUsed: false,
  };
  await writeFile(
    "../.local/week4-live-browser.json",
    JSON.stringify(result, null, 2) + "\n",
  );
  console.log(JSON.stringify(result, null, 2));
} finally {
  await browser.close();
}
