# reagent-webpack

The [`reagent-esbuild`](../reagent-esbuild/) app, bundled with webpack 5
instead of esbuild. The shadow-cljs config and the CLJS code are the same.

```bash
npm install
npm run release   # shadow-cljs release, then webpack
npm run serve     # http://localhost:8766
npm run watch     # dev build, http://localhost:8765
```

## Files

- [`webpack.config.js`](webpack.config.js):
  - Entry `target/external/index.js`, ES module output (`output.module`) to
    `public/ext/`.
  - `module.parser.javascript.importMeta: false` leaves `import.meta.url` alone.
    maplibre-gl uses it to find its worker; webpack would otherwise replace it
    with the `file://` path of the source file.
  - `output.clean` keeps the copied maplibre worker.
- [`src/build.clj`](src/build.clj): `build/release` runs the release build and
  then `webpack --mode=production`, with the stats in
  `target/webpack-stats.json`. `build/watch` starts the shadow-cljs watch and
  `webpack --watch`.

webpack prints one warning, "Critical dependency: the request of a dependency
is an expression", for maplibre-gl's `new URL(e, import.meta.url)`. That URL is
built while the app runs and doesn't need to be bundled.

## Output

`public/ext/` after a release build:

```
index.js                 react, react-dom, webpack runtime, the loader
108-*.js                 index.editor.js
200-*.js                 quill
634-*.js                 index.map.js
76-*.js                  maplibre-gl, react-map-gl (1 MB)
maplibre-gl-worker.mjs   copied
```

How this differs from esbuild's split: [../docs/bundler-chunks.md](../docs/bundler-chunks.md).
