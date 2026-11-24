/**
 * Copyright 2018 Google Inc. All Rights Reserved.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// If the loader is already loaded, just stop.
if (!self.define) {
  let registry = {};

  // Used for `eval` and `importScripts` where we can't get script URL by other means.
  // In both cases, it's safe to use a global var because those functions are synchronous.
  let nextDefineUri;

  const singleRequire = (uri, parentUri) => {
    uri = new URL(uri + ".js", parentUri).href;
    return registry[uri] || (
      
        new Promise(resolve => {
          if ("document" in self) {
            const script = document.createElement("script");
            script.src = uri;
            script.onload = resolve;
            document.head.appendChild(script);
          } else {
            nextDefineUri = uri;
            importScripts(uri);
            resolve();
          }
        })
      
      .then(() => {
        let promise = registry[uri];
        if (!promise) {
          throw new Error(`Module ${uri} didn’t register its module`);
        }
        return promise;
      })
    );
  };

  self.define = (depsNames, factory) => {
    const uri = nextDefineUri || ("document" in self ? document.currentScript.src : "") || location.href;
    if (registry[uri]) {
      // Module is already loading or loaded.
      return;
    }
    let exports = {};
    const require = depUri => singleRequire(depUri, uri);
    const specialDeps = {
      module: { uri },
      exports,
      require
    };
    registry[uri] = Promise.all(depsNames.map(
      depName => specialDeps[depName] || require(depName)
    )).then(deps => {
      factory(...deps);
      return exports;
    });
  };
}
define(['./workbox-7e5eb42b'], (function (workbox) { 'use strict';

  self.skipWaiting();
  workbox.clientsClaim();
  /**
   * The precacheAndRoute() method efficiently caches and responds to
   * requests for URLs in the manifest.
   * See https://goo.gl/S9QRab
   */
  workbox.precacheAndRoute([{
    "url": "timeblocking.html",
    "revision": "65ffc8dd30f3859493614a6dbfe6f00f"
  }, {
    "url": "selfcare-hero-os.html",
    "revision": "4e22d6b0d56b7b357f59760d12f0c5b4"
  }, {
    "url": "registerSW.js",
    "revision": "402b66900e731ca748771b6fc5e7a068"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "88630dc3c629bbcda649b7e2b4870ddf"
  }, {
    "url": "pwa-512x512.png",
    "revision": "ab51eb5c44f2d6ad81e611bf59e6c84d"
  }, {
    "url": "pwa-192x192.png",
    "revision": "c734670df4fcce0d4e553bb7b44b60ac"
  }, {
    "url": "life-systems-guide.html",
    "revision": "82324c9fcbb0f18871409d77684eeaf2"
  }, {
    "url": "index.html",
    "revision": "578ff77e01a2ad0e1acb4492365a44da"
  }, {
    "url": "icon.svg",
    "revision": "529c5dc956fd677f0bbb9d54102be793"
  }, {
    "url": "favicon.png",
    "revision": "641444064953ea3ac608db538332f148"
  }, {
    "url": "apple-touch-icon.png",
    "revision": "643329d661faf3c84accdb3a4b9c7674"
  }, {
    "url": "assets/web-DV8AIsvA.js",
    "revision": null
  }, {
    "url": "assets/web-BVZc0OsB.js",
    "revision": null
  }, {
    "url": "assets/index-CGTABYnY.css",
    "revision": null
  }, {
    "url": "assets/index-Bs-Vuq21.js",
    "revision": null
  }, {
    "url": "apple-touch-icon.png",
    "revision": "643329d661faf3c84accdb3a4b9c7674"
  }, {
    "url": "favicon.png",
    "revision": "641444064953ea3ac608db538332f148"
  }, {
    "url": "icon.svg",
    "revision": "529c5dc956fd677f0bbb9d54102be793"
  }, {
    "url": "pwa-192x192.png",
    "revision": "c734670df4fcce0d4e553bb7b44b60ac"
  }, {
    "url": "pwa-512x512.png",
    "revision": "ab51eb5c44f2d6ad81e611bf59e6c84d"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "88630dc3c629bbcda649b7e2b4870ddf"
  }, {
    "url": "manifest.webmanifest",
    "revision": "701cb17e07d26418ebc440db8497b90d"
  }], {});
  workbox.cleanupOutdatedCaches();
  workbox.registerRoute(new workbox.NavigationRoute(workbox.createHandlerBoundToURL("index.html")));

}));
