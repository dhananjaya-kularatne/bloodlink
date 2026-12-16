import { type RefObject, useEffect } from 'react'

/** After a failed submit, brings the first field error into view so the button never seems to do nothing. */
export function useScrollToFirstError(formRef: RefObject<HTMLFormElement | null>, error: unknown) {
  useEffect(() => {
    if (!error) return
    const first = formRef.current?.querySelector('[id$="-error"], [role="alert"]')
    first?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }, [formRef, error])
}
