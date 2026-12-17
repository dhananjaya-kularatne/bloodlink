import { useMemo } from 'react'
import { useThunderID } from '@thunderid/react'
import { config } from '../config.ts'

/** An error from the BloodLink API; status 0 means the server could not be reached. */
export class ApiError extends Error {
  readonly status: number
  // Field name to message, sent when a form fails validation.
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

/** Drops one field's message once the user edits that field, and the whole error once none are left. */
export function clearFieldError(error: ApiError | null, field: string): ApiError | null {
  if (!error?.fieldErrors[field]) return error
  const rest = Object.fromEntries(Object.entries(error.fieldErrors).filter(([name]) => name !== field))
  // Otherwise the form's general banner ("Some fields are missing or invalid.") would show on its own.
  if (Object.keys(rest).length === 0) return null
  return new ApiError(error.status, error.message, rest)
}

// Anything that is not an API error is a bug, so show a plain message instead of its details.
export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error
  console.error(error)
  return new ApiError(-1, 'Something went wrong. Please try again.')
}

/** Returns helpers that call the API with the signed-in user's access token. */
export function useApi() {
  const { getAccessToken } = useThunderID()

  return useMemo(() => {
    async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
      const token = await getAccessToken()
      const headers: Record<string, string> = { Authorization: `Bearer ${token}`, Accept: 'application/json' }
      if (body !== undefined) headers['Content-Type'] = 'application/json'
      let response: Response
      try {
        response = await fetch(`${config.apiBaseUrl}${path}`, {
          method,
          headers,
          body: body === undefined ? undefined : JSON.stringify(body),
        })
      } catch {
        throw new ApiError(0, 'Could not reach the BloodLink server.')
      }
      if (!response.ok) {
        // Error bodies are ProblemDetail JSON with a readable "detail".
        const problem = await response.json().catch(() => null)
        throw new ApiError(
          response.status,
          problem?.detail ?? `Request failed (${response.status}).`,
          problem?.errors ?? {},
        )
      }
      return response.status === 204 ? (undefined as T) : ((await response.json()) as T)
    }

    return {
      get: <T>(path: string) => request<T>('GET', path),
      post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
      put: <T>(path: string, body: unknown) => request<T>('PUT', path, body),
      remove: (path: string) => request<void>('DELETE', path),
    }
  }, [getAccessToken])
}
