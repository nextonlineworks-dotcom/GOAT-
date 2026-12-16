const DEFAULT_CANDIDATE_REPOS = [
  "medrockonlineworks-cyber/GOAT",
  "nextonlineworks-dot/GOAT",
];

const COUNTRY_PREFIXES = [
  "251", "254", "256", "255", "234", "233", "971", "966", "27", "20", "91", "44", "1",
];

const ADMIN_PHONE_SALT = "GOAT_ADMIN_PHONE_SALT_V1:";
const ADMIN_PHONE_SHA256_HEX =
  "0682337ae6f18b42454bb412c26cc3929495a183adc9073043663b0697e3c341";
const ADMIN_PASSWORD_PBKDF2_RECORD =
  "PBKDF2WithHmacSHA1:100000:MHoO5xbd9Sw0/BaPjW1Gtg==:27dYZ8MvokFGf6GUMQo/BESi+NaVyBbo4jVYOilQpc4=";

function getCandidateRepos(env) {
  const configured = (env && typeof env.GITHUB_REPO === "string" && env.GITHUB_REPO.trim())
    ? [env.GITHUB_REPO.trim()]
    : [];
  const seen = new Set(configured);
  for (const repo of DEFAULT_CANDIDATE_REPOS) {
    if (!seen.has(repo)) {
      configured.push(repo);
      seen.add(repo);
    }
  }
  return configured;
}

export function normalizePhone(rawPhone) {
  const trimmed = String(rawPhone || "").trim().toUpperCase();
  if (trimmed === "ALL") return "ALL";
  let digits = trimmed.replace(/\D+/g, "");
  if (!digits) return "";
  for (const prefix of COUNTRY_PREFIXES) {
    if (digits.startsWith(prefix) && digits.length - prefix.length >= 9) {
      digits = digits.slice(prefix.length);
      break;
    }
  }
  digits = digits.replace(/^0+/, "");
  return digits || "0";
}

function constantTimeEqual(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a[i] ^ b[i];
  }
  return diff === 0;
}

