const cacheName = "pomipaw-teahouse-v1";
const art = [
  "pomi",
  "ready",
  "pour",
  "nap",
  "wave",
  "studio",
  "chamomile",
  "strawberry",
  "citrus",
  "lavender",
  "blueberry",
  "cocoa",
];
const assets = [
  "./",
  "index.html",
  "style.css",
  "icons.js",
  "state.js",
  "app.js",
  "manifest.webmanifest",
  "assets/icon-192.png",
  "assets/icon-512.png",
  ...art.map((id) => "assets/" + id + ".webp"),
];
self.addEventListener("install", (e) =>
  e.waitUntil(
    caches
      .open(cacheName)
      .then((c) => c.addAll(assets))
      .then(() => self.skipWaiting()),
  ),
);
self.addEventListener("activate", (e) =>
  e.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((k) => k.startsWith("pomipaw-teahouse-") && k !== cacheName)
            .map((k) => caches.delete(k)),
        ),
      )
      .then(() => self.clients.claim()),
  ),
);
self.addEventListener("fetch", (e) => {
  if (
    e.request.method !== "GET" ||
    new URL(e.request.url).origin !== location.origin
  )
    return;
  e.respondWith(
    caches
      .open(cacheName)
      .then(
        async (cache) => (await cache.match(e.request)) || fetch(e.request),
      ),
  );
});
