import { expect, test } from "@playwright/test";

// One happy path: submit a case in the console, approve it, see it completed.
test("a case is submitted and approved in the console", async ({ page }) => {
  await page.goto("/");
  await page.getByLabel("applicant").fill("Alice E2E");
  await page.getByTestId("submit-case").click();

  const row = page.getByTestId("tasks").locator("tr", { hasText: "Alice E2E" }).first();
  await expect(row).toBeVisible({ timeout: 30_000 });
  await row.getByRole("button", { name: "Approve" }).click();

  const done = page.getByTestId("history").locator("tr", { hasText: "Alice E2E" }).first();
  await expect(done.getByText("APPROVED")).toBeVisible({ timeout: 30_000 });
});
