# reagent-rolldown

The reagent app with the npm code bundled by [Rolldown](https://rolldown.rs/).
The shadow-cljs config and the app code are the same as in
[`reagent-esbuild`](../reagent-esbuild/).

```bash
npm install
npm run release   # shadow-cljs release, then rolldown
npm run serve     # http://localhost:8766
npm run watch     # dev build, http://localhost:8765
```

## Files

- [`rolldown.config.mjs`](rolldown.config.mjs): entry
  `target/external/index.js`, ES module output to `public/ext/` with the entry
  named `index.js`. `process.env.NODE_ENV` comes from the environment, and
  release builds are minified.
- [`src/build.clj`](src/build.clj): `build/release` runs the release build and
  then `rolldown -c` with `NODE_ENV=production`. `build/watch` starts the
  shadow-cljs watch and `rolldown -c --watch`. Both copy the maplibre worker.

Rolldown needs no settings for maplibre-gl's `new URL(..., import.meta.url)`
and prints no warning for it.

## Output

`public/ext/` after a release build:

```
index.js                 react, react-dom, the loader
index.editor-*.js        quill
index.map-*.js           maplibre-gl, react-map-gl (1 MB)
maplibre-gl-*.js         maplibre-gl re-export, for react-map-gl's import('maplibre-gl')
maplibre-gl-worker.mjs   copied
```

This is the simplest split of the bundlers here: one file per index, plus the
small re-export. How it compares with esbuild and webpack:
[../docs/bundler-chunks.md](../docs/bundler-chunks.md#rolldown-and-vite).
