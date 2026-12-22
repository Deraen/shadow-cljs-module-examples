(ns demo.b
  (:require [demo.a :as a] ["lodash-es" :as _]))

(defn ^:export run []
  (js/console.log "b: nanoid length" (count (a/id)) "lodash chunk" (js/JSON.stringify (_/chunk #js [1 2 3 4] 2))))
