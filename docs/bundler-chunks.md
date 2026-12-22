# Bundler chunks

With per-module index files, the bundler's output has more files than the
index files: esbuild and webpack both add chunks of their own, Rolldown only a
small one. This explains where they come from in
[`reagent-esbuild`](../reagent-esbuild/),
[`reagent-webpack`](../reagent-webpack/),
[`reagent-rolldown`](../reagent-rolldown/) and
[`reagent-vite`](../reagent-vite/).

All bundlers see the same input: `index.js` is the entry point, and its
`import("./index.editor.js")` and `import("./index.map.js")` are split points.
Each split point becomes a file that loads on demand.

## esbuild

`esbuild --bundle --splitting --format=esm` (sizes minified, release build):

| File | Contains | Why it's a separate file |
|---|---|---|
| `index.js` (210 KB) | react-dom, scheduler, the loader | the entry point |
| `chunk-*.js` (8 KB) | react | both `index.js` (react-dom) and `index.map` (react-map-gl) use it |
| `chunk-*.js` (638 B) | esbuild's CommonJS interop helpers | every output uses them |
| `index.editor-*.js` (200 KB) | quill, parchment, lodash parts | only the editor uses them, so they stay in the split point's file |
| `index.map-*.js` (14 KB) | react-map-gl | the split point |
| `chunk-*.js` (1 MB) | maplibre-gl | both `index.map` and react-map-gl's own `import('maplibre-gl')` reach it |
| `maplibre-gl-*.js` (2 KB) | maplibre-gl's exports only | the target of react-map-gl's `import()`, which re-exports the 1 MB chunk |

esbuild has one rule: code that more than one entry point or `import()` target
reaches goes into a shared chunk. An entry point never imports another entry
point. Each entry point has only the code unique to it, and imports the
shared chunks.

That is what keeps React a single instance. Hooks, context and the renderer
only work if every part of the app gets the same React. React can't stay in
`index.js`, because `index.map` would then have to import `index.js`, so esbuild
moves it into a chunk that both import.

esbuild has no setting for where code goes (unlike Rollup's `manualChunks`). Without
`--splitting`, it inlines the `import()` targets into `index.js`, so the
editor and map packages would load on the home page again. The only other way
is to bundle each index file separately, with a plugin that makes the module
indexes take React from the base bundle instead of bundling their own copy.

## webpack

webpack 5 with `output.module` (ES module output), production mode:

| File | Contains | Why it's a separate file |
|---|---|---|
| `index.js` (215 KB) | react, react-dom, scheduler, webpack runtime, the loader | the entry point |
| `108-*.js` (115 B) | `index.editor.js` itself | the split point |
| `200-*.js` (194 KB) | quill and its dependencies | large `node_modules` code, see below |
| `634-*.js` (443 B) | `index.map.js` itself | the split point |
| `76-*.js` (1 MB) | maplibre-gl, react-map-gl | large `node_modules` code, see below |

React stays in `index.js`. webpack's runtime tracks which modules are loaded,
so a chunk loaded later can use a module that's already in `index.js`, and
webpack doesn't need to move shared code out of the entry point.

The extra chunks come from `optimization.splitChunks`. Its default
`defaultVendors` group moves `node_modules` code over about 20 KB in a part that
loads on demand into its own chunk. So each split point becomes a tiny chunk
with the index code and a large chunk with the libraries. Both load at the same
time, so this costs one extra request.

To get one file per split point:

```js
optimization: {
  splitChunks: { cacheGroups: { default: false, defaultVendors: false } },
}
```

Code that several split points share is then copied into each of them. Here
they share nothing besides React, which is already in `index.js`. This hasn't
been tried in the example.

The chunk names are webpack's numeric ids. Naming them would need
`/* webpackChunkName */` comments in the `import()` calls, which shadow-cljs
generates.

## Rolldown and Vite

Rolldown with `format: "esm"`, minified (Vite 8 `vite build` gives the same
files, since it uses Rolldown):

| File | Contains | Why it's a separate file |
|---|---|---|
| `index.js` (221 KB) | react, react-dom, scheduler, the loader | the entry point |
| `index.editor-*.js` (199 KB) | quill and its dependencies | the split point |
| `index.map-*.js` (1 MB) | maplibre-gl, react-map-gl | the split point |
| `maplibre-gl-*.js` (2 KB) | maplibre-gl's exports only | the target of react-map-gl's `import('maplibre-gl')`, which re-exports from `index.map-*.js` |

Like Rollup, Rolldown lets a chunk import from the entry point: the split
point files `import ... from "./index.js"` to get React. So React stays in
`index.js` without a runtime like webpack's, and nothing else needs a shared
chunk. maplibre-gl only ends up in `index.map-*.js`, because both routes to it
start from there.

To split the libraries from the index code, as webpack does,
`output.codeSplitting` (Rolldown) or `build.rolldownOptions.output.codeSplitting`
(Vite) can put `node_modules` code into groups of its own. This hasn't been
tried in the examples.

## Caching

The library chunks have content hashes in their names, and their content only
depends on the library code. When only CLJS code changes, they keep the same
name and content and can stay cached, and only the shadow-cljs output changes.
When a CLJS change doesn't change which npm packages or exports are used,
shadow-cljs writes the same index files, and the bundler output doesn't change
at all.

Some changes do invalidate them:

- **Using a new export.** In release builds the ESM index only lists the
  exports the CLJS code uses. Using a new export changes that index file. For ES
  module libraries (Quill, lodash-es, maplibre-gl) it can also change what the
  bundler tree-shakes, and so the library chunk's hash. CommonJS libraries like
  React aren't tree-shaken, so their chunks stay the same.
- **Files without hashes.** `index.js` here, and `main.js`, `editor.js` and
  `map.js` from shadow-cljs, have fixed names, so browsers need to revalidate
  them. shadow-cljs's `:module-hash-names` adds hashes to its output, but then
  the HTML and the module loading paths need to use the hashed names.

The webpack vendor chunks help here, and Rolldown's single file per split point
doesn't: with them, a change to the small index
chunk doesn't invalidate the large library chunk. If each split point were one
file, any index change would download the library code again.
