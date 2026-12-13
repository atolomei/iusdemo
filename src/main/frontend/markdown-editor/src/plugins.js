// Milkdown plugins that enforce the Ateneo security rules inside the editor.
import { imageSchema, linkSchema } from '@milkdown/kit/preset/commonmark'
import { Plugin, PluginKey } from '@milkdown/kit/prose/state'
import { $ctx, $prose } from '@milkdown/kit/utils'

import {
  isAllowedHref,
  isValidContentId,
  KBEE_SCHEME,
  parseContentHref,
} from './security.js'

/**
 * Per-editor report of content dropped by the sanitizer while parsing.
 * Each editor must `ctx.set` its own object; the default is never mutated.
 */
export const sanitizeReportCtx = $ctx(
  Object.freeze({ dropped: 0 }),
  'kbeeSanitizeReport'
)

function reportDropped(ctx) {
  try {
    const report = ctx.get(sanitizeReportCtx.key)
    if (!Object.isFrozen(report)) report.dropped++
  } catch {
    // report slice not installed
  }
}

/**
 * Link mark:
 * - `kbee-content:<id>` renders as a non-navigable, visually distinct span.
 * - Disallowed hrefs are dropped at parse time (text is kept, link removed).
 * - Markdown serialization is the standard `[text](href "title")`, so
 *   references survive round-trips unchanged.
 */
export const kbeeLinkSchema = linkSchema.extendSchema((prev) => (ctx) => {
  const base = prev(ctx)
  return {
    ...base,
    parseDOM: [
      {
        tag: 'span.kbee-ref[data-kbee-id]',
        priority: 60,
        getAttrs: (dom) => {
          const id = dom.getAttribute('data-kbee-id')
          if (!isValidContentId(id)) return false
          return {
            href: KBEE_SCHEME + id,
            title: dom.getAttribute('data-kbee-title'),
          }
        },
      },
      {
        tag: 'a[href]',
        getAttrs: (dom) => {
          const href = dom.getAttribute('href')
          if (!isAllowedHref(href)) return false
          return { href, title: dom.getAttribute('title') }
        },
      },
    ],
    toDOM: (mark) => {
      const { href, title } = mark.attrs
      const contentId = parseContentHref(href)
      if (contentId !== null) {
        const attrs = {
          class: 'kbee-ref',
          'data-kbee-id': contentId,
          title: `Referencia a contenido: ${contentId}`,
        }
        if (title) attrs['data-kbee-title'] = title
        return ['span', attrs]
      }
      if (!isAllowedHref(href)) {
        return ['span', { class: 'kbee-md-unsafe-link' }]
      }
      const attrs = { href, rel: 'noopener noreferrer nofollow' }
      if (title) attrs.title = title
      return ['a', attrs]
    },
    parseMarkdown: {
      match: (node) => node.type === 'link',
      runner: (state, node, markType) => {
        const url = node.url
        if (!isAllowedHref(url)) {
          reportDropped(ctx)
          state.next(node.children)
          return
        }
        state.openMark(markType, { href: url, title: node.title ?? null })
        state.next(node.children)
        state.closeMark(markType)
      },
    },
  }
})

/**
 * Image node: kept in the Markdown, but never rendered as <img>, so a
 * document cannot trigger external requests (tracking pixels, etc.).
 */
export const inertImageSchema = imageSchema.extendSchema((prev) => (ctx) => {
  const base = prev(ctx)
  return {
    ...base,
    parseDOM: [
      {
        tag: 'span.kbee-md-image[data-src]',
        priority: 60,
        getAttrs: (dom) => ({
          src: dom.getAttribute('data-src') || '',
          alt: dom.getAttribute('data-alt') || '',
          title: dom.getAttribute('data-title') || '',
        }),
      },
      ...(base.parseDOM ?? []),
    ],
    toDOM: (node) => {
      const { src, alt, title } = node.attrs
      return [
        'span',
        {
          class: 'kbee-md-image',
          'data-src': src,
          'data-alt': alt,
          'data-title': title,
          title: `Imagen no cargada: ${src}`,
        },
        `[imagen: ${alt || src}]`,
      ]
    },
  }
})

/**
 * Removes link marks whose href is not allowed, whatever their origin
 * (paste, link tooltip, commands).
 */
export const sanitizeLinksPlugin = $prose(
  () =>
    new Plugin({
      key: new PluginKey('KBEE_SANITIZE_LINKS'),
      appendTransaction: (transactions, _oldState, state) => {
        if (!transactions.some((tr) => tr.docChanged)) return null
        const linkType = state.schema.marks.link
        if (!linkType) return null
        let tr = null
        state.doc.descendants((node, pos) => {
          if (!node.isInline) return
          for (const mark of node.marks) {
            if (mark.type === linkType && !isAllowedHref(mark.attrs.href)) {
              tr = tr ?? state.tr
              tr.removeMark(pos, pos + node.nodeSize, mark)
            }
          }
        })
        return tr
      },
    })
)
