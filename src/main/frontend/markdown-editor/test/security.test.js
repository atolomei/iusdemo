import { describe, expect, it } from 'vitest'

import {
  contentReferenceMarkdown,
  escapeLinkText,
  isAllowedHref,
  isValidContentId,
  parseContentHref,
} from '../src/security.js'

describe('isAllowedHref', () => {
  it.each([
    'https://example.org/a?b=1',
    'http://example.org',
    'mailto:mesa@example.org',
    '#seccion-2',
    '/contenido/123',
    'kbee-content:ABC-123',
  ])('allows %s', (href) => expect(isAllowedHref(href)).toBe(true))

  it.each([
    'javascript:alert(1)',
    'JaVaScRiPt:alert(1)',
    ' javascript:alert(1)',
    'java\tscript:alert(1)',
    'java\u200bscript:alert(1)',
    'data:text/html,<script>alert(1)</script>',
    'vbscript:msgbox(1)',
    'file:///etc/passwd',
    '//evil.example.org',
    'relative/path',
    'kbee-content:',
    'kbee-content:a b',
    'kbee-content:x)y',
    '',
    null,
    undefined,
  ])('rejects %s', (href) => expect(isAllowedHref(href)).toBe(false))
})

describe('content ids', () => {
  it('keeps ids opaque (no numeric conversion)', () => {
    expect(parseContentHref('kbee-content:000123')).toBe('000123')
    expect(parseContentHref('kbee-content:9007199254740993')).toBe('9007199254740993')
  })

  it('validates ids', () => {
    expect(isValidContentId('doc-1.2_v3~a:b')).toBe(true)
    expect(isValidContentId('-starts-with-dash')).toBe(false)
    expect(isValidContentId('with space')).toBe(false)
    expect(isValidContentId('a'.repeat(201))).toBe(false)
    expect(isValidContentId(123)).toBe(false)
  })
})

describe('contentReferenceMarkdown', () => {
  it('escapes the title', () => {
    expect(escapeLinkText('a [b] \\ c\nd')).toBe('a \\[b\\] \\\\ c d')
    expect(contentReferenceMarkdown('X-1', 'Ley [27.430]')).toBe(
      '[Ley \\[27.430\\]](kbee-content:X-1)'
    )
  })

  it('falls back to the id as text', () => {
    expect(contentReferenceMarkdown('X-1', '  ')).toBe('[X-1](kbee-content:X-1)')
  })

  it('rejects invalid ids', () => {
    expect(() => contentReferenceMarkdown('x)(javascript:alert(1)', 't')).toThrow()
  })
})
