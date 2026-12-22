(ns demo.w
  (:require ["lodash-es" :as _]))

(js/console.log "worker" (_/chunk #js [1 2] 1))
