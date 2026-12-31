// Removes short videos. Used by the Safari extension and by the site inside the app.
// Same addresses as Core/ShortUrls.swift. Nothing is stored or sent.
(() => {
  const whole = ["tiktok.com", "kwai.com", "kwai-video.com", "kw.ai"];
  const paths = {
    "youtube.com": /^\/shorts(\/.*)?$/,
    "instagram.com": /^\/(reels?(\/.*)?|[^/]+\/reel\/.+)$/,
    "facebook.com": /^\/(reels?(\/.*)?|share\/r\/.+|[^/]+\/reels?\/.+)$/,
    "snapchat.com": /^\/(@[^/]+\/)?spotlight(\/.*)?$/,
  };
  const belongs = (host, site) => host === site || host.endsWith("." + site);
  const short = (url) => {
    const host = url.hostname.toLowerCase();
    if (whole.some((site) => belongs(host, site))) return true;
    return Object.entries(paths).some(([site, path]) => belongs(host, site) && path.test(url.pathname.toLowerCase()));
  };
  if (typeof module !== "undefined") { module.exports = short; return; }

  // Shelves that hold only short videos; single links are found by address
  const shelves = "ytm-reel-shelf-renderer, ytm-shorts-lockup-view-model, ytd-reel-shelf-renderer, ytd-rich-shelf-renderer[is-shorts], grid-shelf-view-model";
  const clean = () => {
    if (short(location)) {
      if (whole.some((site) => belongs(location.hostname, site))) {
        window.stop();
        document.documentElement.replaceChildren();
      } else {
        location.replace(location.origin + "/");
      }
      return;
    }
    document.querySelectorAll("a[href]").forEach((link) => {
      const hide = link.protocol.startsWith("http") && short(link);
      if (hide) { link.style.setProperty("display", "none", "important"); link.dataset.screenless = ""; }
      // Sites reuse the same element for another address
      else if ("screenless" in link.dataset) { link.style.removeProperty("display"); delete link.dataset.screenless; }
    });
    document.querySelectorAll(shelves).forEach((shelf) => {
      if (!shelf.matches("grid-shelf-view-model") || shelf.querySelector('a[href*="/shorts/"]')) {
        shelf.style.setProperty("display", "none", "important");
      }
    });
  };
  // These sites change page without loading, which a content script is not told about
  clean();
  setInterval(clean, 500);
})();
