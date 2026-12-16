import { useThunderID } from '@thunderid/react'
import { useState } from 'react'
import { returnedFromSignIn } from '../auth/signInReturn.ts'
import { buttonClass } from './styles.ts'
import { Alert } from './ui.tsx'

/** Says so when someone comes back from Choreo IAM's sign-in page but isn't signed in. */
export default function SignInNotice() {
  const { isLoading, isSignedIn, signIn } = useThunderID()
  const [dismissed, setDismissed] = useState(false)

  if (!returnedFromSignIn || isLoading || isSignedIn || dismissed) return null

  return (
    <div className="mx-auto w-full max-w-7xl px-6 pt-6">
      <Alert tone="error">
        <span>
          Sign-in didn’t finish. This happens when sign-in was opened in more than one tab. Please sign in again.
        </span>
        <span className="mt-3 flex gap-2">
          <button type="button" onClick={() => signIn()} className={buttonClass()}>
            Sign in
          </button>
          <button type="button" onClick={() => setDismissed(true)} className={buttonClass('secondary')}>
            Dismiss
          </button>
        </span>
      </Alert>
    </div>
  )
}
