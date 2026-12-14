import { useCallback } from 'react'
import { useThunderID } from '@thunderid/react'
import { config } from '../config.ts'

/** An error from the BloodLink API; status 0 means the server could not be reached. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

/** Returns a GET helper that sends the signed-in user's access token. */
export function useApiGet() {
  const { getAccessToken } = useThunderID()

  return useCallback(
    async <T>(path: string): Promise<T> => {
      const token = await getAccessToken()
      let response: Response
      try {
        response = await fetch(`${config.apiBaseUrl}${path}`, {
          headers: { Authorization: `Bearer ${token}`, Accept: 'application/json' },
        })
      } catch {
        throw new ApiError(0, 'Could not reach the BloodLink server.')
      }
      if (!response.ok) {
        // Error bodies are ProblemDetail JSON with a readable "detail".
        const problem = await response.json().catch(() => null)
        throw new ApiError(response.status, problem?.detail ?? `Request failed (${response.status}).`)
      }
      return (await response.json()) as T
    },
    [getAccessToken],
  )
}
