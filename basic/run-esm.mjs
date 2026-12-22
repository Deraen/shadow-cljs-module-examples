// the bundled external index has to run before the shadow-cljs output
await import("./out/esm-ext/external.js");
await import("./out/esm/main.js");
