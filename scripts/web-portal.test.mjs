import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import worker from "../worker/index.js";

test("web-dist contains APK-only download portal assets and guide PDF", () => {
  const required = [
    "web-dist/index.html",
    "web-dist/styles.css",
    "web-dist/main.js",
    "web-dist/goat-logo.jpg",
    "web-dist/goat-logo-round.png",
    "web-dist/icon-192.png",
    "web-dist/manifest.webmanifest",
    "web-dist/GOAT_APK_Complete_Guide.pdf",
  ];
  for (const relPath of required) {
    assert.equal(existsSync(relPath), true, `Expected built asset missing: ${relPath}`);
  }

  const removedWebAppFiles = [
    "web-dist/app.js",
    "web-dist/crypto-engines.js",
    "web-dist/goat-data.js",
    "web-dist/goat-logo.svg",
  ];
  for (const relPath of removedWebAppFiles) {
    assert.equal(existsSync(relPath), false, `Unused web-app asset should not exist: ${relPath}`);
  }
});

test("website logos match the exact binary APK launcher and brand logo files", () => {
  const pairs = [
    ["app/src/main/res/drawable-nodpi/img_goat_logo.jpg", "web-dist/goat-logo.jpg"],
    ["app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png", "web-dist/goat-logo-round.png"],
    ["app/src/main/res/mipmap-xxxhdpi/ic_launcher.png", "web-dist/icon-192.png"],
  ];
  for (const [androidPath, webPath] of pairs) {
    const androidBytes = readFileSync(androidPath);
    const webBytes = readFileSync(webPath);
    assert.equal(
      Buffer.compare(androidBytes, webBytes),
      0,
      `Logo mismatch between ${androidPath} and ${webPath}`,
    );
  }
});

test("index.html serves APK download & install instructions without PDF or GitHub Mirror buttons", () => {
  const html = readFileSync("web-dist/index.html", "utf8");
  assert.match(html, /href="\/GOAT\.apk"/);
  assert.match(html, /src="\/goat-logo-round\.png"/);
  assert.match(html, /src="\/goat-logo\.jpg"/);
  assert.match(html, /Install the GOAT App/i);
  assert.match(html, /How to Install GOAT\.apk/i);
  assert.match(html, /Share Link/i);
  assert.match(html, /Telegram Support/i);
  assert.doesNotMatch(html, /Complete Guide \(PDF\)/i);
  assert.doesNotMatch(html, /GitHub Mirror/i);
  assert.doesNotMatch(html, /mirror-download-link/i);
  assert.doesNotMatch(html, /GOAT_APK_Complete_Guide\.pdf/i);
});

test("Cloudflare Worker /api/health endpoint responds cleanly", async () => {
  const healthResp = await worker.fetch(new Request("https://goat.example.com/api/health"), {});
  assert.equal(healthResp.status, 200);
  const json = await healthResp.json();
  assert.equal(json.ok, true);
  assert.match(json.service, /GOAT/i);
});
