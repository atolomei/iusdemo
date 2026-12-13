// Bundle entry: exposes window.KbeeMarkdownEditor (IIFE build).
// Only the Crepe theme parts actually used are imported (no KaTeX, no
// CodeMirror, no image block, no AI), so the CSS references no fonts or URLs.
import '@milkdown/crepe/theme/common/prosemirror.css'
import '@milkdown/crepe/theme/common/reset.css'
import '@milkdown/crepe/theme/common/block-edit.css'
import '@milkdown/crepe/theme/common/cursor.css'
import '@milkdown/crepe/theme/common/link-tooltip.css'
import '@milkdown/crepe/theme/common/list-item.css'
import '@milkdown/crepe/theme/common/placeholder.css'
import '@milkdown/crepe/theme/common/toolbar.css'
import '@milkdown/crepe/theme/common/table.css'
import '@milkdown/crepe/theme/frame.css'
import './kbee-markdown-editor.css'

export {
  MODE_SOURCE,
  MODE_VISUAL,
  destroy,
  getMarkdown,
  initialize,
  insertContentReference,
  insertMarkdown,
  setMarkdown,
  setMode,
  setReadOnly,
  syncAll,
} from './editor.js'
export { contentReferenceMarkdown, isAllowedHref, isValidContentId } from './security.js'
