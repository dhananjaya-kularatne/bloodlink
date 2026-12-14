import { useEffect, useState } from 'react'
import { ApiError, useApiGet } from './client.ts'

/** The signed-in user as stored by the backend (GET /api/v1/me). */
export interface Me {
  id: string
  email: string | null
  givenName: string | null
  familyName: string | null
  roles: string[]
}

type MeState =
  | { status: 'loading' }
  | { status: 'ready'; me: Me }
  | { status: 'error'; error: ApiError }

/** Loads the signed-in user from the backend, which also saves them on first sign-in. */
export function useMe() {
  const get = useApiGet()
  const [state, setState] = useState<MeState>({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let cancelled = false
    get<Me>('/me')
      .then((me) => !cancelled && setState({ status: 'ready', me }))
      .catch((error: unknown) => {
        if (cancelled) return
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error))
        setState({ status: 'error', error: apiError })
      })
    return () => {
      cancelled = true
    }
  }, [get, attempt])

  const retry = () => {
    setState({ status: 'loading' })
    setAttempt((n) => n + 1)
  }

  return { ...state, retry }
}
