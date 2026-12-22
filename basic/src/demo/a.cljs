(ns demo.a
  (:require ["nanoid" :refer (nanoid)]))

(defn id [] (nanoid 8))
