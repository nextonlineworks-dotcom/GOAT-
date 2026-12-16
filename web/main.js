const THEME_KEY = "goat_portal_theme";

function applyTheme(theme) {
  const safeTheme = theme === "light" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", safeTheme);
  const icon = document.getElementById("theme-icon");
  if (icon) {
    icon.textContent = safeTheme === "light" ? "🌙" : "☀️";
  }
  try {
    localStorage.setItem(THEME_KEY, safeTheme);
  } catch {
    // Ignore storage quota errors
  }
}

function showToast(message) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  root.replaceChildren();
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = message;
  root.appendChild(el);
  setTimeout(() => {
    if (el.parentNode === root) root.removeChild(el);
  }, 3200);
}

function formatFileSize(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return null;
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

async function hydrateReleaseMetadata() {
  const versionEl = document.getElementById("meta-version");
  const sizeEl = document.getElementById("meta-size");
  const subtextEl = document.getElementById("download-subtext");
  const mirrorEl = document.getElementById("mirror-download-link");

  try {
    const resp = await fetch("/api/release", { cache: "no-store" });
    if (!resp.ok) return;
    const data = await resp.json();

    if (versionEl && data.version) {
      versionEl.textContent = `Version ${data.version}`;
    }
    const sizeLabel = formatFileSize(Number(data.sizeBytes));
    if (sizeEl && sizeLabel) {
      sizeEl.textContent = `${sizeLabel} • Android 8.0+`;
    }
    if (subtextEl) {
      const details = [
        data.version ? `v${data.version}` : null,
        sizeLabel,
        "Tap to download & install",
      ].filter(Boolean);
      subtextEl.textContent = details.join(" • ");
    }
    if (mirrorEl && data.directGithubApkUrl) {
      mirrorEl.setAttribute("href", data.directGithubApkUrl);
    }
  } catch {
    // Keep clean default labels when offline or GitHub metadata is unavailable
  }
}

function initPortal() {
  let savedTheme = "dark";
  try {
    savedTheme = localStorage.getItem(THEME_KEY) || "dark";
  } catch {
    savedTheme = "dark";
  }
  applyTheme(savedTheme);

  const themeBtn = document.getElementById("theme-toggle");
  themeBtn?.addEventListener("click", () => {
    const current = document.documentElement.getAttribute("data-theme") || "dark";
    applyTheme(current === "dark" ? "light" : "dark");
  });

  const primaryBtn = document.getElementById("primary-download-btn");
  primaryBtn?.addEventListener("click", () => {
    showToast("Downloading GOAT.apk — open the file after download to install.");
  });

  const shareBtn = document.getElementById("share-site-btn");
  shareBtn?.addEventListener("click", async () => {
    const url = window.location.origin;
    if (navigator.share) {
      try {
        await navigator.share({
          title: "Install GOAT Android APK",
          text: "Download and install the official GOAT.apk here:",
          url,
        });
        return;
      } catch {
        // Fall through to clipboard copy if share sheet dismissed
      }
    }
    try {
      await navigator.clipboard.writeText(url);
      showToast("Download link copied to clipboard.");
    } catch {
      showToast(`Share this link: ${url}`);
    }
  });

  hydrateReleaseMetadata();
}

initPortal();
