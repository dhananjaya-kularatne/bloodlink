import { useEffect, useRef, useState } from 'react'
import { Navigate } from 'react-router'
import { useThunderID } from '@thunderid/react'
import donorCheckup from '../assets/illustrations/donor-checkup.svg'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { PageShell } from '../components/ui.tsx'

/** Where Choreo IAM sends people after sign-up; it starts sign-in so a new donor needs no extra click. */
export default function SignedUpPage() {
  const { isLoading, isSignedIn, signIn } = useThunderID()
  const started = useRef(false)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    // The ref stops React's development double-run from starting sign-in twice.
    if (isLoading || isSignedIn || started.current) return
    started.current = true
    signIn().catch(() => setFailed(true))
  }, [isLoading, isSignedIn, signIn])

  if (isSignedIn) return <Navigate to="/" replace />

  return (
    <PageShell>
      <section className="mx-auto max-w-xl rounded-3xl bg-white p-10 text-center shadow-sm ring-1 ring-line">
        <img src={donorCheckup} alt="" className="mx-auto h-36 w-auto" />
        <h1 className="mt-6 text-2xl font-extrabold tracking-tight">Welcome to BloodLink</h1>
        {failed ? (
          <p className="mt-2 text-muted">We couldn't open the sign-in page. Please try again.</p>
        ) : (
          <p className="mt-2 text-muted" aria-live="polite">
            Taking you to the sign-in page… If you have just created your account, sign in with your new
            username and password.
          </p>
        )}
        <button type="button" onClick={() => signIn().catch(() => setFailed(true))} className={`${buttonClass(failed ? 'primary' : 'secondary')} mt-6`}>
          {failed ? 'Try again' : 'Not moving? Sign in'}
          <Icon name="arrowRight" className="size-4" />
        </button>
      </section>
    </PageShell>
  )
}
