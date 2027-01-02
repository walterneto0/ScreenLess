const $ = (s, root = document) => root.querySelector(s);
const $$ = (s, root = document) => [...root.querySelectorAll(s)];

// Languages of each tutorial, in video/. The first one serves everybody else; without any, the notice stays.
const VIDEOS = { android: ["en", "pt", "es"], iphone: [] };
// The credits are in art/README.md. "dark" asks for dark text, on a light sky.
const PICTURES = [
  { file: "sierra-nevada", by: "Albert Bierstadt, 1868", at: "60%", page: "https://commons.wikimedia.org/wiki/File:Albert_Bierstadt_-_Among_the_Sierra_Nevada,_California_-_Google_Art_Project.jpg" },
  { file: "yosemite", by: "Albert Bierstadt, c. 1870", at: "60%", page: "https://commons.wikimedia.org/wiki/File:Albert_Bierstadt_-_Sunrise,_Yosemite_Valley_(c._1870).jpg" },
  { file: "river-of-light", by: "Frederic Edwin Church, 1877", at: "65%", page: "https://commons.wikimedia.org/wiki/File:El_Rio_de_Luz_(The_River_of_Light)_Frederic_Edwin_Church.jpg" },
  { file: "progress", by: "Asher Brown Durand, 1853", at: "40%", page: "https://commons.wikimedia.org/wiki/File:Progress_by_Asher_Brown_Durand.jpg" },
  { file: "oxbow", by: "Thomas Cole, 1836", at: "70%", page: "https://commons.wikimedia.org/wiki/File:View_from_Mount_Holyoke,_Northampton,_Massachusetts,_after_a_Thunderstorm%E2%80%94The_Oxbow_MET_DP-12550-007.jpg" },
  { file: "dnieper", by: "Arkhip Kuindzhi, 1881", at: "45%", dark: true, page: "https://commons.wikimedia.org/wiki/File:0817Ha._%D0%9A%D1%83%D0%B8%D0%BD%D0%B4%D0%B6%D0%B8_%D0%90._%D0%94%D0%BD%D0%B5%D0%BF%D1%80_%D1%83%D1%82%D1%80%D0%BE%D0%BC.jpg" },
  { file: "layers-of-light", by: "Fabrizio Lunardi, 2016", at: "60%", page: "https://commons.wikimedia.org/wiki/File:Layers_Of_Light_(182268107).jpeg" },
  { file: "pico-dos-marins", by: "Marcos Felipe Faria Terra Siqueira, 2015 (CC BY-SA 4.0)", at: "62%", page: "https://commons.wikimedia.org/wiki/File:Nascer_do_sol_no_Pico_dos_Marins.jpg" },
];
// Donations. While the key is empty, nothing about them shows. Only a random key is accepted:
// it is public, and a phone, email or CPF key would publish personal data.
const PIX = { key: "9f0ccc6c-b927-4ea0-80c0-68f2fa8eb543", name: "ScreenLess", city: "Brasil" };
const PIX_ROOM = 37; // what is left for the message in its field, after the key
const BRAZIL = /^(Brazil\/.+|America\/(Sao_Paulo|Noronha|Belem|Fortaleza|Recife|Araguaina|Maceio|Bahia|Campo_Grande|Cuiaba|Santarem|Porto_Velho|Boa_Vista|Manaus|Eirunepe|Rio_Branco|Porto_Acre))$/;

const SAID = {
  block_done: "Blocked. Look for the cancel button: there is none.",
  unlock_left: "One left today",
  unlock_none: "No unlocks left today",
  give_copied: "Copied. Now paste it in your bank app.",
  give_long: "The message is too long. Shorten it a little.",
};

async function start() {
  const said = { ...SAID };
  const found = await texts;
  if (found) {
    $$("[data-t]").forEach((e) => { if (found[e.dataset.t]) write(e, found[e.dataset.t]); });
    Object.keys(said).forEach((k) => { said[k] = found[k] || said[k]; });
    document.title = found.title || document.title;
    $$(".guide").forEach((g) => { g.dataset.next = found.next || g.dataset.next; });
    document.documentElement.lang = language === "zh" ? "zh-Hans" : language;
    document.documentElement.dir = language === "ar" ? "rtl" : "ltr";
  }
  document.documentElement.classList.remove("waiting");
  pictures(); picker(); year(); demos(said); install(); videos(); downloads(); donations(said);
  await document.fonts.ready;
  if (window.gsap) motion();
  // Only now the page has its final height: an address like #donate would stop at the wrong place before
  const goal = { "#donate": "#donate", "#android": "#install", "#iphone": "#install", "#install": "#install" }[location.hash];
  if (goal) $(goal).scrollIntoView({ behavior: "instant" });
}

