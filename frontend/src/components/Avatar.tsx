// Palette colours that all pass WCAG AA with white text.
const AVATAR_COLOURS = ['bg-brand', 'bg-brand-dark', 'bg-success', 'bg-info', 'bg-quiet']

function initialsOf(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  const first = parts[0][0]
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return (first + last).toUpperCase()
}

/** Picks the same colour for the same name every time. */
function colourFor(name: string): string {
  let hash = 0
  for (const char of name) {
    hash = (hash * 31 + char.charCodeAt(0)) >>> 0
  }
  return AVATAR_COLOURS[hash % AVATAR_COLOURS.length]
}

export default function Avatar({ name }: { name: string }) {
  return (
    <span
      aria-hidden="true"
      className={`inline-flex size-9 items-center justify-center rounded-full text-sm font-semibold text-white ${colourFor(name)}`}
    >
      {initialsOf(name)}
    </span>
  )
}
