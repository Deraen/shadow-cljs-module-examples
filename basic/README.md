# basic

Small builds for `:external-index-modules`, with three npm packages:

- `dayjs` used by `main`
- `nanoid` used by `a`
- `lodash-es` used by `b`

The modules depend on each other: `main` -> `a` -> `b`.

```bash
npm install
npm run release   # all four builds, then esbuild for the :esm and :browser indexes
npm run node      # runs the :esm build in node
npm run serve     # :browser build, http://localhost:8766
```

`npm run node` prints:

```
main: dayjs year 2020
b: nanoid length 8 lodash chunk [[1,2],[3,4]]
```

## Builds

| Build | Index files | What it shows |
|---|---|---|
| `:esm` | `external.js`, `external.a.js`, `external.b.js` | `:target :esm`, `b` loaded with `shadow.esm/dynamic-import`, run in node |
| `:browser` | `external.js`, `external.a.js`, `external.b.js` | `:target :browser` with `:module-loader true`, `b` loaded with `shadow.loader/load` |
| `:noloader` | `external.js` | no `:module-loader`: modules are loaded by script tags, so every package stays in the base index |
| `:worker` | `external.js`, `external.a.js` | a `:web-worker` module: its `lodash-es` stays in the base index, `a` still gets its own |

The index files are in `target/<build>/`. `:noloader` and `:worker` are only
there to look at their index files; they aren't bundled or run.

[`public/index.html`](public/index.html) for the `:browser` build prints which
files had loaded before `main.js` and after `b`, showing that `external.a` and
`external.b` load with their modules.
