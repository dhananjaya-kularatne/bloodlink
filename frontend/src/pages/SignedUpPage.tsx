import { Navigate } from 'react-router'
import { useThunderID } from '@thunderid/react'
import donorCheckup from '../assets/illustrations/donor-checkup.svg'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { PageShell } from '../components/ui.tsx'

/** Where Choreo IAM sends new users after sign-up; they sign in once to start using BloodLink. */
export default function SignedUpPage() {
  const { isLoading, isSignedIn, signIn } = useThunderID()

  if (isLoading) return <PageShell><p className="py-16 text-muted">Loading…</p></PageShell>
  if (isSignedIn) return <Navigate to="/" replace />

  return (
    <PageShell>
      <section className="mx-auto max-w-xl rounded-3xl bg-white p-10 text-center shadow-sm ring-1 ring-line">
        <img src={donorCheckup} alt="" className="mx-auto h-36 w-auto" />
        <span className="mt-6 inline-flex items-center gap-2 rounded-full bg-success/10 px-3 py-1 text-sm font-semibold text-success">
          <Icon name="check" className="size-4" />
          Account created
        </span>
        <h1 className="mt-4 text-2xl font-extrabold tracking-tight">Welcome to BloodLink</h1>
        <p className="mt-2 text-muted">
          Sign in with your new username and password, then add your blood group and district so nearby
          hospitals can find you.
        </p>
        <button type="button" onClick={() => signIn()} className={`${buttonClass()} mt-6`}>
          Sign in to continue
          <Icon name="arrowRight" className="size-4" />
        </button>
      </section>
    </PageShell>
  )
}
