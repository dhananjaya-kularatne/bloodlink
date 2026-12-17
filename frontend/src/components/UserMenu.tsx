import { useEffect, useId, useRef, useState } from 'react'
import { Link } from 'react-router'
import { appLinks } from '../auth/navigation.ts'
import { roleLabel } from '../auth/roles.ts'
import type { Profile } from '../auth/useProfile.ts'
import Avatar from './Avatar.tsx'
import Icon from './Icon.tsx'

/** Avatar button that opens the account menu: who you are, your account, sign out. */
export default function UserMenu({ profile, onSignOut }: { profile: Profile; onSignOut: () => void }) {
  const [open, setOpen] = useState(false)
  const menuId = useId()
  const rootRef = useRef<HTMLDivElement>(null)
  const buttonRef = useRef<HTMLButtonElement>(null)

  // Close when clicking outside the menu or pressing Escape.
  useEffect(() => {
    if (!open) return
    const onPointerDown = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false)
        buttonRef.current?.focus()
      }
    }
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  return (
    <div ref={rootRef} className="relative">
      <button
        ref={buttonRef}
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        aria-controls={menuId}
        aria-label={profile.displayName ? `Account menu for ${profile.displayName}` : 'Account menu'}
        onClick={() => setOpen((value) => !value)}
        className={`flex rounded-full ring-4 transition focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-brand ${
          open ? 'ring-brand-200' : 'ring-transparent hover:ring-brand-100'
        }`}
      >
        <Avatar name={profile.displayName} size="md" />
      </button>

      {open && (
        <div
          id={menuId}
          role="menu"
          className="absolute right-0 z-50 mt-3 w-80 origin-top-right overflow-hidden rounded-2xl bg-white shadow-2xl shadow-ink/10 ring-1 ring-line"
        >
          <div className="flex items-center gap-3 bg-brand-50 p-4">
            <Avatar name={profile.displayName} size="lg" />
            <div className="min-w-0">
              <p className="truncate font-bold">{profile.displayName || 'Your account'}</p>
              {profile.email && <p className="truncate text-sm text-muted">{profile.email}</p>}
              <span className="mt-1.5 inline-flex items-center gap-1 rounded-full bg-white px-2 py-0.5 text-xs font-semibold text-brand ring-1 ring-brand-200">
                <Icon name="shieldCheck" className="size-3.5" />
                {roleLabel(profile.roles)}
              </span>
            </div>
          </div>
          <div className="p-2">
            {/* On small screens the header hides its links, so the menu lists them. */}
            {appLinks(profile.roles).map((link) => (
              <Link
                key={link.to}
                to={link.to}
                role="menuitem"
                onClick={() => setOpen(false)}
                className="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition hover:bg-brand-50"
              >
                <Icon name={link.to === '/' ? 'user' : 'arrowRight'} className="size-4 text-muted" />
                {link.to === '/' ? 'Your account' : link.label}
              </Link>
            ))}
            <button
              type="button"
              role="menuitem"
              onClick={onSignOut}
              className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-brand transition hover:bg-brand-50"
            >
              <Icon name="logOut" className="size-4" />
              Sign out
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
