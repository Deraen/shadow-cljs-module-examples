(ns app.map
  (:require ["maplibre-gl" :as maplibregl]
            ["react-map-gl/maplibre" :refer [Map Source Layer NavigationControl]]))

;; no external tiles, just a background and a polygon
(def map-style
  #js {:version 8
       :sources #js {}
       :layers #js [#js {:id "background"
                         :type "background"
                         :paint #js {"background-color" "#dfe9f3"}}]})

(def area
  #js {:type "Feature"
       :properties #js {}
       :geometry #js {:type "Polygon"
                      :coordinates #js [#js [#js [24.90 60.15] #js [25.00 60.15]
                                             #js [25.00 60.20] #js [24.90 60.20]
                                             #js [24.90 60.15]]]}})

(defn ^:lazy-loadable view []
  [:div
   [:h1 "Map"]
   [:> Map {:mapLib maplibregl
            ;; window.appMap, to inspect the map from devtools
            :ref (fn [m] (set! (.-appMap js/window) m))
            :initialViewState #js {:longitude 24.95 :latitude 60.175 :zoom 10}
            :style #js {:width "100%" :height "400px"}
            :mapStyle map-style}
    [:> NavigationControl]
    [:> Source {:id "area" :type "geojson" :data area}
     [:> Layer {:id "area-fill"
                :type "fill"
                :paint #js {"fill-color" "#e33" "fill-opacity" 0.5}}]]]])
