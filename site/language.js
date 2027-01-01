// Runs before the page is drawn, to choose the language without showing another one first.
const LANGUAGES = {
  en: "English", pt: "Português", es: "Español", fr: "Français", de: "Deutsch", it: "Italiano", id: "Indonesia", tr: "Türkçe",
  ru: "Русский", ar: "العربية", hi: "हिन्दी", bn: "বাংলা", zh: "中文", ja: "日本語", ko: "한국어",
};
const store = {
  get(key) { try { return localStorage.getItem(key); } catch { return null; } },
  set(key, value) { try { localStorage.setItem(key, value); } catch { /* private window */ } },
};
const language = (() => {
  const known = (code) => { const c = (code || "").toLowerCase().split("-")[0].replace(/^in$/, "id"); return LANGUAGES[c] ? c : null; };
  return known(new URLSearchParams(location.search).get("lang")) || known(store.get("language"))
    || navigator.languages.map(known).find(Boolean) || "en";
})();
// The same ?v= as this file, so a new page never gets old texts
const version = new URL(document.currentScript.src).search;
const texts = language === "en" ? Promise.resolve(null)
  : fetch(`lang/${language}.json${version}`).then((r) => (r.ok ? r.json() : null)).catch(() => null);
document.documentElement.classList.add("js", ...(language === "en" ? [] : ["waiting"]));
// A slow connection shows English instead of an empty page
setTimeout(() => document.documentElement.classList.remove("waiting"), 2500);
