import { Link } from 'react-router'
import { useThunderID } from '@thunderid/react'
import { useProfile } from '../auth/useProfile.ts'
import Avatar from './Avatar.tsx'

export default function Header() {
  const { isLoading, isSignedIn, signIn, signOut } = useThunderID()
  const profile = useProfile()

  return (
    <header className="border-b border-line bg-white">
      <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
        <Link to="/" className="text-xl font-bold text-brand">
          BloodLink
        </Link>

        {isLoading ? null : isSignedIn ? (
          <div className="flex items-center gap-3">
            {profile && (
              <>
                <Avatar name={profile.displayName} />
                <span className="hidden text-sm text-ink sm:inline">{profile.displayName}</span>
              </>
            )}
            <button
              type="button"
              onClick={() => signOut()}
              className="rounded-md border border-field px-3 py-1.5 text-sm font-medium text-ink hover:bg-page"
            >
              Sign out
            </button>
          </div>
        ) : (
          <button
            type="button"
            onClick={() => signIn()}
            className="rounded-md bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark"
          >
            Sign in
          </button>
        )}
      </div>
    </header>
  )
}
