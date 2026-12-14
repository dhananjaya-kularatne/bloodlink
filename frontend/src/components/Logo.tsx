import { Link } from 'react-router'

/** A red blood drop with a heartbeat line, followed by the product name. */
export default function Logo({ inverted = false }: { inverted?: boolean }) {
  return (
    <Link to="/" className="flex items-center gap-2">
      <svg viewBox="0 0 32 40" aria-hidden="true" className="h-9 w-7">
        <path
          d="M16 1c-.4 0-.7.2-1 .5C12.6 4.6 2 17.6 2 25.5a14 14 0 0 0 28 0C30 17.6 19.4 4.6 17 1.5c-.3-.3-.6-.5-1-.5Z"
          className={inverted ? 'fill-white' : 'fill-brand'}
        />
        <path
          d="M7 27h5l2-4 3 8 2-5h6"
          fill="none"
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
          className={inverted ? 'stroke-brand' : 'stroke-white'}
        />
      </svg>
      <span
        className={`text-2xl font-extrabold tracking-tight ${inverted ? 'text-white' : 'text-brand'}`}
      >
        BloodLink
      </span>
    </Link>
  )
}