// In the texts, **these marks** make strong words
function write(element, text) {
  element.replaceChildren(...text.split("**").map((part, i) => {
    if (i % 2 === 0) return part;
    const strong = document.createElement("strong"); strong.textContent = part; return strong;
  }));
}

// A drawn picture on opening and at each return; the button brings another one
let away = () => {};
function pictures() {
  const box = $("#picture"), dawn = $(".dawn"), credit = $("#credit"), night = $(".night");
  let now = Number(store.get("picture") ?? -1), left = [], turn = 0, inside = false;
  const next = async () => {
    // Every picture comes once before any repeats
    if (!left.length) left = PICTURES.map((_, i) => i);
    const others = left.filter((i) => i !== now), pick = others[Math.floor(Math.random() * others.length)];
    left = left.filter((i) => i !== pick); now = pick;
    const { file, by, at, dark, page } = PICTURES[pick], mine = ++turn, image = new Image();
    image.alt = ""; image.src = `art/${file}.webp`; image.style.objectPosition = `${at} 50%`; image.className = "coming";
    try { await image.decode(); } catch { return; } // offline: the picture on the page stays
    if (mine !== turn) return;
    const old = $$("img", box);
    box.append(image); image.offsetWidth; image.className = "";
    setTimeout(() => old.forEach((e) => e.remove()), 1000);
    dawn.classList.toggle("dark", Boolean(dark));
    credit.textContent = by; credit.href = page; store.set("picture", pick);
  };
  // The change happens while nobody sees it: covered by the night, or off the screen
  away = () => {
    const { top, bottom } = dawn.getBoundingClientRect();
    const covered = document.documentElement.classList.contains("motion") && getComputedStyle(night).opacity > 0.98;
    const seen = !covered && bottom > 0 && top < innerHeight;
    if (inside && !seen) next();
    inside = seen;
  };
  addEventListener("scroll", () => requestAnimationFrame(away), { passive: true });
  let spin = 0;
  $("#swap").onclick = () => { next(); $("#swap svg").style.transform = `rotate(${spin += 180}deg)`; };
  next();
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
  let shown = false;
  const draw = () => {
    const days = Math.round(input.value * 365 / 16);
    $("#days").textContent = number.format(days);
    $("#hours-out").textContent = `${number.format(input.value)} h`;
    input.style.setProperty("--part", `${(input.value - input.min) / (input.max - input.min) * 100}%`);
    dots.forEach((d, i) => d.classList.toggle("lost", shown && i < days));
  };
  input.oninput = draw;
  draw();
  inView(box, (on) => { shown = on; draw(); });
}

function once(element, then) {
  const watch = new IntersectionObserver(([entry]) => { if (entry.isIntersecting) { watch.disconnect(); then(); } });
  watch.observe(element);
}

// Tells each time the element comes in and goes out, in both directions
function inView(element, change) {
  let on = false;
  new IntersectionObserver(([entry]) => {
    const now = entry.intersectionRatio >= 0.3 || (on && entry.isIntersecting);
    if (now !== on) change(on = now);
  }, { threshold: [0, 0.3] }).observe(element);
}

// The panels stick, so one that was covered is still "in view": what counts is how much of it the next one hides
function panels(change) {
  const all = $$(".panel"), state = new Map();
  let waiting = false;
  const check = () => {
    waiting = false;
    all.forEach((panel, i) => {
      const top = panel.getBoundingClientRect().top, next = (all[i + 1] || $(".why")).getBoundingClientRect().top;
      const now = top < innerHeight * 0.5 && next > innerHeight * 0.5;
      if (now !== (state.get(panel) || false)) { state.set(panel, now); change(panel, now); }
    });
  };
  const ask = () => { if (!waiting) { waiting = true; requestAnimationFrame(check); } };
  addEventListener("scroll", ask, { passive: true }); addEventListener("resize", ask);
  check();
}

