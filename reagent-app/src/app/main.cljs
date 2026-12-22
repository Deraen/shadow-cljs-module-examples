(ns app.main
  (:require [reagent.core :as r]
            [reagent.dom.client :as rdc]
            [shadow.esm :as esm]))

(defonce route (r/atom nil))

;; the view of each route, marked ^:lazy-loadable. shadow-cljs knows which
;; module each one is in, esm/load-by-name loads that module
(def views
  {:editor 'app.editor/view
   :map 'app.map/view})

;; route -> :loading, :error or a fn returning the view
(defonce modules (r/atom {}))

(defn load-module! [mod]
  (when-not (contains? @modules mod)
    (swap! modules assoc mod :loading)
    (-> (esm/load-by-name (get views mod))
        (.then (fn [get-view]
                 (swap! modules assoc mod get-view)))
        (.catch (fn [e]
                  (js/console.error "failed to load module" (name mod) e)
                  (swap! modules assoc mod :error))))))

(defn parse-route []
  (case (.-hash js/location)
    "#/editor" :editor
    "#/map" :map
    :home))

(defn on-route! []
  (let [r (parse-route)]
    (reset! route r)
    (when (not= :home r)
      (load-module! r))))

(defn home []
  [:div
   [:h1 "Home"]
   [:p "React and react-dom are in the base module. The editor and map routes load their own modules."]])

(defn lazy-page [mod]
  (let [v (get @modules mod)]
    (cond
      ;; the accessor returns the current view, also after hot reload
      (fn? v) [(v)]
      (= :error v) [:p "Failed to load " (name mod)]
      :else [:p "Loading " (name mod) "..."])))

(defn page []
  (let [r @route]
    [:div
     [:nav
      [:a {:href "#/"} "Home"] " | "
      [:a {:href "#/editor"} "Editor"] " | "
      [:a {:href "#/map"} "Map"]]
     (if (= :home r)
       [home]
       [lazy-page r])]))

(defonce root (delay (rdc/create-root (js/document.getElementById "app"))))

(defn init []
  (.addEventListener js/window "hashchange" on-route!)
  (on-route!)
  (rdc/render @root [page]))
