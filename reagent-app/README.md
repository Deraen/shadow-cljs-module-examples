# reagent-app

The app code of the reagent examples. Each of them depends on it in its
`deps.edn`:

```clojure
examples/reagent-app {:local/root "../reagent-app"}
```

shadow-cljs watches it like the example's own `src`, so editing these files
hot-reloads in whichever example's `npm run watch` is running.

- [`main.cljs`](src/app/main.cljs): routing, and loading the module of a route
  on its first visit.
- [`editor.cljs`](src/app/editor.cljs): Quill editor, in the `editor` module.
- [`map.cljs`](src/app/map.cljs): maplibre-gl map through react-map-gl, in the
  `map` module.

## Loading modules

Each route's view is marked `^:lazy-loadable`:

```clojure
(defn ^:lazy-loadable view [] ...)
```

shadow-cljs records which module each lazy-loadable var is in, and
`shadow.esm/load-by-name` loads that module and resolves with an accessor fn:

```clojure
(-> (esm/load-by-name 'app.editor/view)
    (.then (fn [get-view] ... [(get-view)] ...)))
```

So the modules don't need `:exports`, only `:entries`, and `main.cljs` doesn't
need to know file names. The accessor returns the var's current value, so it
also works after hot reload.

With `:external-index-modules true`, loading the module this way also loads its
npm packages first: the top-level await that does that is in the module file
itself.
