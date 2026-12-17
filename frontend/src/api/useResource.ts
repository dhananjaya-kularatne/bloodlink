import { useEffect, useState } from 'react'
import { type ApiError, toApiError, useApi } from './client.ts'

export type ResourceState<T> =
  | { status: 'loading' }
  | { status: 'ready'; data: T }
  | { status: 'error'; error: ApiError }

/** Loads one API resource, with a way to reload it or replace it after a change. A null path loads nothing. */
export function useResource<T>(path: string | null) {
  const { get } = useApi()
  const [state, setState] = useState<ResourceState<T>>({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    if (path === null) return
    let cancelled = false
    get<T>(path)
      .then((data) => !cancelled && setState({ status: 'ready', data }))
      .catch((error: unknown) => !cancelled && setState({ status: 'error', error: toApiError(error) }))
    return () => {
      cancelled = true
    }
  }, [get, path, attempt])

  const reload = () => {
    setState({ status: 'loading' })
    setAttempt((n) => n + 1)
  }
  const setData = (data: T) => setState({ status: 'ready', data })

  return { state, reload, setData }
}
