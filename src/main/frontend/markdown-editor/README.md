# kbee-markdown-editor (Plan 03A)

Milkdown/Crepe Markdown editor used by the Wicket `io.demo.markdown.web.MarkdownEditorPanel`.

Node is needed **only at build time**. The output bundle is committed and served as Wicket package resources:

```
src/main/java/io/demo/markdown/web/res/kbee-markdown-editor.js   (IIFE, window.KbeeMarkdownEditor)
src/main/java/io/demo/markdown/web/res/kbee-markdown-editor.css
```

## Commands

```sh
cd src/main/frontend/markdown-editor
npm ci          # pinned versions (package-lock.json)
npm test        # Vitest + jsdom
npm run build   # rebuilds the bundle into src/main/java/.../res; commit the result
```

Java tests (WicketTester): `mvn -Dmaven.test.skip=false -Dtest='io.demo.markdown.web.*Test' test`

## Layout

| File | Purpose |
| --- | --- |
| `src/index.js` | Bundle entry; imports only the Crepe theme parts in use |
| `src/editor.js` | Adapter: `initialize`, `getMarkdown`, `setMarkdown`, `insertMarkdown`, `insertContentReference`, `setReadOnly`, `setMode`, `destroy`, Wicket Ajax hooks |
| `src/plugins.js` | `kbee-content:` link rendering, inert images, link sanitization on parse |
| `src/security.js` | Pure helpers: link allowlist, content id validation, Markdown escaping |

## Design notes

- The Wicket `TextArea` is the submitted field. In visual mode it is synced on every change, before every Wicket Ajax call (`/ajax/call/before`) and on form submit. The textarea itself is the source mode.
- Editors are kept per panel markup id. `/dom/node/removing` destroys editors inside replaced Ajax regions, and `initialize` replaces any previous instance with the same id.
- Disabled Crepe features: CodeMirror, Latex, ImageBlock, TopBar and AI. Uploads are neutralized (no object URLs).
- Links: only `http`, `https`, `mailto`, `#fragment`, `/path` and valid `kbee-content:<id>` are allowed. Any other link keeps its text and loses the link.
- `kbee-content:<id>` renders as a non-navigable `span.kbee-ref[data-kbee-id]`. The Markdown round-trips unchanged. The id is opaque (`[A-Za-z0-9][A-Za-z0-9._~:-]{0,199}`), the same rule as `KbeeContentReference.ID_PATTERN` in Java.
- Raw HTML is shown as inert text (Milkdown `htmlSchema` uses `textContent`). No `innerHTML` with user data.
- Payloads from Java go through `JsonStrings.quote`, which also escapes `< > & ' /` and U+2028/2029.
- Pages may load external resources (CDN fonts/icons from the base page). The bundle itself still inlines its own assets.

## Third-party licenses

All runtime dependencies are MIT licensed: `@milkdown/crepe`, `@milkdown/kit` and the ProseMirror packages they bring in. Check with `npx license-checker --production --summary` when upgrading.
