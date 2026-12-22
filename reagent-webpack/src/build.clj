(ns build
  "run with: shadow-cljs clj-run build/release (or build/watch)"
  (:require [clojure.java.io :as io]
            [shadow.cljs.devtools.api :as shadow]))

(defn delete-dir [dir]
  (doseq [f (reverse (file-seq (io/file dir)))]
    (io/delete-file f true)))

(defn start-webpack ^Process [& args]
  ;; webpack.config.js has the entry, output and module settings
  (-> (ProcessBuilder. ^java.util.List (into ["npx" "webpack"] args))
      (.inheritIO)
      (.start)))

(defn copy-maplibre-worker []
  ;; maplibre-gl loads its worker from next to the file that contains it,
  ;; which webpack doesn't copy
  (io/make-parents "public/ext/x")
  (io/copy (io/file "node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs")
           (io/file "public/ext/maplibre-gl-worker.mjs")))

(defn release [& _]
  ;; the per-module external indexes depend on the build, clear old ones
  (delete-dir "target/external")
  (delete-dir "public/ext")
  (shadow/release :app)
  (copy-maplibre-worker)
  (let [exit (.waitFor (start-webpack "--mode=production" "--json=target/webpack-stats.json"))]
    (when-not (zero? exit)
      (throw (ex-info "webpack failed" {:exit exit})))))

(defn watch
  {:shadow/requires-server true}
  [& _]
  (shadow/watch :app)
  ;; dev builds always write a single index, webpack rebuilds when it changes
  (copy-maplibre-worker)
  (start-webpack "--mode=development" "--watch"))
