"use strict";

/* CarHome service worker.
   Cache-first for the same-origin static shell only.
   APK/ZIP downloads are deliberately never cached or intercepted,
   so downloads always come fresh from the network. */

var CACHE_NAME = "carhome-shell-v5";
var SHELL_ASSETS = [
  "./",
  "./index.html",
  "./styles.css",
  "./app.js",
  "./icon.svg",
  "./icon-192.png",
  "./icon-512.png",
  "./manifest.webmanifest"
];

self.addEventListener("install", function (event) {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then(function (cache) { return cache.addAll(SHELL_ASSETS); })
      .then(function () { return self.skipWaiting(); })
  );
});

self.addEventListener("activate", function (event) {
  event.waitUntil(
    caches.keys()
      .then(function (keys) {
        return Promise.all(keys.map(function (key) {
          return key === CACHE_NAME ? undefined : caches.delete(key);
        }));
      })
      .then(function () { return self.clients.claim(); })
  );
});

self.addEventListener("fetch", function (event) {
  var request = event.request;
  if (request.method !== "GET") return;

  var url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  /* Never intercept the APK download. */
  if (url.pathname.endsWith(".apk") || url.pathname.endsWith(".zip")) return;

  var isShell = SHELL_ASSETS.some(function (asset) {
    return new URL(asset, self.registration.scope).pathname === url.pathname;
  });
  if (!isShell && request.mode !== "navigate") return;

  event.respondWith(
    caches.match(request, { ignoreSearch: true }).then(function (cached) {
      var network = fetch(request).then(function (response) {
        if (response && response.ok) {
          var copy = response.clone();
          caches.open(CACHE_NAME).then(function (cache) {
            cache.put(request, copy);
          });
        }
        return response;
      }).catch(function () {
        return cached;
      });
      /* Cache-first: serve the shell instantly, refresh in background. */
      return cached || network;
    })
  );
});
