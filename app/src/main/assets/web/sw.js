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
    "revision": "8a530ac4f76a418efc61543a6a85a021"
  }, {
    "url": "selfcare-hero-os.html",
    "revision": "2d0e6fa7458f852fa7120bde8f8f73b8"
  }, {
    "url": "registerSW.js",
    "revision": "402b66900e731ca748771b6fc5e7a068"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "20b71601da47f9d99cf3b8c620df0c7d"
  }, {
    "url": "pwa-512x512.png",
    "revision": "e23d58b9dab23a4403a1d7fb3c7ec64d"
  }, {
    "url": "pwa-192x192.png",
    "revision": "3fcb2fe089e69cd54150cc2a3eca0caf"
  }, {
    "url": "life-systems-guide.html",
    "revision": "addb00f71be950006f04f388c999e858"
  }, {
    "url": "index.html",
    "revision": "6ade999ec856ebb2206a591b12b2ce81"
  }, {
    "url": "icon.svg",
    "revision": "4922b752ea59ec949ddb675728fd6969"
  }, {
    "url": "favicon.png",
    "revision": "d6a526a679f1933feecd1c91c23655df"
  }, {
    "url": "apple-touch-icon.png",
    "revision": "159cb7503f86a9ef3018e10232e9cc05"
  }, {
    "url": "assets/web-d4-F1iis.js",
    "revision": null
  }, {
    "url": "assets/web-DbN_WtA1.js",
    "revision": null
  }, {
    "url": "assets/index-bCMDZkxA.js",
    "revision": null
  }, {
    "url": "assets/index-B4f5NEXd.css",
    "revision": null
  }, {
    "url": "apple-touch-icon.png",
    "revision": "159cb7503f86a9ef3018e10232e9cc05"
  }, {
    "url": "favicon.png",
    "revision": "d6a526a679f1933feecd1c91c23655df"
  }, {
    "url": "icon.svg",
    "revision": "4922b752ea59ec949ddb675728fd6969"
  }, {
    "url": "pwa-192x192.png",
    "revision": "3fcb2fe089e69cd54150cc2a3eca0caf"
  }, {
    "url": "pwa-512x512.png",
    "revision": "e23d58b9dab23a4403a1d7fb3c7ec64d"
  }, {
    "url": "pwa-maskable-512x512.png",
    "revision": "20b71601da47f9d99cf3b8c620df0c7d"
  }, {
    "url": "manifest.webmanifest",
    "revision": "a42fd4815a2b0c54eef57a59fd5d4a5e"
  }], {});
  workbox.cleanupOutdatedCaches();
  workbox.registerRoute(new workbox.NavigationRoute(workbox.createHandlerBoundToURL("index.html")));

}));
