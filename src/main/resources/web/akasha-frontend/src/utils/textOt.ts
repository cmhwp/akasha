import DiffMatchPatch from 'diff-match-patch'

export type TextOpComponent =
  | { type: 'retain'; count: number }
  | { type: 'delete'; count: number }
  | { type: 'insert'; text: string }

export type TextOp = TextOpComponent[]

function pushOp(out: TextOp, c: TextOpComponent) {
  const last = out[out.length - 1]
  if (!last) {
    out.push(c)
    return
  }
  if (last.type !== c.type) {
    out.push(c)
    return
  }
  if (c.type === 'insert' && last.type === 'insert') {
    last.text += c.text
    return
  }
  if ((c.type === 'retain' && last.type === 'retain') || (c.type === 'delete' && last.type === 'delete')) {
    last.count += c.count
    return
  }
  out.push(c)
}

export function normalize(op: TextOp): TextOp {
  const out: TextOp = []
  for (const c of op || []) {
    if (!c) continue
    if (c.type === 'insert') {
      if (!c.text) continue
      pushOp(out, { type: 'insert', text: c.text })
    } else {
      const n = Number.isFinite(c.count) ? c.count : 0
      if (n <= 0) continue
      pushOp(out, { type: c.type, count: n })
    }
  }
  return out
}

export function apply(base: string, op: TextOp): string {
  const src = base || ''
  const o = normalize(op)
  let idx = 0
  let out = ''
  for (const c of o) {
    if (c.type === 'retain') {
      out += src.slice(idx, idx + c.count)
      idx += c.count
    } else if (c.type === 'delete') {
      idx += c.count
    } else {
      out += c.text
    }
  }
  out += src.slice(idx)
  return out
}

export function isEmpty(op: TextOp): boolean {
  return normalize(op).length === 0
}

export function fromDiff(before: string, after: string): TextOp {
  if (before === after) return []
  const dmp = new DiffMatchPatch()
  const diffs = dmp.diff_main(before, after) as Array<[number, string]>
  dmp.diff_cleanupEfficiency(diffs)
  const out: TextOp = []
  for (const [t, s] of diffs) {
    if (!s) continue
    if (t === 0) pushOp(out, { type: 'retain', count: s.length })
    else if (t === -1) pushOp(out, { type: 'delete', count: s.length })
    else if (t === 1) pushOp(out, { type: 'insert', text: s })
  }
  return normalize(out)
}

/**
 * Transform A against B.
 * Tie-break: when both insert at the same position, smaller clientId wins.
 */
export function transform(a: TextOp, b: TextOp, clientIdA: string, clientIdB: string): TextOp {
  const A = normalize(a)
  const B = normalize(b)
  const out: TextOp = []

  let ia = 0
  let ib = 0
  let offA = 0
  let offB = 0

  const safeA = clientIdA || ''
  const safeB = clientIdB || ''

  const len = (c?: TextOpComponent) => {
    if (!c) return 0
    return c.type === 'insert' ? c.text.length : c.count
  }

  while (ia < A.length || ib < B.length) {
    const ca = ia < A.length ? A[ia] : undefined
    const cb = ib < B.length ? B[ib] : undefined

    if (ca?.type === 'insert') {
      if (cb?.type === 'insert') {
        if (safeA <= safeB) {
          pushOp(out, { type: 'insert', text: ca.text })
          ia += 1
        } else {
          pushOp(out, { type: 'retain', count: cb.text.length })
          ib += 1
        }
        continue
      }
      pushOp(out, { type: 'insert', text: ca.text })
      ia += 1
      continue
    }

    if (cb?.type === 'insert') {
      pushOp(out, { type: 'retain', count: cb.text.length })
      ib += 1
      continue
    }

    if (!ca && !cb) break

    const remA = Math.max(0, len(ca) - offA)
    const remB = Math.max(0, len(cb) - offB)
    const step = Math.min(remA || Number.MAX_SAFE_INTEGER, remB || Number.MAX_SAFE_INTEGER)
    if (!Number.isFinite(step) || step <= 0) {
      if (ca && offA >= len(ca)) { ia += 1; offA = 0 }
      if (cb && offB >= len(cb)) { ib += 1; offB = 0 }
      continue
    }

    const ta = ca?.type || 'retain'
    const tb = cb?.type || 'retain'

    if (ta === 'retain' && tb === 'retain') pushOp(out, { type: 'retain', count: step })
    else if (ta === 'delete' && tb === 'retain') pushOp(out, { type: 'delete', count: step })
    else if (ta === 'retain' && tb === 'delete') {
      // skip
    } else if (ta === 'delete' && tb === 'delete') {
      // skip
    } else {
      throw new Error('Unsupported transform combination')
    }

    offA += step
    offB += step
    if (ca && offA >= len(ca)) { ia += 1; offA = 0 }
    if (cb && offB >= len(cb)) { ib += 1; offB = 0 }
  }

  return normalize(out)
}

export function compose(a: TextOp, b: TextOp): TextOp {
  // Compose a then b.
  const A = normalize(a)
  const B = normalize(b)
  const out: TextOp = []

  let ia = 0
  let ib = 0
  let offA = 0
  let offB = 0

  const peek = (arr: TextOp, i: number) => (i < arr.length ? arr[i] : undefined)
  const len = (c?: TextOpComponent) => {
    if (!c) return 0
    return c.type === 'insert' ? c.text.length : c.count
  }

  while (ia < A.length || ib < B.length) {
    const ca = peek(A, ia)
    const cb = peek(B, ib)

    if (cb?.type === 'insert') {
      pushOp(out, { type: 'insert', text: cb.text })
      ib += 1
      continue
    }
    if (ca?.type === 'delete') {
      const rem = len(ca) - offA
      pushOp(out, { type: 'delete', count: rem })
      ia += 1
      offA = 0
      continue
    }
    if (!ca && !cb) break

    const remA = Math.max(0, len(ca) - offA)
    const remB = Math.max(0, len(cb) - offB)
    const step = Math.min(remA || Number.MAX_SAFE_INTEGER, remB || Number.MAX_SAFE_INTEGER)
    if (!Number.isFinite(step) || step <= 0) {
      if (ca && offA >= len(ca)) { ia += 1; offA = 0 }
      if (cb && offB >= len(cb)) { ib += 1; offB = 0 }
      continue
    }

    if (ca?.type === 'retain' && cb?.type === 'retain') {
      pushOp(out, { type: 'retain', count: step })
      offA += step
      offB += step
    } else if (ca?.type === 'insert' && cb?.type === 'retain') {
      const s = ca.text.slice(offA, offA + step)
      pushOp(out, { type: 'insert', text: s })
      offA += step
      offB += step
    } else if (ca?.type === 'retain' && cb?.type === 'delete') {
      pushOp(out, { type: 'delete', count: step })
      offA += step
      offB += step
    } else if (ca?.type === 'insert' && cb?.type === 'delete') {
      // delete part of inserted text => just advance both
      offA += step
      offB += step
    } else {
      throw new Error('Unsupported compose combination')
    }

    if (ca && offA >= len(ca)) { ia += 1; offA = 0 }
    if (cb && offB >= len(cb)) { ib += 1; offB = 0 }
  }

  return normalize(out)
}