function demos(said) {
  const clock = $("#clock"), block = $("#block");
  // One box per digit, so the numbers do not shake as they change
  const show = (time) => clock.replaceChildren(...[...time].map((c) => { const s = document.createElement("span"); s.textContent = c; if (c !== ":") s.className = "digit"; return s; }));
  show("24:00:00");
  block.onclick = () => {
    const end = Date.now() + 864e5;
    const tick = () => {
      const s = Math.max(0, Math.ceil((end - Date.now()) / 1000));
      show([s / 3600, s / 60 % 60, s % 60].map((n) => String(Math.floor(n)).padStart(2, "0")).join(":"));
    };
    // The button goes away, so the focus moves to what replaced it
    block.hidden = true;
    const note = $("#block-said"); note.textContent = said.block_done; note.tabIndex = -1; note.focus({ preventScroll: true });
    clock.closest(".demo").classList.add("on");
    tick(); setInterval(tick, 1000);
  };

  const shorts = $("#shorts"), set = (on) => shorts.setAttribute("aria-checked", on);
  let touched = false, timer;
  shorts.onclick = () => { touched = true; set(shorts.getAttribute("aria-checked") !== "true"); };

  const day = $("#day");
  day.append(...Array.from({ length: 24 }, (_, h) => { const b = document.createElement("b"); b.className = h >= 22 || h < 6 ? "off" : ""; b.style.setProperty("--i", (h + 2) % 24); return b; }));

  // A panel taller than the screen is read to its end before the next one covers it
  const fit = () => { const tall = $("#tall").offsetHeight; $$(".panel").forEach((p) => p.style.setProperty("top", `${Math.min(0, tall - p.offsetHeight)}px`)); };
  addEventListener("resize", fit); fit(); document.fonts.ready.then(fit);

  $$(".token").forEach((token) => token.onclick = () => {
    token.disabled = true;
    $("#unlock-said").textContent = $$(".token:enabled").length ? said.unlock_left : said.unlock_none;
  });

  const hint = $("#unlock-said").textContent;
  panels((panel, on) => {
    panel.classList.toggle("on", on);
    // Each demonstration goes back to its start when it leaves, except the block: that one has no way back
    if (panel.contains(shorts)) {
      clearTimeout(timer);
      if (on) timer = setTimeout(() => { if (!touched) set(true); }, 900); else { touched = false; set(false); }
    }
    if (!on && panel.querySelector(".token")) {
      $$(".token").forEach((token) => { token.disabled = false; }); $("#unlock-said").textContent = hint;
    }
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
    const name = figure.dataset.video, all = VIDEOS[name];
    if (!all.length) return;
    const file = `video/${name}-${all.includes(language) ? language : all[0]}`, video = document.createElement("video");
    // Nothing but the cover is downloaded before the person asks for it
    Object.assign(video, { src: `${file}.mp4`, poster: `${file}.webp`, preload: "none", controls: true, playsInline: true, width: 1920, height: 1080 });
    video.setAttribute("aria-label", $("figcaption", figure).textContent);
    $(".soon", figure).replaceWith(video);
  });
}

/** The "copy and paste" code of the Central Bank's manual: id, length and value of each field, then a checksum. */
function pixCode({ key, name, city }, message = "") {
  const field = (id, value) => id + String(value.length).padStart(2, "0") + value;
  // Banks only accept plain letters here
  const plain = (text, size) => text.normalize("NFD").replace(/[^A-Za-z0-9 ]/g, "").slice(0, size).trim().toUpperCase();
  const code = field("00", "01") + field("26", field("00", "br.gov.bcb.pix") + field("01", key.toLowerCase()) + (message && field("02", message))) + field("52", "0000") +
    field("53", "986") + field("58", "BR") + field("59", plain(name, 25)) + field("60", plain(city, 15)) + field("62", field("05", "***")) + "6304";
  let sum = 0xffff;
  for (const letter of code) {
    sum ^= letter.charCodeAt(0) << 8;
    for (let i = 0; i < 8; i++) sum = (sum & 0x8000 ? (sum << 1) ^ 0x1021 : sum << 1) & 0xffff;
  }
  return code + sum.toString(16).toUpperCase().padStart(4, "0");
}

