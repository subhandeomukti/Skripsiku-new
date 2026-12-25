const CACHE_NAME = "kalam-portal-v1.1.1";
const CORE_ASSETS = [
  "./",
  "./index.html",
  "./ruang-kuliah.html",
  "./ruang-kuliah.js",
  "./ruang-kuliah.webmanifest",
  "./kalam-dev.html",
  "./kalam-dev.webmanifest",
  "./styles.css",
  "./studio.css",
  "./app.js",
  "./manifest.webmanifest",
  "./js/firebase-core.js",
  "./js/academic-data.js",
  "./js/studio-view.js",
  "./js/ai-template-prayer-admin.js",
  "./assets/skripsiku-icon.png",
  "./assets/kalam-banner.png"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(CORE_ASSETS)).catch(() => {})
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  const url = new URL(event.request.url);
  if (
    event.request.method !== "GET" ||
    url.origin !== self.location.origin ||
    url.pathname.endsWith(".apk")
  ) {
    return;
  }

  const isDynamic =
    event.request.mode === "navigate" ||
    url.pathname.endsWith(".html") ||
    url.pathname.endsWith(".css") ||
    url.pathname.endsWith(".webmanifest") ||
    url.pathname.includes("/js/") ||
    url.pathname.endsWith("download-config.js") ||
    url.pathname.endsWith("version.json") ||
    url.pathname.endsWith("ruang-kuliah.js") ||
    url.pathname.endsWith("app.js");

  if (isDynamic) {
    event.respondWith(
      fetch(event.request)
        .then((response) => {
          if (response.ok) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return response;
        })
        .catch(() => caches.match(event.request))
    );
    return;
  }

  event.respondWith(
    caches.match(event.request).then((cached) => {
      return (
        cached ||
        fetch(event.request).then((response) => {
          if (response.ok) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return response;
        })
      );
    })
  );
});
