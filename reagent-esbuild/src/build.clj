(ns build
  "run with: shadow-cljs clj-run build/release (or build/watch)"
  (:require [clojure.java.io :as io]
            [shadow.cljs.devtools.api :as shadow]))

(def esbuild-args
  ["target/external/index.js"
   "--bundle"
   "--splitting"
   "--format=esm"
   "--outdir=public/ext"])

(defn delete-dir [dir]
  (doseq [f (reverse (file-seq (io/file dir)))]
    (io/delete-file f true)))

(defn start-esbuild ^Process [& extra-args]
  (-> (ProcessBuilder. ^java.util.List (into ["npx" "esbuild"] (concat esbuild-args extra-args)))
      (.inheritIO)
      (.start)))

(defn copy-maplibre-worker []
  ;; maplibre-gl loads its worker from next to the file that contains it,
  ;; which esbuild doesn't copy
  (io/make-parents "public/ext/x")
  (io/copy (io/file "node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs")
           (io/file "public/ext/maplibre-gl-worker.mjs")))

(defn release [& _]
  ;; the per-module external indexes depend on the build, clear old ones
  (delete-dir "target/external")
  (delete-dir "public/ext")
  (shadow/release :app)
  (let [exit (.waitFor (start-esbuild "--minify" "--metafile=target/esbuild-meta.json" "--define:process.env.NODE_ENV=\"production\""))]
    (when-not (zero? exit)
      (throw (ex-info "esbuild failed" {:exit exit})))
    (copy-maplibre-worker)))

(defn watch
  {:shadow/requires-server true}
  [& _]
  (shadow/watch :app)
  (copy-maplibre-worker)
  ;; dev builds always write a single index, esbuild rebuilds when it changes
  (start-esbuild "--watch=forever" "--define:process.env.NODE_ENV=\"development\""))
