import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useThunderID } from '@thunderid/react'
import { buttonClass } from '../components/styles.ts'
import { MessagePanel, PageShell } from '../components/ui.tsx'
import { isDonor } from './roles.ts'
import { useProfile } from './useProfile.ts'

/** Shows the page only to signed-in users with one of these roles ("donor" means no staff role). */
export default function RequireRole({ roles, children }: { roles: string[]; children: ReactNode }) {
  const { isLoading, isSignedIn, signIn } = useThunderID()
  const profile = useProfile()

  if (isLoading || (isSignedIn && !profile)) {
    return <PageShell><p className="py-16 text-muted">Loading…</p></PageShell>
  }
  if (!isSignedIn || !profile) {
    return (
      <PageShell>
        <MessagePanel
          icon="lock"
          title="Sign in to continue"
          action={<button type="button" onClick={() => signIn()} className={buttonClass()}>Sign in</button>}
        >
          You need to be signed in to see this page.
        </MessagePanel>
      </PageShell>
    )
  }
  const allowed = roles.some((role) => (role === 'donor' ? isDonor(profile.roles) : profile.roles.includes(role)))
  if (!allowed) {
    return (
      <PageShell>
        <MessagePanel
          icon="shieldCheck"
          title="This page is not for your role"
          action={<Link to="/" className={buttonClass()}>Back to your dashboard</Link>}
        >
          Your account does not have access to this page.
        </MessagePanel>
      </PageShell>
    )
  }
  return children
}
