(ns app.editor
  (:require [reagent.core :as r]
            ["quill$default" :as Quill]))

(defn editor []
  (let [wrapper (atom nil)
        text (r/atom "")]
    (r/create-class
      {:component-did-mount
       (fn []
         ;; Quill adds its toolbar next to the container, so keep both
         ;; inside a wrapper React doesn't manage the children of
         (let [el (js/document.createElement "div")
               _ (.appendChild @wrapper el)
               q (Quill. el #js {:theme "snow"})]
           (.on q "text-change" #(reset! text (.getText q)))))

       :reagent-render
       (fn []
         [:div
          [:div {:ref #(reset! wrapper %)}]
          [:p#char-count "Characters: " (dec (max 1 (count @text)))]])})))

(defn ^:lazy-loadable view []
  [:div
   [:h1 "Editor"]
   [editor]])
