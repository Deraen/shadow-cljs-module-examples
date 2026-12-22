(ns build
  "run with: shadow-cljs clj-run build/release (or build/watch)"
  (:require [clojure.java.io :as io]
            [shadow.cljs.devtools.api :as shadow]))

(defn delete-dir [dir]
  (doseq [f (reverse (file-seq (io/file dir)))]
    (io/delete-file f true)))

(defn start-rolldown ^Process [env & args]
  ;; rolldown.config.mjs has the entry, output and define settings
  (let [pb (ProcessBuilder. ^java.util.List (into ["npx" "rolldown" "-c" "rolldown.config.mjs"] args))]
    (.put (.environment pb) "NODE_ENV" env)
    (-> pb (.inheritIO) (.start))))

(defn copy-maplibre-worker []
  ;; maplibre-gl loads its worker from next to the file that contains it,
  ;; which rolldown doesn't copy
  (io/make-parents "public/ext/x")
  (io/copy (io/file "node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs")
           (io/file "public/ext/maplibre-gl-worker.mjs")))

(defn release [& _]
  ;; the per-module external indexes depend on the build, clear old ones
  (delete-dir "target/external")
  (delete-dir "public/ext")
  (shadow/release :app)
  (let [exit (.waitFor (start-rolldown "production"))]
    (when-not (zero? exit)
      (throw (ex-info "rolldown failed" {:exit exit}))))
  (copy-maplibre-worker))

(defn watch
  {:shadow/requires-server true}
  [& _]
  (shadow/watch :app)
  ;; dev builds always write a single index, rolldown rebuilds when it changes
  (copy-maplibre-worker)
  (start-rolldown "development" "--watch"))
