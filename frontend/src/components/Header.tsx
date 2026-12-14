import { useThunderID } from '@thunderid/react'
import { useProfile } from '../auth/useProfile.ts'
import Logo from './Logo.tsx'
import UserMenu from './UserMenu.tsx'

const NAV_LINKS = [
  { label: 'Home', href: '/#top' },
  { label: 'How it works', href: '/#how-it-works' },
  { label: 'For donors', href: '/#for-donors' },
  { label: 'For hospitals', href: '/#for-hospitals' },
  { label: 'FAQs', href: '/#faqs' },
]

export default function Header() {
  const { isLoading, isSignedIn, signIn, signUp, signOut } = useThunderID()
  const profile = useProfile()

  return (
    <header className="sticky top-0 z-40 border-b border-line/70 bg-white/90 backdrop-blur">
      <div className="mx-auto flex h-20 max-w-7xl items-center justify-between gap-6 px-6">
        <Logo />

        {!isSignedIn && (
          <nav aria-label="Main" className="hidden items-center gap-8 text-[15px] font-medium lg:flex">
            {NAV_LINKS.map((link) => (
              <a key={link.href} href={link.href} className="text-ink/80 transition hover:text-brand">
                {link.label}
              </a>
            ))}
          </nav>
        )}

        {isLoading ? (
          <span className="w-48" />
        ) : isSignedIn ? (
          profile && <UserMenu profile={profile} onSignOut={() => signOut()} />
        ) : (
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => signIn()}
              className="rounded-lg border border-brand px-5 py-2.5 text-sm font-semibold text-brand transition hover:bg-brand-50"
            >
              Sign in
            </button>
            <button
              type="button"
              onClick={() => signUp()}
              className="hidden rounded-lg bg-brand px-5 py-2.5 text-sm font-semibold text-white shadow-sm shadow-brand/30 transition hover:bg-brand-dark sm:block"
            >
              Create an account
            </button>
          </div>
        )}
      </div>
    </header>
  )
}
