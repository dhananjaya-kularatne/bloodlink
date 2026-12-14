import { useThunderID } from '@thunderid/react'
import AccountSummary from './AccountSummary.tsx'
import LandingPage from './LandingPage.tsx'

export default function HomePage() {
  const { isLoading, isSignedIn } = useThunderID()

  if (isLoading) {
    return <p className="mx-auto max-w-7xl px-6 py-24 text-muted">Loading…</p>
  }
  return isSignedIn ? <AccountSummary /> : <LandingPage />
}
