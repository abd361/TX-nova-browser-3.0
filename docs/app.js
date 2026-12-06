(() => {
  const DEFAULT_OWNER = "abd361";
  const DEFAULT_REPO = "TX-nova-browser-3.0";

  function detectRepoFromHost() {
    const host = window.location.hostname || "";
    const pathParts = window.location.pathname.split("/").filter(Boolean);
    if (host.endsWith(".github.io") && pathParts.length >= 1) {
      return {
        owner: host.replace(".github.io", ""),
        repo: pathParts[0],
      };
    }
    return { owner: DEFAULT_OWNER, repo: DEFAULT_REPO };
  }

  const { owner, repo } = detectRepoFromHost();
  const repoBaseUrl = `https://github.com/${owner}/${repo}`;
  const releasesUrl = `${repoBaseUrl}/releases`;
  const actionsUrl = `${repoBaseUrl}/actions`;
  const latestApkDirectUrl = `${releasesUrl}/latest/download/tx-nova-browser.apk`;

  const primaryBtn = document.getElementById("primaryApkDownload");
  const releasesFallbackLink = document.getElementById("releasesFallbackLink");
  const footerReleaseLink = document.getElementById("footerReleaseLink");
  const footerSourceLink = document.getElementById("footerSourceLink");
  const footerActionsLink = document.getElementById("footerActionsLink");
  const versionBadge = document.getElementById("versionBadge");
  const sizeBadge = document.getElementById("sizeBadge");

  if (primaryBtn) primaryBtn.href = latestApkDirectUrl;
  if (releasesFallbackLink) releasesFallbackLink.href = releasesUrl;
  if (footerReleaseLink) footerReleaseLink.href = releasesUrl;
  if (footerSourceLink) footerSourceLink.href = repoBaseUrl;
  if (footerActionsLink) footerActionsLink.href = actionsUrl;

  function formatMegabytes(bytes) {
    if (!bytes || Number.isNaN(bytes)) return "";
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  async function loadLatestRelease() {
    try {
      const response = await fetch(`https://api.github.com/repos/${owner}/${repo}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!response.ok) throw new Error("No published release yet");

      const release = await response.json();
      const assets = Array.isArray(release.assets) ? release.assets : [];
      const apkAsset = assets.find((a) => typeof a.name === "string" && a.name.endsWith(".apk"));

      if (release.tag_name && versionBadge) {
        versionBadge.textContent = `${release.tag_name} • Android 7.0+`;
      }

      if (apkAsset) {
        if (primaryBtn) primaryBtn.href = apkAsset.browser_download_url;
        const sizeText = formatMegabytes(apkAsset.size);
        const countText =
          typeof apkAsset.download_count === "number"
            ? `${apkAsset.download_count} downloads`
            : "Ready to install";
        if (sizeBadge) {
          sizeBadge.textContent = sizeText ? `${sizeText} • ${countText}` : countText;
        }
      } else if (sizeBadge) {
        sizeBadge.textContent = "APK available on GitHub Releases";
      }
    } catch {
      if (primaryBtn) primaryBtn.href = actionsUrl;
      if (sizeBadge) {
        sizeBadge.textContent = "Download latest APK artifact via GitHub Actions or Releases";
      }
    }
  }

  // Theme switcher matching TX NOVA Dark / Light modes
  const root = document.documentElement;
  const toggleBtn = document.getElementById("themeToggle");
  const themeIcon = document.getElementById("themeIcon");

  function applyTheme(theme) {
    root.setAttribute("data-theme", theme);
    if (themeIcon) {
      themeIcon.textContent = theme === "dark" ? "☀" : "🌙";
    }
    try {
      localStorage.setItem("tx_nova_site_theme", theme);
    } catch {
      // Ignore storage failures in strict private browsers
    }
  }

  let savedTheme = "dark";
  try {
    savedTheme = localStorage.getItem("tx_nova_site_theme") || "dark";
  } catch {
    savedTheme = "dark";
  }
  applyTheme(savedTheme);

  if (toggleBtn) {
    toggleBtn.addEventListener("click", () => {
      const current = root.getAttribute("data-theme") === "light" ? "light" : "dark";
      applyTheme(current === "dark" ? "light" : "dark");
    });
  }

  loadLatestRelease();
})();
