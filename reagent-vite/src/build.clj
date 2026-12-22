(ns build
  "run with: shadow-cljs clj-run build/release (or build/watch)"
  (:require [clojure.java.io :as io]
            [shadow.cljs.devtools.api :as shadow]))

(defn delete-dir [dir]
  (doseq [f (reverse (file-seq (io/file dir)))]
    (io/delete-file f true)))

(defn start-vite-build ^Process [& args]
  ;; vite.config.mjs has the entry, output and mode dependent settings
  (-> (ProcessBuilder. ^java.util.List (into ["npx" "vite" "build"] args))
      (.inheritIO)
      (.start)))

(defn copy-maplibre-worker []
  ;; maplibre-gl loads its worker from next to the file that contains it,
  ;; which vite doesn't copy
  (io/make-parents "public/ext/x")
  (io/copy (io/file "node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs")
           (io/file "public/ext/maplibre-gl-worker.mjs")))

(defn release [& _]
  ;; the per-module external indexes depend on the build, clear old ones
  (delete-dir "target/external")
  (delete-dir "public/ext")
  (shadow/release :app)
  (let [exit (.waitFor (start-vite-build "--mode=production"))]
    (when-not (zero? exit)
      (throw (ex-info "vite build failed" {:exit exit}))))
  ;; after vite, which empties public/ext
  (copy-maplibre-worker))

(defn watch
  {:shadow/requires-server true}
  [& _]
  (shadow/watch :app)
  ;; dev builds always write a single index, vite rebuilds when it changes
  (copy-maplibre-worker)
  (start-vite-build "--mode=development" "--watch"))
