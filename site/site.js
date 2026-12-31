const $ = (s, root = document) => root.querySelector(s);
const $$ = (s, root = document) => [...root.querySelectorAll(s)];

// YouTube ids of the tutorials. Fill them in when the videos exist: the player replaces the notice.
const VIDEOS = { android: "", iphone: "" };
const SAID = {
  block_done: "Blocked. Look for the cancel button: there is none.",
  unlock_left: "One left today",
  unlock_none: "No unlocks left today",
};

async function start() {
  const said = { ...SAID };
  const found = await texts;
  if (found) {
    $$("[data-t]").forEach((e) => { if (found[e.dataset.t]) e.textContent = found[e.dataset.t]; });
    Object.keys(said).forEach((k) => { said[k] = found[k] || said[k]; });
    document.title = found.title || document.title;
    $$(".guide").forEach((g) => { g.dataset.next = found.next || g.dataset.next; });
    document.documentElement.lang = language === "zh" ? "zh-Hans" : language;
    document.documentElement.dir = language === "ar" ? "rtl" : "ltr";
  }
  document.documentElement.classList.remove("waiting");
  picker(); year(); demos(said); install(); videos(); downloads();
  await document.fonts.ready;
  if (window.gsap) motion();
}

function picker() {
  const select = $("#language");
  Object.entries(LANGUAGES).forEach(([code, name]) => select.add(new Option(name, code, false, code === language)));
  select.onchange = () => {
    store.set("language", select.value);
    const url = new URL(location); url.searchParams.set("lang", select.value); location.replace(url);
  };
}

function year() {
  const box = $("#dots"), input = $("#hours"), number = new Intl.NumberFormat(document.documentElement.lang);
  const dots = Array.from({ length: 365 }, (_, i) => { const d = document.createElement("i"); d.style.setProperty("--i", i % 73); return d; });
  box.append(...dots);
  const draw = () => {
    const days = Math.round(input.value * 365 / 16);
    $("#days").textContent = number.format(days);
    $("#hours-out").textContent = `${number.format(input.value)} h`;
    input.style.setProperty("--part", `${(input.value - input.min) / (input.max - input.min) * 100}%`);
    if (box.classList.contains("seen")) dots.forEach((d, i) => d.classList.toggle("lost", i < days));
  };
  input.oninput = draw;
  draw();
  seen(box, () => { box.classList.add("seen"); draw(); });
}

function seen(element, then, part = 0.35) {
  const watch = new IntersectionObserver(([entry]) => { if (entry.isIntersecting) { watch.disconnect(); then(); } }, { threshold: part });
  watch.observe(element);
}

function demos(said) {
  const clock = $("#clock"), block = $("#block");
  // One box per digit, so the numbers do not shake as they change
  const write = (time) => clock.replaceChildren(...[...time].map((c) => { const s = document.createElement("span"); s.textContent = c; if (c !== ":") s.className = "digit"; return s; }));
  write("24:00:00");
  block.onclick = () => {
    const end = Date.now() + 864e5;
    const tick = () => {
      const s = Math.max(0, Math.ceil((end - Date.now()) / 1000));
      write([s / 3600, s / 60 % 60, s % 60].map((n) => String(Math.floor(n)).padStart(2, "0")).join(":"));
    };
    // The button goes away, so the focus moves to what replaced it
    block.hidden = true;
    const note = $("#block-said"); note.textContent = said.block_done; note.tabIndex = -1; note.focus({ preventScroll: true });
    clock.closest(".demo").classList.add("on");
    tick(); setInterval(tick, 1000);
  };

  const shorts = $("#shorts"), set = (on) => shorts.setAttribute("aria-checked", on);
  shorts.onclick = () => { shorts.touched = true; set(shorts.getAttribute("aria-checked") !== "true"); };
  seen(shorts, () => setTimeout(() => { if (!shorts.touched) set(true); }, 900), 1);

  const day = $("#day");
  day.append(...Array.from({ length: 24 }, (_, h) => { const b = document.createElement("b"); b.className = h >= 22 || h < 6 ? "off" : ""; b.style.setProperty("--i", (h + 2) % 24); return b; }));
  seen(day, () => day.classList.add("seen"), 0.6);

  // A panel taller than the screen is read to its end before the next one covers it
  const fit = () => $$(".panel").forEach((p) => p.style.setProperty("top", `${Math.min(0, innerHeight - p.offsetHeight)}px`));
  addEventListener("resize", fit); fit(); document.fonts.ready.then(fit);

  $$(".token").forEach((token) => token.onclick = () => {
    token.disabled = true;
    $("#unlock-said").textContent = $$(".token:enabled").length ? said.unlock_left : said.unlock_none;
  });
}

