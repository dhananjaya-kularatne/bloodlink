import { useEffect, useState } from 'react'
import { useThunderID } from '@thunderid/react'

export interface Profile {
  givenName: string
  familyName: string
  email: string
  displayName: string
}

/** Reads the signed-in user's name and email from the ID token. */
export function useProfile(): Profile | null {
  const { isSignedIn, getDecodedIdToken } = useThunderID()
  const [profile, setProfile] = useState<Profile | null>(null)

  useEffect(() => {
    if (!isSignedIn) return
    let cancelled = false
    getDecodedIdToken()
      .then((token) => {
        if (cancelled) return
        const claims = token as Record<string, unknown>
        const givenName = String(claims.given_name ?? '')
        const familyName = String(claims.family_name ?? '')
        const email = String(claims.email ?? '')
        const displayName = `${givenName} ${familyName}`.trim() || email
        setProfile({ givenName, familyName, email, displayName })
      })
      .catch(() => {
        if (!cancelled) setProfile(null)
      })
    return () => {
      cancelled = true
    }
  }, [isSignedIn, getDecodedIdToken])

  // After sign-out the old profile is still in state, so hide it here.
  return isSignedIn ? profile : null
}
