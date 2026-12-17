import { useEffect, useState } from 'react'
import { useThunderID } from '@thunderid/react'

export interface Profile {
  givenName: string
  familyName: string
  email: string
  displayName: string
  roles: string[]
}

/** The roles claim may arrive as a list or as one space- or comma-separated string. */
function readRoles(value: unknown): string[] {
  if (Array.isArray(value)) return value.map(String)
  if (typeof value === 'string') return value.split(/[\s,]+/).filter(Boolean)
  return []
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
        const givenName = String(claims.given_name ?? '').trim()
        const familyName = String(claims.family_name ?? '').trim()
        const email = String(claims.email ?? '').trim()
        // Never the email: with no name, the username is the next best label.
        const username = String(claims.username ?? claims.preferred_username ?? '').trim()
        const displayName = `${givenName} ${familyName}`.trim() || username
        const roles = readRoles(claims.roles)
        setProfile({ givenName, familyName, email, displayName, roles })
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
