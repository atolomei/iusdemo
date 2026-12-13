// KbeeMarkdownEditor: adapter between Wicket (textarea + Ajax) and Crepe.
//
// The Wicket TextArea is the single source of truth that is submitted:
// - visual mode: Crepe edits, the textarea is hidden and kept in sync;
// - source mode: the textarea itself is the Markdown editor.
// CrepeBuilder + explicit features (instead of `new Crepe`) so the bundle does
// not contain CodeMirror, KaTeX, image block, top bar or AI.
import { CrepeBuilder } from '@milkdown/crepe/builder'
import { blockEdit } from '@milkdown/crepe/feature/block-edit'
import { cursor } from '@milkdown/crepe/feature/cursor'
import { linkTooltip } from '@milkdown/crepe/feature/link-tooltip'
import { listItem } from '@milkdown/crepe/feature/list-item'
import { placeholder } from '@milkdown/crepe/feature/placeholder'
import { table } from '@milkdown/crepe/feature/table'
import { toolbar } from '@milkdown/crepe/feature/toolbar'
import { editorViewCtx } from '@milkdown/kit/core'
import { uploadConfig } from '@milkdown/kit/plugin/upload'
import { Plugin, PluginKey, TextSelection } from '@milkdown/kit/prose/state'
import { $prose, insert, replaceAll } from '@milkdown/kit/utils'

import {
  inertImageSchema,
  kbeeLinkSchema,
  sanitizeLinksPlugin,
  sanitizeReportCtx,
} from './plugins.js'
import {
  contentReferenceMarkdown,
  isValidContentId,
  KBEE_SCHEME,
} from './security.js'

export const MODE_VISUAL = 'visual'
export const MODE_SOURCE = 'source'

const instances = new Map()
let hooksInstalled = false

const DEFAULT_FEATURES = Object.freeze({
  toolbar: true,
  blockEdit: true,
  table: true,
  codeBlock: true,
  taskList: true,
})

/** Merges user feature flags over the defaults (unknown keys ignored). */
export function resolveFeatures(features) {
  const out = { ...DEFAULT_FEATURES }
  if (features && typeof features === 'object') {
    for (const key of Object.keys(DEFAULT_FEATURES)) {
      if (typeof features[key] === 'boolean') out[key] = features[key]
    }
  }
  return out
}

// Feature flags only hide UI controls; the Markdown syntax is still parsed
// and serialized (no silent data loss). Server validation is separate.
function addFeatures(builder, options) {
  const f = resolveFeatures(options.features)
  builder
    .addFeature(cursor)
    .addFeature(listItem)
    .addFeature(linkTooltip, {
      inputPlaceholder: 'Pegar enlace (https://, mailto:)…',
    })
    .addFeature(placeholder, {
      text: options.placeholder || 'Escriba aquí…',
      mode: 'doc',
    })
  if (f.table) builder.addFeature(table)
  if (f.toolbar) {
    builder.addFeature(toolbar, {
      boldLabel: 'Negrita',
      italicLabel: 'Cursiva',
      strikethroughLabel: 'Tachado',
      codeLabel: 'Código',
      linkLabel: 'Enlace',
    })
  }
  if (f.blockEdit) {
    builder.addFeature(blockEdit, {
      textGroup: {
        label: 'Texto',
        text: { label: 'Párrafo' },
        h1: { label: 'Título 1' },
        h2: { label: 'Título 2' },
        h3: { label: 'Título 3' },
        h4: { label: 'Título 4' },
        h5: null,
        h6: null,
        quote: { label: 'Cita' },
        divider: { label: 'Separador' },
      },
      listGroup: {
        label: 'Listas',
        bulletList: { label: 'Lista con viñetas' },
        orderedList: { label: 'Lista numerada' },
        taskList: f.taskList ? { label: 'Lista de tareas' } : null,
      },
      advancedGroup: {
        label: 'Avanzado',
        image: null,
        codeBlock: f.codeBlock ? { label: 'Bloque de código' } : null,
        table: f.table ? { label: 'Tabla' } : null,
        math: null,
      },
    })
  }
  return builder
}