function install() {
  const tabs = $$("[role=tab]"), names = ["android", "iphone"];
  const show = (name, focus) => {
    tabs.forEach((tab) => {
      const on = tab.id === `tab-${name}`;
      tab.setAttribute("aria-selected", on); tab.tabIndex = on ? 0 : -1;
      if (on && focus) tab.focus();
      $(`#${tab.getAttribute("aria-controls")}`).hidden = !on;
    });
    if (window.ScrollTrigger) ScrollTrigger.refresh();
  };
  tabs.forEach((tab, i) => {
    tab.onclick = () => show(names[i]);
    tab.onkeydown = (e) => { if (e.key === "ArrowRight" || e.key === "ArrowLeft") show(names[1 - i], true); };
  });
  $$("[data-go]").forEach((link) => link.onclick = (e) => {
    e.preventDefault(); show(link.dataset.go);
    $("#install").scrollIntoView(); $(`#tab-${link.dataset.go}`).focus({ preventScroll: true });
  });
  const apple = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
  const hash = location.hash.slice(1);
  show(names.includes(hash) ? hash : apple ? "iphone" : "android");
  if (names.includes(hash)) $("#install").scrollIntoView();
  if (apple) { const box = $(".hero .actions"); box.prepend(box.lastElementChild); $$(".button", box).forEach((b, i) => b.classList.toggle("main", i === 0)); }

  // One step open at a time; the progress stays for when the person comes back from another app
  $$(".guide").forEach((guide) => {
    const steps = $$(".steps > li", guide), key = `step-${guide.id}`;
    const open = (at, save) => {
      steps.forEach((step, i) => {
        step.classList.toggle("open", i === at); step.classList.toggle("done", i < at);
        $("button", step).setAttribute("aria-expanded", i === at);
        $("h3 + div", step).inert = i !== at;
      });
      if (save) store.set(key, at);
    };
    steps.forEach((step, i) => {
      const title = $("h3", step), button = document.createElement("button"), body = $("div", step);
      button.append(...title.childNodes); title.append(button);
      body.id = `${guide.id}-${i}`; button.setAttribute("aria-controls", body.id);
      const inside = document.createElement("div"); inside.append(...body.childNodes); body.append(inside);
      button.onclick = () => open(step.classList.contains("open") ? -1 : i, !step.classList.contains("open"));
      if (i < steps.length - 1) {
        const next = document.createElement("button"); next.className = "next"; next.textContent = guide.dataset.next;
        next.onclick = () => { open(i + 1, true); $("button", steps[i + 1]).focus(); };
        inside.append(next);
      }
    });
    open(Math.min(Number(store.get(key)) || 0, steps.length - 1));
  });
}

function videos() {
  $$("[data-video]").forEach((figure) => {
    const id = VIDEOS[figure.dataset.video];
    if (!id) return;
    const frame = document.createElement("iframe");
    frame.src = `https://www.youtube-nocookie.com/embed/${id}`; frame.loading = "lazy"; frame.allowFullscreen = true;
    frame.title = $("figcaption", figure).textContent;
    $(".soon", figure).replaceWith(frame);
  });
}

// The links in the page already work; this only points them to newer versions.
function downloads() {
  seen($("#install"), async () => {
    try {
      const list = await (await fetch("https://api.github.com/repos/walterneto0/ScreenLess/releases")).json();
      const file = (release, end) => release?.assets.find((a) => a.name.endsWith(end))?.browser_download_url;
      const links = {
        android: file(list.find((r) => !r.prerelease && file(r, ".apk")), ".apk"),
        iphone: file(list.find((r) => r.tag_name.startsWith("ios-") && file(r, ".ipa")), ".ipa"),
      };
      Object.entries(links).forEach(([name, url]) => { if (url) $(`[data-file=${name}]`).href = url; });
    } catch { /* offline or too many requests: keep the links */ }
  }, 0);
}

