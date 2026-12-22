# How `:external-index-modules` works

```clojure
:js-options {:js-provider :external
             :external-index "target/external/index.js"
             :external-index-format :esm   ; or the default CommonJS format
             :external-index-modules true}
```

## Without the option

With `:js-provider :external`, shadow-cljs doesn't compile npm code. CLJS code
reads each package through a global function, `shadow$bridge("quill")`. shadow-cljs
writes one external index file that imports every package the build uses and
registers it for `shadow$bridge`. A bundler (esbuild, webpack, ...) bundles that
file, and the page loads the bundle before the shadow-cljs output.

The shadow-cljs build can be split into `:modules`, but the index is a single
file, so every npm package loads up front.

## With the option

In a release build with more than one module, every module except the base
module gets its own index file with the npm packages it uses, next to the base
index and named after the module. How the module is loaded doesn't matter. A
module that uses no npm packages gets no index file. Exceptions are listed
under [When modules don't get their own index](#when-modules-dont-get-their-own-index).

```
target/external/index.js         ; packages of :main, plus the loader below
target/external/index.editor.js  ; packages only :editor uses
target/external/index.map.js     ; packages only :map uses
```

A package goes into the index of the module whose code uses it. shadow-cljs
already places each npm package's shim (the small file that calls
`shadow$bridge`) in exactly one module: the closest common parent of the
modules that use it. So a package that both `:editor` and `:map` use goes into
the `:main` index.

A module index adds its packages to the shared registry:

```js
import * as i3 from "quill";

const ALL = globalThis.shadow$bridge.ALL;

ALL["quill"] = {
  default: i3.default
};
```

The base index gets a loader that imports a module index by module id. The
paths are relative imports, so the bundler sees each one as a split point and
makes it a separate file:

```js
var MODULES = {
  "editor": function() { return import("./index.editor.js"); },
  "map": function() { return import("./index.map.js"); }
};

globalThis.shadow$bridge.loadModule = function(id) { ... };
globalThis.shadow$bridge.loadModules = function(ids) { ... };
```

### Loading with `:target :esm`

Each split module's output starts with a top-level await of its index:

```js
import { $APP, shadow$provide } from "./main.js";
const shadow_esm_import = function(x) { return import(x) };
await globalThis.shadow$bridge.loadModules(["editor"]);
...
```

`import("./editor.js")` resolves only after that await, so the module's code
runs only when its packages are registered. It doesn't matter how the module
gets loaded: `shadow.esm/load-by-name` or `dynamic-import`, a static `import`, or a dependency of
another module.
A module that is imported statically, for example from the HTML page or by
`:depends-on` of a module that is loaded up front, still works: whatever
imports it waits for the await, so its index loads up front too, one request
after the base index.

### Loading with `:target :browser`

`shadow.loader` wraps the module manager's `loadModules`: it first calls
`shadow$bridge.loadModules` with the module ids, then loads the module files as
before. Load errors go to the module manager's error callback.

## When modules don't get their own index

These keep their packages in the base index:

- **Dev builds.** Splitting is release only. Dev `:target :esm` output imports
  `cljs-runtime/*` files statically, and those run before the module's own
  top-level await, so they'd call `shadow$bridge` too early. A dev build always
  writes one index, like before.
- **`:target :browser` without `:module-loader true`.** Modules loaded by
  script tags don't go through `shadow.loader`, so nothing would load their
  index. With `:module-loader true`, all non-base modules are split, so a module
  must then be loaded through `shadow.loader` and not by a script tag of your
  own.
- **`:web-worker` modules.** A worker has its own global scope and doesn't load
  through `shadow.loader`.
- **Other targets.** Only `:esm` and `:browser` are split.

With a single module, nothing changes either. Packages of the base module are
always in the base index. [`basic`](../basic/) has a build
for each of these cases.

## Index formats

Both index formats support the option:

- **`:esm`:** module files are `import * as` statements plus the registrations.
  In release builds only the exports the CLJS code uses are listed, as without
  the option.
- **CommonJS** (the default): module files are `ALL["x"] = require("x");` lines,
  and the base index gets the same loader as above.

Building without the option gives the same files as before the change.

## The order things load in

Loading a module is a waterfall: the module file loads first, its top-level
await then starts loading the index chunk, and the bundler's chunks for it load
after that. With `shadow.loader`, the index loads first and the module files
after. Both take one extra round trip compared to having everything up front,
for not loading the code until it's needed.