class EditorInstance {
  constructor(root, textarea, options) {
    this.id = options.id
    this.root = root
    this.textarea = textarea
    this.options = options
    this.mount = root.querySelector('.kbee-md-visual')
    this.errorBox = root.querySelector('.kbee-md-error')
    this.modeButtons = Array.from(root.querySelectorAll('[data-kbee-mode]'))
    this.crepe = null
    this.mode = MODE_SOURCE
    this.readOnly = !!options.readOnly
    this.dirty = false
    this.bookmark = null
    this.destroyed = false
    this.onModeClick = (ev) => {
      ev.preventDefault()
      const target = ev.currentTarget.getAttribute('data-kbee-mode')
      this.setBusy(true)
      this.setMode(target).finally(() => {
        if (!this.destroyed) this.setBusy(false)
      })
    }
    this.modeButtons.forEach((b) => b.addEventListener('click', this.onModeClick))
    this.textarea.readOnly = this.readOnly
    this.root.classList.toggle('kbee-md-readonly', this.readOnly)
    this.setBusy(true)
    this.applyMode()
  }

  /** Actions stay disabled until the editor is ready. */
  setBusy(busy) {
    this.root.setAttribute('aria-busy', String(busy))
    this.root.setAttribute('data-kbee-ready', String(!busy))
    this.modeButtons.forEach((b) => {
      b.disabled = busy
    })
  }

  async start() {
    try {
      if (this.options.mode !== MODE_SOURCE) await this.setMode(MODE_VISUAL)
    } finally {
      if (!this.destroyed) this.setBusy(false)
    }
    return this
  }

  async createVisual(markdown) {
    if (!this.mount) throw new Error('Missing .kbee-md-visual element')
    const report = { dropped: 0 }
    const crepe = addFeatures(
      new CrepeBuilder({ root: this.mount, defaultValue: markdown }),
      this.options
    )
    crepe.editor
      .use(sanitizeReportCtx)
      .config((ctx) => {
        ctx.set(sanitizeReportCtx.key, report)
        // No uploads: pasted/dropped files are ignored (no object URLs).
        ctx.update(uploadConfig.key, (prev) => ({
          ...prev,
          uploader: async () => [],
        }))
      })
      .use(kbeeLinkSchema)
      .use(inertImageSchema)
      .use(sanitizeLinksPlugin)
      .use(this.trackingPlugin())
    crepe.on((listener) => {
      listener.markdownUpdated(() => this.flush())
    })
    try {
      await crepe.create()
    } catch (e) {
      try {
        await crepe.destroy()
      } catch {
        // ignore
      }
      this.mount.replaceChildren()
      throw e
    }
    if (this.destroyed) {
      await crepe.destroy()
      return
    }
    this.crepe = crepe
    this.report = report
    if (this.readOnly) crepe.setReadonly(true)
  }

  trackingPlugin() {
    return $prose(
      () =>
        new Plugin({
          key: new PluginKey('KBEE_TRACKING'),
          view: () => ({
            update: (view, prevState) => {
              if (!view.state.doc.eq(prevState.doc)) this.dirty = true
              if (view.hasFocus()) {
                const { from, to } = view.state.selection
                this.bookmark = { from, to }
              }
            },
          }),
        })
    )
  }

  applyMode() {
    const visual = this.mode === MODE_VISUAL
    this.root.setAttribute('data-kbee-current-mode', this.mode)
    if (this.mount) this.mount.hidden = !visual
    this.textarea.hidden = visual
    this.modeButtons.forEach((b) => {
      const active = b.getAttribute('data-kbee-mode') === this.mode
      b.setAttribute('aria-pressed', String(active))
      b.classList.toggle('active', active)
    })
  }

  showError(message) {
    if (!this.errorBox) return
    this.errorBox.textContent = message
    this.errorBox.hidden = !message
  }

