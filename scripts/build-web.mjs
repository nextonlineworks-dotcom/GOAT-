import { cpSync, existsSync, mkdirSync, rmSync } from "node:fs";
import { join, resolve } from "node:path";

const rootDir = resolve(process.cwd());
const webSrc = join(rootDir, "web");
const outDir = join(rootDir, "web-dist");

rmSync(outDir, { recursive: true, force: true });
mkdirSync(outDir, { recursive: true });

if (!existsSync(webSrc)) {
  throw new Error(`Missing web source directory at ${webSrc}`);
}

// Keep exact APK logos synchronized from Android resources
const logoSyncMap = [
  ["app/src/main/res/drawable-nodpi/img_goat_logo.jpg", "goat-logo.jpg"],
  ["app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png", "goat-logo-round.png"],
  ["app/src/main/res/mipmap-xxxhdpi/ic_launcher.png", "icon-192.png"],
];

for (const [srcRel, destName] of logoSyncMap) {
  const srcPath = join(rootDir, srcRel);
  if (existsSync(srcPath)) {
    cpSync(srcPath, join(webSrc, destName));
  }
}

cpSync(webSrc, outDir, { recursive: true });

const guidePdf = join(rootDir, "GOAT_APK_Complete_Guide.pdf");
if (existsSync(guidePdf)) {
  cpSync(guidePdf, join(outDir, "GOAT_APK_Complete_Guide.pdf"));
}

console.log("[build-web] Built GOAT APK-only download portal into web-dist/");
