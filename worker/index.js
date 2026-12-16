const DEFAULT_CANDIDATE_REPOS = [
  "medrockonlineworks-cyber/GOAT",
  "nextonlineworks-dot/GOAT",
];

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
      // Try next repository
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
      // Try next mirror URL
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
        service: "GOAT Official Android APK Portal",
        timestamp: new Date().toISOString(),
      });
    }

    if (path === "/api/release") {
      const release = await resolveLatestRelease(env);
      return jsonResponse(release, 200);
    }

    if (path === "/GOAT.apk" || path === "/download" || path === "/download/GOAT.apk") {
      return handleApkDownload(request, env);
    }

    if (env && env.ASSETS) {
      const assetResponse = await env.ASSETS.fetch(request);
      if (assetResponse.status !== 404) {
        return assetResponse;
      }
      if (request.method === "GET") {
        const indexUrl = new URL("/", url.origin);
        return env.ASSETS.fetch(new Request(indexUrl.toString(), request));
      }
    }

    return new Response("Not Found", { status: 404 });
  },
};
