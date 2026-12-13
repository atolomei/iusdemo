import { afterEach, beforeAll, describe, expect, it } from 'vitest'

import * as Editor from '../src/editor.js'

beforeAll(() => {
  // jsdom gaps used by ProseMirror / floating-ui.
  if (!document.elementFromPoint) document.elementFromPoint = () => null
  if (!Range.prototype.getClientRects) {
    Range.prototype.getClientRects = () => []
  }
  if (!Range.prototype.getBoundingClientRect) {
    Range.prototype.getBoundingClientRect = () => ({
      x: 0, y: 0, top: 0, left: 0, bottom: 0, right: 0, width: 0, height: 0,
    })
  }
  if (!window.ResizeObserver) {
    window.ResizeObserver = class {
      observe() {}
      unobserve() {}
      disconnect() {}
    }
  }
})

let seq = 0

function mount(markdown, mode = 'visual') {
  const id = `ed${++seq}`
  const root = document.createElement('div')
  root.id = id
  root.className = 'kbee-md-editor'
  root.innerHTML = `
    <div class="kbee-md-toolbar">
      <button type="button" data-kbee-mode="visual">Visual</button>
      <button type="button" data-kbee-mode="source">Markdown</button>
    </div>
    <p class="kbee-md-error" hidden></p>
    <div class="kbee-md-visual"></div>
    <textarea id="${id}-ta" class="kbee-md-source"></textarea>`
  root.querySelector('textarea').value = markdown
  document.body.appendChild(root)
  return {
    id,
    root,
    textarea: root.querySelector('textarea'),
    ready: Editor.initialize({ id, textareaId: `${id}-ta`, mode }),
  }
}

afterEach(async () => {
  for (const el of Array.from(document.body.children)) {
    await Editor.destroy(el.id)
    el.remove()
  }
})

describe('KbeeMarkdownEditor', () => {
  it('starts in visual mode and hides the textarea', async () => {
    const ed = mount('# Título\n\nTexto.')
    await ed.ready
    expect(ed.root.getAttribute('data-kbee-current-mode')).toBe('visual')
    expect(ed.textarea.hidden).toBe(true)
    expect(ed.root.querySelector('.ProseMirror h1').textContent).toBe('Título')
  })

  it('round-trips kbee-content references and renders them as non-navigable', async () => {
    const md = 'Ver [Ley de Contratos](kbee-content:LEY-000123) para detalles.\n'
    const ed = mount(md)
    await ed.ready
    const ref = ed.root.querySelector('.ProseMirror .kbee-ref')
    expect(ref).not.toBeNull()
    expect(ref.tagName).toBe('SPAN')
    expect(ref.getAttribute('data-kbee-id')).toBe('LEY-000123')
    expect(ref.hasAttribute('href')).toBe(false)
    expect(Editor.getMarkdown(ed.id)).toContain('[Ley de Contratos](kbee-content:LEY-000123)')
  })

  it('drops javascript: links but keeps the text, and reports it', async () => {
    const ed = mount('Haga [clic aquí](javascript:alert(1)) ahora.\n')
    await ed.ready
    expect(ed.root.querySelector('.ProseMirror a')).toBeNull()
    const md = Editor.getMarkdown(ed.id)
    expect(md).toContain('clic aquí')
    expect(md).not.toContain('javascript:')
    expect(ed.root.querySelector('.kbee-md-error').hidden).toBe(false)
  })

  it('treats raw HTML as inert text', async () => {
    const ed = mount('Antes <img src=x onerror="window.__pwned=1"> después\n\n<script>window.__pwned=2</script>\n')
    await ed.ready
    const pm = ed.root.querySelector('.ProseMirror')
    expect(pm.querySelector('img[src]')).toBeNull()
    expect(pm.querySelector('script')).toBeNull()
    expect(pm.textContent).toContain('<script>')
    expect(window.__pwned).toBeUndefined()
  })

  it('does not render images as <img>', async () => {
    const ed = mount('![logo](https://tracker.example.org/p.gif)\n')
    await ed.ready
    const pm = ed.root.querySelector('.ProseMirror')
    expect(pm.querySelector('img[src]')).toBeNull()
    expect(pm.querySelector('.kbee-md-image')).not.toBeNull()
    expect(Editor.getMarkdown(ed.id)).toContain('](https://tracker.example.org/p.gif)')
  })

  it('inserts a content reference at the bookmark', async () => {
    const ed = mount('Primero. Segundo.\n')
    await ed.ready
    await Editor.insertContentReference(ed.id, '00042', 'Fallo [X]')
    const md = Editor.getMarkdown(ed.id)
    expect(md).toContain('[Fallo \\[X\\]](kbee-content:00042)')
    expect(ed.textarea.value).toBe(md)
  })

  it('rejects invalid content ids', async () => {
    const ed = mount('x\n')
    await ed.ready
    await expect(
      Editor.insertContentReference(ed.id, 'a)(javascript:alert(1)', 't')
    ).rejects.toThrow()
  })

  it('switches to source and back keeping edits', async () => {
    const ed = mount('Hola\n')
    await ed.ready
    expect(await Editor.setMode(ed.id, 'source')).toBe(true)
    expect(ed.textarea.hidden).toBe(false)
    ed.textarea.value = '## Nuevo\n\nTexto [ref](kbee-content:A1)\n'
    expect(await Editor.setMode(ed.id, 'visual')).toBe(true)
    expect(ed.root.querySelector('.ProseMirror h2').textContent).toBe('Nuevo')
    expect(Editor.getMarkdown(ed.id)).toContain('[ref](kbee-content:A1)')
  })

  it('source mode inserts into the textarea', async () => {
    const ed = mount('abc', 'source')
    await ed.ready
    ed.textarea.setSelectionRange(1, 1)
    await Editor.insertContentReference(ed.id, 'Z9', 'Z')
    expect(ed.textarea.value).toBe('a[Z](kbee-content:Z9)bc')
  })

  it('setMarkdown replaces the content', async () => {
    const ed = mount('viejo\n')
    await ed.ready
    await Editor.setMarkdown(ed.id, '# nuevo\n')
    expect(ed.root.querySelector('.ProseMirror h1').textContent).toBe('nuevo')
    expect(ed.textarea.value).toBe('# nuevo\n')
  })

  it('setReadOnly blocks insertions', async () => {
    const ed = mount('x\n')
    await ed.ready
    await Editor.setReadOnly(ed.id, true)
    expect(await Editor.insertMarkdown(ed.id, 'y')).toBe(false)
    expect(ed.root.querySelector('.ProseMirror').getAttribute('contenteditable')).toBe('false')
  })

  it('re-initializing the same id destroys the previous instance', async () => {
    const ed = mount('uno\n')
    await ed.ready
    const first = Editor._instance(ed.id)
    await Editor.initialize({ id: ed.id, textareaId: `${ed.id}-ta`, mode: 'visual' })
    expect(first.destroyed).toBe(true)
    expect(Editor._instance(ed.id)).not.toBe(first)
  })
})