  /** Switches mode. Resolves to false if the switch was not possible. */
  async setMode(mode) {
    if (this.destroyed) return false
    if (mode !== MODE_VISUAL && mode !== MODE_SOURCE) return false
    if (mode === this.mode) return true

    if (mode === MODE_SOURCE) {
      this.flush()
      this.mode = MODE_SOURCE
      this.applyMode()
      return true
    }

    const markdown = this.textarea.value
    try {
      if (this.crepe) {
        this.report.dropped = 0
        this.crepe.editor.action(replaceAll(markdown, true))
        this.dirty = false
      } else {
        await this.createVisual(markdown)
        if (this.destroyed) return false
      }
    } catch (e) {
      // Keep the user's text untouched in source mode and explain why.
      this.mode = MODE_SOURCE
      this.applyMode()
      this.showError(
        'No se pudo interpretar el Markdown; se mantiene el modo fuente. ' +
          (e && e.message ? e.message : String(e))
      )
      return false
    }
    this.mode = MODE_VISUAL
    this.applyMode()
    if (this.report && this.report.dropped > 0) {
      // Persist the sanitized version and tell the user.
      this.textarea.value = this.crepe.getMarkdown()
      this.showError(
        'Se quitaron enlaces con protocolos no permitidos (se conservó el texto).'
      )
    } else {
      this.showError('')
    }
    return true
  }

  /** Writes the visual content into the textarea if it changed. */
  flush() {
    if (this.mode === MODE_VISUAL && this.crepe && this.dirty) {
      this.textarea.value = this.crepe.getMarkdown()
      this.dirty = false
    }
  }

  getMarkdown() {
    this.flush()
    return this.textarea.value
  }

  setMarkdown(markdown) {
    const value = String(markdown ?? '')
    this.textarea.value = value
    if (this.mode === MODE_VISUAL && this.crepe) {
      this.report.dropped = 0
      this.crepe.editor.action(replaceAll(value, true))
      this.dirty = false
      this.bookmark = null
      if (this.report.dropped > 0) this.textarea.value = this.crepe.getMarkdown()
    }
  }

  /** Inserts Markdown at the current selection (bookmark). */
  insertMarkdown(markdown) {
    const value = String(markdown ?? '')
    if (this.readOnly) return false
    if (this.mode === MODE_SOURCE || !this.crepe) {
      this.insertInTextarea(value)
      return true
    }
    this.crepe.editor.action((ctx) => {
      this.restoreBookmark(ctx.get(editorViewCtx))
      // Milkdown's insert parses the Markdown with the editor parser, so the
      // same sanitization rules apply to inserted content.
      insert(value, !/\n/.test(value))(ctx)
    })
    this.flush()
    return true
  }

  /** Inserts `[title](kbee-content:id)` preserving the selection bookmark. */
  insertContentReference(contentId, title) {
    if (!isValidContentId(contentId)) {
      throw new Error('Invalid content id')
    }
    if (this.readOnly) return false
    const text = String(title ?? '').replace(/[\r\n]+/g, ' ').trim() || contentId
    if (this.mode === MODE_SOURCE || !this.crepe) {
      this.insertInTextarea(contentReferenceMarkdown(contentId, text))
      return true
    }
    this.crepe.editor.action((ctx) => {
      const view = ctx.get(editorViewCtx)
      const { schema } = view.state
      const linkType = schema.marks.link
      const mark = linkType.create({ href: KBEE_SCHEME + contentId, title: null })
      const tr = this.selectionTransaction(view)
      tr.replaceSelectionWith(schema.text(text, [mark]), false)
      tr.setStoredMarks([])
      tr.scrollIntoView()
      view.dispatch(tr)
      const { from, to } = view.state.selection
      this.bookmark = { from, to }
    })
    this.flush()
    return true
  }

  selectionTransaction(view) {
    const { state } = view
    const tr = state.tr
    if (!this.bookmark) return tr
    const size = state.doc.content.size
    const from = Math.max(0, Math.min(this.bookmark.from, size))
    const to = Math.max(from, Math.min(this.bookmark.to, size))
    return tr.setSelection(
      TextSelection.between(state.doc.resolve(from), state.doc.resolve(to))
    )
  }

  restoreBookmark(view) {
    if (!this.bookmark) return
    view.dispatch(this.selectionTransaction(view))
  }

  insertInTextarea(text) {
    const ta = this.textarea
    const start = ta.selectionStart ?? ta.value.length
    const end = ta.selectionEnd ?? start
    ta.value = ta.value.slice(0, start) + text + ta.value.slice(end)
    const caret = start + text.length
    try {
      ta.setSelectionRange(caret, caret)
    } catch {
      // hidden textarea may refuse selection changes
    }
    ta.dispatchEvent(new Event('input', { bubbles: true }))
  }

