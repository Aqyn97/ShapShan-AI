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
