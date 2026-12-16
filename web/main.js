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
  } catch {
    // Keep clean default labels when offline or GitHub metadata is unavailable
  }
}

async function copyTextSafe(text) {
  if (navigator.clipboard && window.isSecureContext) {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch {
      // Fall back to execCommand below
    }
  }
  try {
    const ta = document.createElement("textarea");
    ta.value = text;
    ta.setAttribute("readonly", "");
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    const ok = document.execCommand("copy");
    document.body.removeChild(ta);
    return ok;
  } catch {
    return false;
  }
}

function openShareModal(shareUrl) {
  const modal = document.getElementById("share-modal");
  const urlInput = document.getElementById("share-url-input");
  const tgLink = document.getElementById("share-telegram-link");
  const waLink = document.getElementById("share-whatsapp-link");

  const shareMessage = "Download and install the official GOAT Android APK (GOAT.apk) here:";
  if (urlInput) urlInput.value = shareUrl;
  if (tgLink) {
    tgLink.href = `https://t.me/share/url?url=${encodeURIComponent(shareUrl)}&text=${encodeURIComponent(shareMessage)}`;
  }
  if (waLink) {
    waLink.href = `https://wa.me/?text=${encodeURIComponent(`${shareMessage} ${shareUrl}`)}`;
  }
  if (modal) modal.hidden = false;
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

  const shareModal = document.getElementById("share-modal");
  const shareModalClose = document.getElementById("share-modal-close");
  const shareCopyBtn = document.getElementById("share-copy-btn");
  const shareUrlInput = document.getElementById("share-url-input");

  shareModalClose?.addEventListener("click", () => {
    if (shareModal) shareModal.hidden = true;
  });
  shareModal?.addEventListener("click", (ev) => {
    if (ev.target === shareModal) shareModal.hidden = true;
  });
  shareCopyBtn?.addEventListener("click", async () => {
    const link = shareUrlInput?.value || window.location.origin;
    const copied = await copyTextSafe(link);
    showToast(copied ? "Download link copied to clipboard." : `Share this link: ${link}`);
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
      } catch (err) {
        if (err && err.name === "AbortError") return;
      }
    }
    const copied = await copyTextSafe(url);
    if (copied) {
      showToast("Download link copied to clipboard.");
    }
    openShareModal(url);
  });

  hydrateReleaseMetadata();
}

initPortal();
