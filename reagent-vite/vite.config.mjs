import { defineConfig } from "vite";

// vite only as the bundler for the external index, like the other examples.
// shadow-cljs :dev-http serves public/
export default defineConfig(({ mode }) => ({
  // public/ is the output, don't copy it into itself
  publicDir: false,
  build: {
    outDir: "public/ext",
    // only on release: in watch mode it would delete the maplibre worker that
    // build.clj copies there first
    emptyOutDir: mode === "production",
    minify: mode === "production",
    sourcemap: mode !== "production",
    // maplibre-gl is about 1 MB on its own
    chunkSizeWarningLimit: 1200,
    rolldownOptions: {
      input: "target/external/index.js",
      output: {
        entryFileNames: "index.js",
        chunkFileNames: "[name]-[hash].js",
      },
    },
  },
}));
