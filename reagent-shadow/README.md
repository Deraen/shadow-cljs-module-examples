# reagent-shadow

The [`reagent-esbuild`](../reagent-esbuild/) app without an external bundler,
for comparison. It uses the default `:js-provider :shadow`: shadow-cljs
compiles the npm code with Closure `:simple` into the module files, so npm code
is split across the modules without anything extra.

```bash
npm install
npm run release   # copies maplibre-gl, then shadow-cljs release
npm run serve     # http://localhost:8766
npm run watch     # dev build, http://localhost:8765
```

## Quill

Closure's static inheritance optimization breaks Quill 2 and Parchment
([shadow-cljs#1290](https://github.com/thheller/shadow-cljs/issues/1290)).
shadow-cljs 3.7.0 added an option to turn it off, which also applies to npm
code:

```clojure
:js-options {:assume-static-inheritance-is-not-used false}
```

## maplibre-gl

maplibre-gl 6 is only published as ES modules, and it uses `import.meta.url`
to find its worker. Closure can't compile that: "This code cannot be
transpiled. import.meta." So this example doesn't compile maplibre-gl:

- `:js-options {:keep-as-import #{"maplibre-gl"}}` keeps
  `import * as ... from "maplibre-gl"` as a real import in `map.js`.
- An import map in [`public/index.html`](public/index.html) maps
  `maplibre-gl` to `/vendor/maplibre-gl.mjs`.
- `npm run vendor`, which `release` and `watch` run first, copies
  `maplibre-gl.mjs` and its worker to `public/vendor/`.

maplibre-gl only loads on the map route, because only `map.js` imports it.

## Output

`public/js/` after a release build:

```
main.js     reagent, react, react-dom (374 KB)
editor.js   quill (492 KB)
map.js      react-map-gl (23 KB), imports /vendor/maplibre-gl.mjs
```

Closure `:simple` output is larger than esbuild's or webpack's minified output,
most of all for Quill. The table in the [README](../README.md#what-each-route-loads)
compares the examples.