  setReadOnly(readOnly) {
    this.readOnly = !!readOnly
    this.textarea.readOnly = this.readOnly
    if (this.crepe) this.crepe.setReadonly(this.readOnly)
    this.root.classList.toggle('kbee-md-readonly', this.readOnly)
  }

  async destroy() {
    if (this.destroyed) return
    this.flush()
    this.destroyed = true
    this.modeButtons.forEach((b) => b.removeEventListener('click', this.onModeClick))
    const crepe = this.crepe
    this.crepe = null
    if (crepe) {
      try {
        await crepe.destroy()
      } catch {
        // the DOM may already be gone after an Ajax replacement
      }
    }
  }
}

function lookup(id) {
  const inst = instances.get(id)
  if (!inst) throw new Error(`KbeeMarkdownEditor: no editor "${id}"`)
  return inst
}

function destroyStale() {
  for (const [id, inst] of instances) {
    if (!inst.root.isConnected) {
      instances.delete(id)
      inst.destroy()
    }
  }
}

/** Destroys every editor whose root is `element` or inside it. */
export function destroyWithin(element) {
  if (!element) return
  for (const [id, inst] of instances) {
    if (inst.root === element || (element.contains && element.contains(inst.root))) {
      instances.delete(id)
      inst.destroy()
    }
  }
}

/** Copies visual content into every textarea (before submit / Ajax). */
export function syncAll() {
  for (const inst of instances.values()) inst.flush()
}

export function installHooks(win = typeof window !== 'undefined' ? window : undefined) {
  if (hooksInstalled || !win) return
  const W = win.Wicket
  if (W && W.Event && typeof W.Event.subscribe === 'function') {
    W.Event.subscribe('/ajax/call/before', () => syncAll())
    W.Event.subscribe('/dom/node/removing', (_jqEvent, element) =>
      destroyWithin(element)
    )
    hooksInstalled = true
  }
  if (!win.__kbeeMdSubmitHook) {
    win.document.addEventListener('submit', () => syncAll(), true)
    win.__kbeeMdSubmitHook = true
  }
}

/**
 * options: { id, textareaId, mode: 'visual'|'source', readOnly, placeholder }
 * Returns a promise resolved when the editor is ready.
 */
export function initialize(options) {
  if (!options || typeof options.id !== 'string') {
    throw new Error('KbeeMarkdownEditor.initialize: missing id')
  }
  installHooks()
  destroyStale()
  const previous = instances.get(options.id)
  if (previous) {
    instances.delete(options.id)
    previous.destroy()
  }
  const root = document.getElementById(options.id)
  const textarea = document.getElementById(options.textareaId)
  if (!root || !textarea) {
    throw new Error(`KbeeMarkdownEditor.initialize: elements not found for "${options.id}"`)
  }
  const inst = new EditorInstance(root, textarea, options)
  instances.set(options.id, inst)
  inst.ready = inst.start()
  return inst.ready
}

export function getMarkdown(id) {
  return lookup(id).getMarkdown()
}

export function setMarkdown(id, markdown) {
  const inst = lookup(id)
  return inst.ready.then(() => inst.setMarkdown(markdown))
}

export function insertMarkdown(id, markdown) {
  const inst = lookup(id)
  return inst.ready.then(() => inst.insertMarkdown(markdown))
}

export function insertContentReference(id, contentId, title) {
  const inst = lookup(id)
  return inst.ready.then(() => inst.insertContentReference(contentId, title))
}

export function setReadOnly(id, readOnly) {
  const inst = lookup(id)
  return inst.ready.then(() => inst.setReadOnly(readOnly))
}

export function setMode(id, mode) {
  const inst = lookup(id)
  return inst.ready.then(() => inst.setMode(mode))
}

export function destroy(id) {
  const inst = instances.get(id)
  if (!inst) return Promise.resolve()
  instances.delete(id)
  return inst.destroy()
}

/** For tests/diagnostics only. */
export function _instance(id) {
  return instances.get(id)
}
