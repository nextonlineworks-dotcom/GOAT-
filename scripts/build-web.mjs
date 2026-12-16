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

cpSync(webSrc, outDir, { recursive: true });

const guidePdf = join(rootDir, "GOAT_APK_Complete_Guide.pdf");
if (existsSync(guidePdf)) {
  cpSync(guidePdf, join(outDir, "GOAT_APK_Complete_Guide.pdf"));
}

console.log("[build-web] Built GOAT web portal + assets into web-dist/");
