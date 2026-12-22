# reagent-esbuild

Reagent app with three routes, each module's npm code bundled by esbuild:

- `#/`: `main` module: reagent, react, react-dom
- `#/editor`: `editor` module: Quill
- `#/map`: `map` module: maplibre-gl, react-map-gl

```bash
npm install
npm run release   # shadow-cljs release, then esbuild
npm run serve     # http://localhost:8766
npm run watch     # dev build, http://localhost:8765
```

## Files

- [`shadow-cljs.edn`](shadow-cljs.edn): `:target :esm` with
  `:js-provider :external`, `:external-index-format :esm` and
  `:external-index-modules true`.
- [`src/build.clj`](src/build.clj): `clj-run` functions that run shadow-cljs and
  then esbuild:
  - `build/release` deletes the old index files (a module index that a build no
    longer writes would otherwise stay), runs the release build, then
    `esbuild --bundle --splitting --format=esm --minify` on
    `target/external/index.js`. esbuild's metafile goes to
    `target/esbuild-meta.json`; load it in https://esbuild.github.io/analyze/ to
    see what's in each file.
  - `build/watch` starts the shadow-cljs watch and `esbuild --watch`.
  - Both copy `maplibre-gl-worker.mjs` to `public/ext/`, which maplibre-gl loads
    from next to its own file.
- [`src/app/main.cljs`](src/app/main.cljs): routing, and loading a module with
  `shadow.esm/dynamic-import` on its first visit.
- [`public/index.html`](public/index.html): imports `/ext/index.js` (the
  bundled base index) before `/js/main.js`.

## Output

`public/ext/` after a release build:

```
index.js                 react-dom, the loader for the module indexes
chunk-*.js               react, shared by index.js and index.map
chunk-*.js               esbuild's interop helpers
index.editor-*.js        quill
index.map-*.js           react-map-gl
chunk-*.js               maplibre-gl (1 MB)
maplibre-gl-*.js         maplibre-gl re-export, for react-map-gl's import('maplibre-gl')
maplibre-gl-worker.mjs   copied
```

Why esbuild writes the `chunk-*` files: [../docs/bundler-chunks.md](../docs/bundler-chunks.md).
