// Proof screenshots with the system Edge/Chrome (no browser download).
//   node capture.mjs console <outdir> <file-name> <console-url>
//       drives the console: submit a case, approve it, open its steps, screenshot
//   node capture.mjs operate <outdir> <file-name> <operate-base-url> <process-instance-key> [user] [password]
//       signs in to Operate and screenshots the process instance
//   node capture.mjs url <outdir> <file-name> <url>
import { chromium } from "playwright-core";
import { existsSync, mkdirSync } from "node:fs";

const [mode, outdir, name, url, key, user = "demo", pass = "demo"] = process.argv.slice(2);
const candidates = [
  "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
  "C:/Program Files/Google/Chrome/Application/chrome.exe",
  "/usr/bin/google-chrome",
  "/usr/bin/chromium",
];
const executablePath = candidates.find(existsSync);
if (!executablePath) throw new Error("no Edge or Chrome found");
mkdirSync(outdir, { recursive: true });
const browser = await chromium.launch({ executablePath, headless: true });
const page = await browser.newPage({ viewport: { width: 1400, height: 900 } });
const out = `${outdir}/${name}.png`;

if (mode === "console") {
  await page.goto(url, { waitUntil: "networkidle" });
  await page.getByLabel("applicant").fill("Alice Example");
  await page.getByTestId("submit-case").click();
  const row = page.getByTestId("tasks").locator("tr", { hasText: "Alice Example" }).first();
  await row.waitFor({ timeout: 30000 });
  await row.getByRole("button", { name: "Approve" }).click();
  const done = page.getByTestId("history").locator("tr", { hasText: "Alice Example" }).first();
  await done.getByText("APPROVED").waitFor({ timeout: 30000 });
  await done.getByRole("button", { name: "Steps" }).click();
  await page.getByTestId("detail").waitFor();
  await page.waitForTimeout(500);
} else if (mode === "operate") {
  await page.goto(`${url}/operate/login`, { waitUntil: "networkidle" });
  await page.locator("#username").fill(user);
  await page.locator("#password").fill(pass);
  await page.locator("button[type=submit]").click();
  await page.waitForTimeout(3000);
  await page.goto(`${url}/operate/processes/${key}`, { waitUntil: "networkidle" });
  await page.waitForTimeout(6000);
} else {
  await page.goto(url, { waitUntil: "networkidle" });
  await page.waitForTimeout(1500);
}
await page.screenshot({ path: out, fullPage: true });
console.log(`saved ${out}`);
await browser.close();
