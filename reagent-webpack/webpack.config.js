const path = require("path");

module.exports = (env, argv) => ({
  entry: "./target/external/index.js",
  output: {
    path: path.resolve(__dirname, "public/ext"),
    publicPath: "/ext/",
    filename: "index.js",
    chunkFilename: "[name]-[contenthash:8].js",
    module: true,
    // build.clj copies the maplibre worker in before webpack runs
    clean: { keep: /maplibre-gl-worker/ },
  },
  experiments: { outputModule: true },
  module: {
    parser: {
      // keep import.meta.url as-is, maplibre-gl uses it to find its worker
      javascript: { importMeta: false },
    },
  },
  devtool: argv.mode === "production" ? false : "source-map",
  performance: { hints: false },
});
