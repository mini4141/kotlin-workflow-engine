import { defineConfig } from "@playwright/test";
import { existsSync } from "node:fs";

// Uses the Edge or Chrome already on the machine, so no browser download is needed.
const executablePath = [
  "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
  "C:/Program Files/Google/Chrome/Application/chrome.exe",
  "/usr/bin/google-chrome",
  "/usr/bin/chromium",
].find(existsSync);

export default defineConfig({
  testDir: ".",
  timeout: 90_000,
  reporter: [["list"], ["junit", { outputFile: process.env.E2E_JUNIT ?? "test-results/e2e-junit.xml" }]],
  use: {
    baseURL: process.env.CONSOLE_URL ?? "http://localhost:13000",
    launchOptions: { executablePath, headless: true },
  },
});
