import { useThunderID } from '@thunderid/react'
import { useProfile } from '../auth/useProfile.ts'

export default function HomePage() {
  const { isLoading, isSignedIn, signIn } = useThunderID()
  const profile = useProfile()

  if (isLoading) {
    return <p className="text-muted">Loading…</p>
  }

  if (isSignedIn) {
    return (
      <section className="rounded-lg border border-line bg-white p-6">
        <h1 className="text-2xl font-semibold">
          Welcome{profile?.givenName ? `, ${profile.givenName}` : ''}
        </h1>
        <p className="mt-2 text-muted">You are signed in to BloodLink.</p>
      </section>
    )
  }

  return (
    <section className="py-12 text-center">
      <h1 className="text-4xl font-bold text-ink">
        Reach willing blood donors <span className="text-brand">faster</span>
      </h1>
      <p className="mx-auto mt-4 max-w-xl text-muted">
        Hospitals post urgent blood requests. BloodLink notifies nearby, compatible and eligible
        donors, who choose whether to help.
      </p>
      <button
        type="button"
        onClick={() => signIn()}
        className="mt-8 rounded-md bg-primary px-6 py-3 font-semibold text-white hover:bg-primary-dark"
      >
        Sign in or register as a donor
      </button>
    </section>
  )
}
