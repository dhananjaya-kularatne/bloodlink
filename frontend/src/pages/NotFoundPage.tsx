import { Link } from 'react-router'
import Icon from '../components/Icon.tsx'

export default function NotFoundPage() {
  return (
    <section className="bg-gradient-to-b from-brand-50 to-white">
      <div className="mx-auto flex max-w-3xl flex-col items-center px-6 py-24 text-center">
        <span className="flex size-20 items-center justify-center rounded-full bg-brand-100 text-brand">
          <Icon name="droplet" className="size-9" />
        </span>
        <p className="mt-6 text-6xl font-extrabold text-brand">404</p>
        <h1 className="mt-3 text-3xl font-extrabold tracking-tight">This page could not be found</h1>
        <p className="mt-3 text-muted">The address may be wrong, or the page may have moved.</p>
        <Link
          to="/"
          className="mt-8 inline-flex items-center gap-2 rounded-lg bg-brand px-6 py-3 font-semibold text-white transition hover:bg-brand-dark"
        >
          Back to home
          <Icon name="arrowRight" className="size-4" />
        </Link>
      </div>
    </section>
  )
}
