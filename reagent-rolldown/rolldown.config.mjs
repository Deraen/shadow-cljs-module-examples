import { defineConfig } from "rolldown";

export default defineConfig((args) => {
  const production = process.env.NODE_ENV === "production";
  return {
    input: "target/external/index.js",
    platform: "browser",
    transform: {
      define: { "process.env.NODE_ENV": JSON.stringify(production ? "production" : "development") },
    },
    output: {
      dir: "public/ext",
      format: "esm",
      entryFileNames: "index.js",
      chunkFileNames: "[name]-[hash].js",
      minify: production,
      sourcemap: !production,
    },
  };
});
