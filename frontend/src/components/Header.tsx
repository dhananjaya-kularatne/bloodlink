import { useState } from 'react'
import { NavLink } from 'react-router'
import { useThunderID } from '@thunderid/react'
import { appLinks } from '../auth/navigation.ts'
import { goToSignUp } from '../auth/signUp.ts'
import { useProfile } from '../auth/useProfile.ts'
import Icon from './Icon.tsx'
import Logo from './Logo.tsx'
import { buttonClass } from './styles.ts'
import UserMenu from './UserMenu.tsx'

const NAV_LINKS = [
  { label: 'Home', href: '/#top' },
  { label: 'How it works', href: '/#how-it-works' },
  { label: 'For donors', href: '/#for-donors' },
  { label: 'For hospitals', href: '/#for-hospitals' },
  { label: 'FAQs', href: '/#faqs' },
]

export default function Header() {
  const { isLoading, isSignedIn, signIn, signOut } = useThunderID()
  const profile = useProfile()
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <header className="sticky top-0 z-40 border-b border-line/70 bg-white/90 backdrop-blur">
      <div className="mx-auto flex h-20 max-w-7xl items-center justify-between gap-6 px-6">
        <Logo />

        {isSignedIn && profile && (
          <nav aria-label="Main" className="hidden flex-1 items-center gap-1 pl-6 text-[15px] font-medium md:flex">
            {appLinks(profile.roles).map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                // Only the dashboard needs an exact match; /requests stays lit on a request's own page.
                end={link.to === '/'}
                className={({ isActive }) =>
                  `rounded-lg px-3.5 py-2 transition ${isActive ? 'bg-brand-50 text-brand' : 'text-ink/80 hover:text-brand'}`
                }
              >
                {link.label}
              </NavLink>
            ))}
          </nav>
        )}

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
              onClick={goToSignUp}
              className="hidden rounded-lg bg-brand px-5 py-2.5 text-sm font-semibold text-white shadow-sm shadow-brand/30 transition hover:bg-brand-dark sm:block"
            >
              Create an account
            </button>
            <button
              type="button"
              onClick={() => setMenuOpen((open) => !open)}
              aria-expanded={menuOpen}
              aria-controls="site-menu"
              aria-label={menuOpen ? 'Close menu' : 'Open menu'}
              className="rounded-lg p-2.5 text-ink ring-1 ring-line transition hover:bg-brand-50 lg:hidden"
            >
              <Icon name={menuOpen ? 'x' : 'menu'} className="size-5" />
            </button>
          </div>
        )}
      </div>

      {/* Below laptop width the section links move into this menu. */}
      {!isSignedIn && menuOpen && (
        <nav id="site-menu" aria-label="Sections" className="border-t border-line bg-white px-6 py-4 lg:hidden">
          <ul className="space-y-1">
            {NAV_LINKS.map((link) => (
              <li key={link.href}>
                <a
                  href={link.href}
                  onClick={() => setMenuOpen(false)}
                  className="block rounded-lg px-3 py-2.5 font-medium text-ink/80 transition hover:bg-brand-50 hover:text-brand"
                >
                  {link.label}
                </a>
              </li>
            ))}
          </ul>
          <button type="button" onClick={goToSignUp} className={`${buttonClass()} mt-3 w-full sm:hidden`}>
            Create an account
          </button>
        </nav>
      )}
    </header>
  )
}
