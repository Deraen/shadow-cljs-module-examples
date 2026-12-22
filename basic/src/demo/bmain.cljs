(ns demo.bmain
  (:require ["dayjs$default" :as dayjs] [shadow.loader :as loader]))

(defn init []
  (js/console.log "main: dayjs year" (.format (dayjs "2020-01-01") "YYYY"))
  (-> (loader/load "b")
      (.addCallback (fn [] (js/demo.b.run)))))
