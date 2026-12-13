// Pure security helpers. No DOM, no Milkdown: easy to unit test.

export const KBEE_SCHEME = 'kbee-content:'

/** Protocols that may become a real, navigable link in the editor. */
const SAFE_PROTOCOLS = new Set(['http:', 'https:', 'mailto:'])

/**
 * Opaque content ids: never converted to numbers. Restricted to a charset
 * that needs no escaping inside a Markdown link destination.
 * Must stay in sync with KbeeContentReference.ID_PATTERN (Java).
 */
const CONTENT_ID_PATTERN = /^[A-Za-z0-9][A-Za-z0-9._~:-]{0,199}$/

function isIgnoredChar(code) {
  return (
    code <= 0x20 ||
    (code >= 0x7f && code <= 0xa0) ||
    (code >= 0x200b && code <= 0x200d) ||
    code === 0x2028 ||
    code === 0x2029 ||
    code === 0xfeff
  )
}

/** Removes characters browsers ignore while resolving a URL scheme. */
export function normalizeHref(href) {
  if (typeof href !== 'string') return ''
  let out = ''
  for (const ch of href.trim()) {
    if (!isIgnoredChar(ch.codePointAt(0) ?? 0)) out += ch
  }
  return out
}

export function isValidContentId(id) {
  return typeof id === 'string' && CONTENT_ID_PATTERN.test(id)
}

/** Returns the opaque id of a `kbee-content:` href, or null. */
export function parseContentHref(href) {
  if (typeof href !== 'string') return null
  if (!href.startsWith(KBEE_SCHEME)) return null
  const id = href.slice(KBEE_SCHEME.length)
  return isValidContentId(id) ? id : null
}

/**
 * Link allowlist: http, https, mailto, valid kbee-content references,
 * fragments and same-site absolute paths. Everything else (javascript:,
 * data:, vbscript:, file:, protocol-relative //host, ...) is rejected.
 */
export function isAllowedHref(href) {
  if (typeof href !== 'string') return false
  if (href.startsWith(KBEE_SCHEME)) return parseContentHref(href) !== null
  const normalized = normalizeHref(href)
  if (!normalized) return false
  const scheme = /^([a-z][a-z0-9+.-]*):/i.exec(normalized)?.[1]
  if (scheme) return SAFE_PROTOCOLS.has(`${scheme.toLowerCase()}:`)
  if (normalized.startsWith('#')) return true
  if (normalized.startsWith('/') && !normalized.startsWith('//')) return true
  return false
}

/** Escapes text for use as Markdown link text. */
export function escapeLinkText(text) {
  return String(text ?? '')
    .replace(/[\r\n]+/g, ' ')
    .replace(/([\\[\]])/g, '\\$1')
}

/** Builds `[title](kbee-content:id)`; throws on an invalid id. */
export function contentReferenceMarkdown(contentId, title) {
  if (!isValidContentId(contentId)) {
    throw new Error('Invalid content id')
  }
  const text = String(title ?? '').trim() || contentId
  return `[${escapeLinkText(text)}](${KBEE_SCHEME}${contentId})`
}