function hexToBytes(hex) {
  const bytes = new Uint8Array(hex.length / 2);
  for (let i = 0; i < bytes.length; i++) {
    bytes[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return bytes;
}

function base64ToBytes(b64) {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

export async function isReservedAdminPhone(rawPhone) {
  const canonical = normalizePhone(rawPhone);
  if (!canonical || canonical === "ALL") return false;
  const data = new TextEncoder().encode(ADMIN_PHONE_SALT + canonical);
  const actual = new Uint8Array(await crypto.subtle.digest("SHA-256", data));
  const expected = hexToBytes(ADMIN_PHONE_SHA256_HEX);
  return constantTimeEqual(actual, expected);
}

export async function verifyAdminCredentials(rawPhone, rawPassword) {
  if (!(await isReservedAdminPhone(rawPhone))) return false;
  const parts = ADMIN_PASSWORD_PBKDF2_RECORD.split(":");
  if (parts.length !== 4) return false;
  const iterations = parseInt(parts[1], 10);
  const salt = base64ToBytes(parts[2]);
  const expectedHash = base64ToBytes(parts[3]);
  const hashName = parts[0].includes("SHA256") ? "SHA-256" : "SHA-1";
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(String(rawPassword || "")),
    "PBKDF2",
    false,
    ["deriveBits"],
  );
  const derivedBits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", hash: hashName, salt, iterations },
    keyMaterial,
    expectedHash.length * 8,
  );
  return constantTimeEqual(new Uint8Array(derivedBits), expectedHash);
}

async function resolveLatestRelease(env) {
  const repos = getCandidateRepos(env);
  for (const repo of repos) {
    const apiUrl = `https://api.github.com/repos/${repo}/releases/latest`;
    try {
      const resp = await fetch(apiUrl, {
        headers: {
          "Accept": "application/vnd.github+json",
          "User-Agent": "GOAT-Cloudflare-Worker/1.0",
        },
        cf: { cacheTtl: 300, cacheEverything: true },
      });
      if (!resp.ok) continue;
      const data = await resp.json();
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const apkAsset =
        assets.find((a) => String(a.name || "").toLowerCase() === "goat.apk") ||
        assets.find((a) => String(a.name || "").toLowerCase().endsWith(".apk")) ||
        null;
      const version = String(data.tag_name || data.name || "latest").replace(/^v/i, "");
      const directGithubApkUrl = apkAsset?.browser_download_url ||
        `https://github.com/${repo}/releases/latest/download/GOAT.apk`;
      return {
        ok: true,
        repo,
        tagName: data.tag_name || `v${version}`,
        version,
        releaseName: data.name || `GOAT ${data.tag_name || ""}`.trim(),
        notes: data.body || "Latest official GOAT Android APK release.",
        sizeBytes: apkAsset?.size || 0,
        downloadCount: apkAsset?.download_count || 0,
        publishedAt: data.published_at || data.created_at || null,
        downloadUrl: "/GOAT.apk",
        directGithubApkUrl,
        githubReleasesUrl: `https://github.com/${repo}/releases`,
        guidePdfUrl: "/GOAT_APK_Complete_Guide.pdf",
      };
    } catch {
      // try next repo
    }
  }

  const fallbackRepo = repos[0];
  return {
    ok: false,
    repo: fallbackRepo,
    tagName: "latest",
    version: "1.0",
    releaseName: "GOAT Official Android APK",
    notes: "Download the latest GOAT Android APK build from GitHub Releases.",
    sizeBytes: 0,
    downloadCount: 0,
    publishedAt: null,
    downloadUrl: "/GOAT.apk",
    directGithubApkUrl: `https://github.com/${fallbackRepo}/releases/latest/download/GOAT.apk`,
    githubReleasesUrl: `https://github.com/${fallbackRepo}/releases`,
    guidePdfUrl: "/GOAT_APK_Complete_Guide.pdf",
  };
}

async function handleApkDownload(request, env) {
  const release = await resolveLatestRelease(env);
  const candidateUrls = [
    release.directGithubApkUrl,
    ...getCandidateRepos(env).map((r) => `https://github.com/${r}/releases/latest/download/GOAT.apk`),
  ];

  const seen = new Set();
  for (const targetUrl of candidateUrls) {
    if (!targetUrl || seen.has(targetUrl)) continue;
    seen.add(targetUrl);
    try {
      const upstream = await fetch(targetUrl, {
        method: request.method === "HEAD" ? "HEAD" : "GET",
        redirect: "follow",
        headers: {
          "User-Agent": "GOAT-Cloudflare-Worker/1.0",
          "Accept": "application/vnd.android.package-archive, application/octet-stream, */*",
        },
      });
      if (upstream.ok) {
        const headers = new Headers();
        headers.set("Content-Type", "application/vnd.android.package-archive");
        headers.set("Content-Disposition", 'attachment; filename="GOAT.apk"');
        headers.set("Cache-Control", "public, max-age=300");
        headers.set("X-GOAT-Release-Repo", release.repo);
        headers.set("X-GOAT-Release-Version", release.tagName);
        const contentLen = upstream.headers.get("content-length");
        if (contentLen) headers.set("Content-Length", contentLen);
        return new Response(request.method === "HEAD" ? null : upstream.body, {
          status: 200,
          headers,
        });
      }
    } catch {
      // try next mirror URL
    }
  }

  return Response.redirect(release.githubReleasesUrl, 302);
}

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
    },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;

    if (path === "/api/health") {
      return jsonResponse({
        ok: true,
        service: "GOAT Web App & Android APK Hub",
        timestamp: new Date().toISOString(),
      });
    }

    if (path === "/api/release") {
      const release = await resolveLatestRelease(env);
      return jsonResponse(release, 200);
    }

    if (path === "/api/crypto/verify-admin" && request.method === "POST") {
      try {
        const body = await request.json();
        const phone = String(body?.phone || "");
        const password = String(body?.password || "");
        const reserved = await isReservedAdminPhone(phone);
        const valid = reserved ? await verifyAdminCredentials(phone, password) : false;
        return jsonResponse({ ok: valid, isAdminPhone: reserved });
      } catch {
        return jsonResponse({ ok: false, isAdminPhone: false }, 400);
      }
    }

    if (path === "/GOAT.apk" || path === "/download" || path === "/download/GOAT.apk") {
      return handleApkDownload(request, env);
    }

    // Try serving static asset from ./web-dist first
    if (env && env.ASSETS) {
      const assetResponse = await env.ASSETS.fetch(request);
      if (assetResponse.status !== 404) {
        return assetResponse;
      }
      // Fallback to SPA root index.html for client-side routes
      if (request.method === "GET") {
        const indexUrl = new URL("/", url.origin);
        return env.ASSETS.fetch(new Request(indexUrl.toString(), request));
      }
    }

    return new Response("Not Found", { status: 404 });
  },
};
