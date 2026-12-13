import { fileURLToPath } from 'node:url'
import { defineConfig } from 'vite'

// Build-time only. The bundle is written as Wicket package resources next to
// MarkdownEditorPanel and committed, so production never needs Node.
const outDir = fileURLToPath(
  new URL('../../java/io/demo/markdown/web/res', import.meta.url)
)

export default defineConfig({
  define: {
    'process.env.NODE_ENV': JSON.stringify('production'),
  },
  build: {
    outDir,
    emptyOutDir: true,
    sourcemap: false,
    // Inline every asset (icons, fonts) so the browser makes no extra requests.
    assetsInlineLimit: 100_000_000,
    cssCodeSplit: false,
    lib: {
      entry: fileURLToPath(new URL('./src/index.js', import.meta.url)),
      name: 'KbeeMarkdownEditor',
      formats: ['iife'],
      fileName: () => 'kbee-markdown-editor.js',
      cssFileName: 'kbee-markdown-editor',
    },
  },
  test: {
    environment: 'jsdom',
    include: ['test/**/*.test.js'],
  },
})