function motion() {
  gsap.registerPlugin(ScrollTrigger);
  const media = gsap.matchMedia();
  media.add("(prefers-reduced-motion: no-preference)", () => {
    const root = document.documentElement;
    root.classList.add("motion");
    const eyes = $$(".eye"), closed = { scaleY: 0.05, transformOrigin: "50% 62%" };

    // The phone wakes up when the page opens
    gsap.timeline()
      .from(".phone .body", { fill: "#141b14", duration: 0.7, ease: "power2.out" }, 0.1)
      .from(".glow", { opacity: 0, duration: 1.2 }, 0.1)
      .from(eyes, { ...closed, duration: 0.45, ease: "power4.out" }, 0.55)
      .from("h1, .hero-side > *", { y: 28, opacity: 0, duration: 0.8, stagger: 0.08, ease: "expo.out", clearProps: "all" }, 0.25);

    // The eyes follow the pointer
    const pupils = $$(".pupil").map((p) => [gsap.quickTo(p, "x", { duration: 0.5, ease: "power3" }), gsap.quickTo(p, "y", { duration: 0.5, ease: "power3" })]);
    const look = (e) => {
      const box = $(".phone").getBoundingClientRect();
      const x = gsap.utils.clamp(-1, 1, (e.clientX - box.left - box.width / 2) / innerWidth * 2.4);
      const y = gsap.utils.clamp(-0.4, 1, (e.clientY - box.top - box.height * 0.45) / innerHeight * 2);
      pupils.forEach(([px, py]) => { px(x * 30); py(y * 18); });
    };
    addEventListener("pointermove", look, { passive: true });

    // Lifting the eyes: the phone falls asleep and goes down, and the hills come from above
    gsap.timeline({ defaults: { ease: "none" }, scrollTrigger: { trigger: ".scene", start: "top top", end: "+=220%", pin: true, scrub: 0.6 } })
      .to("h1, .hero-side", { autoAlpha: 0, y: -60, duration: 0.8, immediateRender: false }, 0.2)
      .to(eyes, { ...closed, duration: 0.6, ease: "power2.in", immediateRender: false }, 0.5)
      .to(".phone .body", { fill: "#141b14", duration: 0.5, immediateRender: false }, 1.1)
      .to(".glow", { opacity: 0, duration: 0.5, immediateRender: false }, 1.1)
      .to(".phone", { y: "125vh", rotation: 8, duration: 2.2, ease: "power1.in" }, 1.4)
      .to(".night", { opacity: 0, duration: 2 }, 1.7)
      .from(".hills.near", { yPercent: -260, duration: 2.6, ease: "power1.out" }, 1.4)
      .from(".hills.middle", { yPercent: -120, duration: 2.6, ease: "power1.out" }, 1.4)
      .from(".hills.far", { yPercent: -70, duration: 2.6, ease: "power1.out" }, 1.4)
      .from(".sun", { y: "35vh", duration: 2.6, ease: "power1.out" }, 1.6)
      .from(".dawn-copy h2", { opacity: 0, fontVariationSettings: '"wdth" 75', duration: 1.2 }, 2.9)
      .from(".dawn-copy p", { opacity: 0, y: 24, duration: 0.8 }, 3.5)
      .to({}, { duration: 0.8 });

    // The Psalm is read word by word
    const psalm = $("#psalm"), text = psalm.textContent;
    const parts = window.Intl?.Segmenter ? [...new Intl.Segmenter(root.lang, { granularity: "word" }).segment(text)].map((s) => s.segment) : text.split(/(\s+)/);
    // Punctuation stays with its word, so a line never starts with a comma
    const words = parts.reduce((all, part) => { if (all.length && /^[\s\p{P}]+$/u.test(part)) all[all.length - 1] += part; else all.push(part); return all; }, []);
    psalm.replaceChildren(...words.map((w) => { const s = document.createElement("span"); s.textContent = w; return s; }));
    gsap.fromTo("#psalm span", { opacity: 0.18 }, { opacity: 1, stagger: 0.1, ease: "none", scrollTrigger: { trigger: psalm, start: "top 78%", end: "bottom 45%", scrub: 0.4 } });

    return () => { root.classList.remove("motion"); removeEventListener("pointermove", look); psalm.textContent = text; };
  });
}

start();
