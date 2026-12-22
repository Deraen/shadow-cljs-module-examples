(ns demo.main
  (:require ["dayjs$default" :as dayjs] [shadow.esm :as esm]))

(defn init []
  (js/console.log "main: dayjs year" (.format (dayjs "2020-01-01") "YYYY"))
  (-> (esm/dynamic-import "./b.js")
      (.then (fn [^js m] (.run m)))))
