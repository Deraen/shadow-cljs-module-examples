# shadow-cljs module examples

Examples for splitting npm code across shadow-cljs `:modules` with
`:js-provider :external`. This uses the `:external-index-modules` option, which
is not in a shadow-cljs release yet. It is on the
[`external-modules`](https://github.com/Deraen/shadow-cljs/tree/external-modules)
branch of Deraen/shadow-cljs, for
[shadow-cljs#1162](https://github.com/thheller/shadow-cljs/issues/1162).

Without the option, a build with `:js-provider :external` writes one external
index file with every npm package the build uses. That means each package loads
up front, even when only a lazily loaded module uses it. With the option, each
module that is loaded lazily gets its own index file, and that file is loaded
together with the module.

## Examples

| Folder | What it shows |
|---|---|
| [`reagent-esbuild`](reagent-esbuild/) | Reagent app with home, editor (Quill) and map (maplibre-gl + react-map-gl) routes. npm code bundled by esbuild. |
| [`reagent-webpack`](reagent-webpack/) | The same app, bundled by webpack. |
| [`reagent-shadow`](reagent-shadow/) | The same app without an external bundler, using the default `:js-provider :shadow`, for comparison. |
| [`basic`](basic/) | Small `:target :esm` (run in node) and `:target :browser` builds, and the cases where packages stay in the base index. |

All reagent examples use `:target :esm` with three modules:

- `main`: reagent, react, react-dom
- `editor`: Quill, loaded on `#/editor`
- `map`: maplibre-gl and react-map-gl, loaded on `#/map`

## Setup

The examples use the shadow-cljs checkout next to this folder through
`deps.edn` (`{:local/root "../../shadow-cljs"}`), so the layout has to be:

```
~/Source/shadow-cljs                  ; external-modules branch
~/Source/shadow-cljs-module-examples  ; this folder
```

The checkout needs its Java classes compiled once:

```bash
cd ../shadow-cljs && lein javac
```

`npm run report` also needs the build report UI built once in the checkout,
because git ignores its output:

```bash
cd ../shadow-cljs && lein with-profiles +cljs run -m shadow.cljs.devtools.cli release build-report
```

Then in each example:

```bash
npm install
```

## Scripts

The reagent examples have the same scripts:

| Script | What it does |
|---|---|
| `npm run release` | Release build, then the bundler (if any) |
| `npm run serve` | Serves the release build from `public/` on http://localhost:8766 |
| `npm run watch` | Dev build and bundler in watch mode, served by shadow-cljs `:dev-http` on http://localhost:8765 |
| `npm run report` | shadow-cljs build report to `report.html` |

The esbuild and webpack examples start the bundler from a `clj-run` function
in `src/build.clj`, so one command runs both shadow-cljs and the bundler.

Dev builds always write a single index file. Splitting is only done in release
builds; see [docs/external-index-modules.md](docs/external-index-modules.md).

## What each route loads

Release builds, JS only. The maplibre worker (495 KB) loads on the map route in
all of them and isn't counted. gzip sizes are with level 9.

| Example | Home | Editor adds | Map adds |
|---|---|---|---|
| esbuild | 4 files, 369 KB (103 KB gz) | 2 files, 201 KB (59 KB gz) | 4 files, 1032 KB (276 KB gz) |
| webpack | 2 files, 365 KB (102 KB gz) | 3 files, 196 KB (55 KB gz) | 3 files, 1024 KB (269 KB gz) |
| shadow | 1 file, 374 KB (105 KB gz) | 1 file, 492 KB (107 KB gz) | 2 files, 1039 KB (273 KB gz) |

- With `:external`, the shadow-cljs output only has the CLJS code: `main.js` is
  150 KB, `editor.js` and `map.js` are 1-2 KB each. The npm code is in the
  bundler's files.
- With `:shadow`, Closure `:simple` compiles the npm code into the module
  files. Quill comes out about twice as large as esbuild's or webpack's minified
  output.
- maplibre-gl isn't compiled by shadow-cljs in any of them, see
  [`reagent-shadow`](reagent-shadow/).

Why the bundlers make extra `chunk-*` files, and what that means for caching:
[docs/bundler-chunks.md](docs/bundler-chunks.md).

## Things to know

- **maplibre-gl's worker.** maplibre-gl 6 loads `maplibre-gl-worker.mjs` from
  next to its own file (`new URL(..., import.meta.url)`). No bundler copies it,
  so each example copies it next to the bundle. Without it the map draws its
  background, but no GeoJSON layers.
- **`$default` requires.** The ESM index (`:external-index-format :esm`) leaves
  CommonJS interop to the bundler, like `:js-provider :import`, so
  `["dayjs$default" :as dayjs]` and `:default` work, and `:as` on a CommonJS
  package gives the namespace object. The CommonJS index format behaves like
  `:js-provider :shadow`: `:as` gives the `module.exports`.
- **Shared ports.** All examples serve on the same ports, and several have a
  `/js/main.js`. After switching examples, the browser can run cached files
  from the previous one. A hard reload fixes it.
- **One index per lazily loaded module.** Only modules loaded through
  `shadow.esm/dynamic-import` (`:target :esm`) or `shadow.loader`
  (`:target :browser` with `:module-loader true`) get their own index.
  [`basic`](basic/) shows the other cases.
