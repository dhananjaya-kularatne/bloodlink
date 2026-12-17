import Icon from './Icon.tsx'

function initialsOf(name: string): string | null {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return null
  const first = parts[0][0]
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return (first + last).toUpperCase()
}

const SIZES = {
  sm: 'size-9 text-sm',
  md: 'size-11 text-sm',
  lg: 'size-12 text-base',
}

/** The user's initials in a brand-red circle, or a person icon when there is no name. */
export default function Avatar({ name, size = 'sm' }: { name: string; size?: keyof typeof SIZES }) {
  return (
    <span
      aria-hidden="true"
      className={`inline-flex shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-brand to-brand-dark font-bold text-white ${SIZES[size]}`}
    >
      {initialsOf(name) ?? <Icon name="user" className="size-1/2" />}
    </span>
  )
}