function donations(said) {
  if (!/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(PIX.key) || !PIX.name || !PIX.city) return;
  // Guessed by the phone itself, without asking any service where the person is
  const asked = location.hash === "#donate";
  const brazil = BRAZIL.test(Intl.DateTimeFormat().resolvedOptions().timeZone) || navigator.languages.some((l) => /^pt-BR$/i.test(l));
  if (!brazil && !asked) return;
  $("#donate").hidden = false;
  const arrow = $("#to-donate");
  arrow.hidden = false; inView(arrow, (on) => arrow.classList.toggle("on", on));

  const box = $("#pix"), text = $("#pix-text"), form = $("#give"), name = $("#give-name"), message = $("#give-message"), count = $("#give-count"), wrong = $("#give-wrong");
  const plain = (value) => value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[‘’]/g, "'").replace(/[^A-Za-z0-9 .,!?:'-]+/g, " ").replace(/\s+/g, " ").trim();
  const sender = () => (form.elements.who.value ? plain(name.value) : "");
  const room = () => PIX_ROOM - (sender() ? sender().length + 2 : 0);
  const check = () => {
    const used = plain(message.value).length;
    count.textContent = `${used}/${room()}`;
    if (used <= room()) wrong.textContent = "";
    return used <= room();
  };
  const choose = () => {
    const named = Boolean(form.elements.who.value);
    $("#give-name-box").hidden = !named; $("#give-privacy").hidden = named; name.required = named;
    check();
    if (window.ScrollTrigger) ScrollTrigger.refresh();
  };
  form.addEventListener("input", check); form.addEventListener("change", choose); choose();
  // One line only, as in the bank app
  message.addEventListener("keydown", (e) => { if (e.key === "Enter" && !e.isComposing) { e.preventDefault(); form.requestSubmit(); } });

  const draw = () => {
    const qr = qrcode(0, "M"); qr.addData(text.value); qr.make();
    $("#pix-code").innerHTML = qr.createSvgTag({ cellSize: 4, margin: 16, scalable: true });
  };
  form.addEventListener("submit", (e) => {
    e.preventDefault();
    if (!check()) { wrong.textContent = said.give_long; message.focus(); return; }
    const note = [sender(), plain(message.value)].filter(Boolean).join(": ");
    text.value = pixCode(PIX, note);
    $("#pix-name").textContent = PIX.name; $("#pix-note").textContent = note; $("#pix-said").textContent = ""; $("#pix-code").replaceChildren();
    box.showModal(); box.scrollTop = 0;
    if (window.qrcode) return draw();
    // Only downloaded by who opens it
    const script = document.createElement("script"); script.src = "vendor/qrcode.js"; script.onload = draw;
    document.head.append(script);
  });
  $("#pix-copy").addEventListener("click", async () => {
    let copied = true;
    // Refused by the browser: tries the old way, which at least leaves the text selected
    try { await navigator.clipboard.writeText(text.value); } catch { text.select(); copied = document.execCommand("copy"); }
    $("#pix-said").textContent = copied ? said.give_copied : "";
  });
  box.addEventListener("click", (e) => { if (e.target === box) box.close(); });
}

// The links in the page already work; this only points them to newer versions.
function downloads() {
  once($("#install"), async () => {
    try {
      const list = await (await fetch("https://api.github.com/repos/walterneto0/ScreenLess/releases")).json();
      const file = (release, end) => release?.assets.find((a) => a.name.endsWith(end))?.browser_download_url;
      const links = {
        android: file(list.find((r) => !r.prerelease && file(r, ".apk")), ".apk"),
        iphone: file(list.find((r) => r.tag_name.startsWith("ios-") && file(r, ".ipa")), ".ipa"),
      };
      Object.entries(links).forEach(([name, url]) => { if (url) $(`[data-file=${name}]`).href = url; });
    } catch { /* offline or too many requests: keep the links */ }
  });
}

function motion() {
  gsap.registerPlugin(ScrollTrigger);
  const media = gsap.matchMedia();
  media.add("(prefers-reduced-motion: no-preference)", () => {
    const root = document.documentElement;
    root.classList.add("motion");
    // Two animations share the phone: waking up (time) and falling asleep (scroll). Each changes only its own numbers,
    // and this draws the result. If both changed the elements, the phone could stay asleep on the way back.
    const eyes = $$(".eye"), words = [$(".hero h1"), $(".hero-side")], color = gsap.utils.interpolate("#141b14", "#0ec926");
    const wake = { light: 0, eyes: 0, words: 0 }, sleep = { light: 0, eyes: 0, words: 0 };
    const draw = () => {
      const light = wake.light * (1 - sleep.light), shown = wake.words * (1 - sleep.words);
      gsap.set(".phone .body", { fill: color(light) });
      gsap.set(".glow", { opacity: light });
      gsap.set(eyes, { scaleY: 0.05 + 0.95 * wake.eyes * (1 - sleep.eyes), transformOrigin: "50% 62%" });
      gsap.set(words, { autoAlpha: shown, y: 28 * (1 - wake.words) - 60 * sleep.words });
    };
    draw();
    gsap.timeline({ onUpdate: draw })
      .to(wake, { light: 1, duration: 0.7, ease: "power2.out" }, 0.1)
      .to(wake, { words: 1, duration: 0.8, ease: "expo.out" }, 0.25)
      .to(wake, { eyes: 1, duration: 0.45, ease: "power4.out" }, 0.55);

    // The eyes follow the pointer
    const pupils = $$(".pupil").map((p) => [gsap.quickTo(p, "x", { duration: 0.5, ease: "power3" }), gsap.quickTo(p, "y", { duration: 0.5, ease: "power3" })]);
    const look = (e) => {
      const box = $(".phone").getBoundingClientRect();
      const x = gsap.utils.clamp(-1, 1, (e.clientX - box.left - box.width / 2) / innerWidth * 2.4);
      const y = gsap.utils.clamp(-0.4, 1, (e.clientY - box.top - box.height * 0.45) / innerHeight * 2);
      pupils.forEach(([px, py]) => { px(x * 30); py(y * 18); });
    };
    addEventListener("pointermove", look, { passive: true });

    // Who stays still at the opening sees the phone look down at the arrow and dip, once. The page itself never
    // scrolls alone. It moves the drawing inside .phone, because the scroll already moves .phone.
    const more = $("#more");
    gsap.from(more, { opacity: 0, duration: 0.6, delay: 1.2 });
    const nudge = gsap.timeline({ delay: 4, onStart: () => pupils.forEach(([px, py]) => { px(0); py(18); }), onComplete: () => pupils.forEach(([, py]) => py(0)) })
      .to(".phone svg", { y: 22, duration: 0.45, ease: "power2.inOut", repeat: 3, yoyo: true }, 0.35)
      .to(more, { y: 8, duration: 0.45, ease: "power2.inOut", repeat: 3, yoyo: true }, 0.35);
    const calm = () => {
      removeEventListener("scroll", calm); removeEventListener("pointerdown", calm); removeEventListener("keydown", calm);
      if (nudge.progress() === 1) return;
      if (nudge.time() > 0) pupils.forEach(([, py]) => py(0));
      nudge.kill(); gsap.to([".phone svg", more], { y: 0, duration: 0.3 });
    };
    if (scrollY > 0) calm();
    addEventListener("scroll", calm, { passive: true }); addEventListener("pointerdown", calm, { passive: true }); addEventListener("keydown", calm);

    // Lifting the eyes: the phone falls asleep and goes down, and the picture appears behind it.
    const lift = gsap.timeline({ defaults: { ease: "none" }, onUpdate: () => { draw(); away(); }, scrollTrigger: { trigger: ".scene", start: "top top", end: "+=220%", pin: true, scrub: 0.6 } })
      .to(sleep, { words: 1, duration: 0.8 }, 0.2)
      .to(sleep, { eyes: 1, duration: 0.6, ease: "power2.in" }, 0.5)
      .to(sleep, { light: 1, duration: 0.5 }, 1.1)
      .fromTo(".phone", { y: 0, rotation: 0 }, { y: () => innerHeight * 1.25, rotation: 8, duration: 2.2, ease: "power1.in" }, 1.4)
      .fromTo(".night", { opacity: 1 }, { opacity: 0, duration: 2 }, 1.7)
      .fromTo(".picture", { yPercent: -6 }, { yPercent: 6, duration: 3.7 }, 1.4)
      .from(".picture-bar", { autoAlpha: 0, duration: 0.6 }, 3.3)
      .from(".dawn-copy h2", { opacity: 0, fontVariationSettings: '"wdth" 75', duration: 1.2 }, 2.9)
      .from(".dawn-copy p", { opacity: 0, y: 24, duration: 0.8 }, 3.5)
      .to({}, { duration: 0.8 });
    // The picture is ready only at the end of the scene, where a plain link would not stop
    more.onclick = (e) => {
      e.preventDefault();
      const { end } = lift.scrollTrigger;
      if (scrollY < end - innerHeight / 2) scrollTo({ top: end }); else $("#year").scrollIntoView();
    };

    // The Psalm is read word by word
    const psalm = $("#psalm"), text = psalm.textContent;
    const parts = window.Intl?.Segmenter ? [...new Intl.Segmenter(root.lang, { granularity: "word" }).segment(text)].map((s) => s.segment) : text.split(/(\s+)/);
    // Punctuation stays with its word, so a line never starts with a comma
    const pieces = parts.reduce((all, part) => { if (all.length && /^[\s\p{P}]+$/u.test(part)) all[all.length - 1] += part; else all.push(part); return all; }, []);
    psalm.replaceChildren(...pieces.map((w) => { const s = document.createElement("span"); s.textContent = w; return s; }));
    gsap.fromTo("#psalm span", { opacity: 0.18 }, { opacity: 1, stagger: 0.1, ease: "none", scrollTrigger: { trigger: psalm, start: "top 78%", end: "bottom 45%", scrub: 0.4 } });

    return () => { root.classList.remove("motion"); calm(); more.onclick = null; removeEventListener("pointermove", look); psalm.textContent = text; };
  });
}

start();
