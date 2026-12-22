# reagent-vite

The reagent app with the npm code bundled by `vite build`. The shadow-cljs
config and the app code are the same as in
[`reagent-esbuild`](../reagent-esbuild/).

Vite is used only as the bundler, like the other examples. Its dev server and
`index.html` entry aren't used: shadow-cljs `:dev-http` serves `public/`.

```bash
npm install
npm run release   # shadow-cljs release, then vite build
npm run serve     # http://localhost:8766
npm run watch     # dev build, http://localhost:8765
```

## Files

- [`vite.config.mjs`](vite.config.mjs):
  - `build.rolldownOptions.input` is `target/external/index.js`, with the
    output in `public/ext/` and the entry named `index.js`.
  - `publicDir: false`, because `public/` is where the output goes.
  - `emptyOutDir` only in production mode, so `vite build --watch` doesn't
    delete the maplibre worker that `build.clj` copies there first.
  - Vite sets `process.env.NODE_ENV` from `--mode` itself.
- [`src/build.clj`](src/build.clj): `build/release` runs the release build and
  then `vite build --mode=production`. `build/watch` starts the shadow-cljs
  watch and `vite build --mode=development --watch`.

## Compared with Rolldown

Vite 8 builds with Rolldown, and the output is the same as
[`reagent-rolldown`](../reagent-rolldown/)'s: the same four files, with sizes
within a few hundred bytes. The config is a little longer, because Vite expects
to build an app from `index.html` and has to be told otherwise.

The Vite dev server can serve the dev index too: with `index.html` loading
`/target/external/index.js` and then `/js/main.js` (`vite-ignore`), Vite serves
the npm packages pre-bundled, without a watch build. That was tried and works,
with `optimizeDeps.exclude: ["maplibre-gl"]` so maplibre-gl is served from
`node_modules/maplibre-gl/dist/`, next to its worker. It isn't used here, so
that the setup stays the same as the other examples.

## Output

`public/ext/` after a release build:

```
index.js                 react, react-dom, the loader
index.editor-*.js        quill
index.map-*.js           maplibre-gl, react-map-gl (1 MB)
maplibre-gl-*.js         maplibre-gl re-export, for react-map-gl's import('maplibre-gl')
maplibre-gl-worker.mjs   copied
```

See [../docs/bundler-chunks.md](../docs/bundler-chunks.md#rolldown-and-vite).
