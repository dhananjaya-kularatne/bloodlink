import { type ReactNode, useEffect, useState } from 'react'
import { useThunderID } from '@thunderid/react'
import type { ApiError } from '../api/client.ts'
import Icon, { type IconName } from './Icon.tsx'
import { buttonClass } from './styles.ts'

// Shared building blocks for the signed-in pages, so they all look the same.

export function PageShell({ children }: { children: ReactNode }) {
  return (
    <div className="bg-brand-50/60">
      <div className="mx-auto max-w-7xl px-6 py-10">{children}</div>
    </div>
  )
}

export function PageHeader(props: { eyebrow: string; title: string; text: string; action?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-end justify-between gap-6">
      <div className="max-w-2xl">
        <p className="text-sm font-semibold tracking-wide text-brand uppercase">{props.eyebrow}</p>
        <h1 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">{props.title}</h1>
        <p className="mt-3 text-muted">{props.text}</p>
      </div>
      {props.action}
    </div>
  )
}

export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line sm:p-8 ${className}`}>{children}</section>
}

export function Field(props: { label: string; htmlFor: string; error?: string; hint?: string; children: ReactNode }) {
  return (
    <div>
      <label htmlFor={props.htmlFor} className="block text-sm font-semibold">
        {props.label}
      </label>
      <div className="mt-1.5">{props.children}</div>
      {props.error ? (
        <p id={`${props.htmlFor}-error`} className="mt-1.5 text-sm font-medium text-error">
          {props.error}
        </p>
      ) : (
        props.hint && <p className="mt-1.5 text-sm text-muted">{props.hint}</p>
      )}
    </div>
  )
}

const ALERT_STYLES = {
  error: { box: 'bg-error/5 text-error ring-error/20', icon: 'alertCircle' as IconName },
  success: { box: 'bg-success/5 text-success ring-success/20', icon: 'check' as IconName },
  warning: { box: 'bg-pending/15 text-ink ring-pending/40', icon: 'alertCircle' as IconName },
}

export function Alert({ tone, children }: { tone: keyof typeof ALERT_STYLES; children: ReactNode }) {
  const style = ALERT_STYLES[tone]
  return (
    <div role={tone === 'error' ? 'alert' : 'status'} className={`flex gap-3 rounded-xl p-4 text-sm font-medium ring-1 ${style.box}`}>
      <Icon name={style.icon} className="mt-px size-5 shrink-0" />
      <div>{children}</div>
    </div>
  )
}

export function StatusBadge({ active, on = 'Active', off = 'Deactivated' }: { active: boolean; on?: string; off?: string }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
        active ? 'bg-success/10 text-success' : 'bg-quiet/10 text-quiet'
      }`}
    >
      <span className={`size-1.5 rounded-full ${active ? 'bg-success' : 'bg-quiet'}`} />
      {active ? on : off}
    </span>
  )
}

export function LoadingCards({ label }: { label: string }) {
  return (
    <>
      <SlowLoadNotice />
      <div aria-busy="true" aria-label={label} className="mt-8 grid animate-pulse gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="h-80 rounded-3xl bg-white ring-1 ring-line" />
        <div className="h-80 rounded-3xl bg-white ring-1 ring-line" />
      </div>
    </>
  )
}

/** After 3 seconds of loading, explains the wait: the API sleeps when idle and takes a while to wake. */
export function SlowLoadNotice({ className = 'mt-8' }: { className?: string }) {
  const [slow, setSlow] = useState(false)
  useEffect(() => {
    const timer = setTimeout(() => setSlow(true), 3000)
    return () => clearTimeout(timer)
  }, [])
  if (!slow) return null
  return (
    <div role="status" className={className}>
      <Alert tone="warning">BloodLink is starting up. This can take up to a minute.</Alert>
    </div>
  )
}

/** A full-width message card, used for errors and "nothing here yet" states. */
export function MessagePanel(props: { icon: IconName; title: string; children: ReactNode; action?: ReactNode }) {
  return (
    <section className="mx-auto mt-8 max-w-xl rounded-3xl bg-white p-10 text-center shadow-sm ring-1 ring-line">
      <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
        <Icon name={props.icon} className="size-7" />
      </span>
      <h2 className="mt-5 text-xl font-extrabold">{props.title}</h2>
      <div className="mt-2 text-muted">{props.children}</div>
      {props.action && <div className="mt-6">{props.action}</div>}
    </section>
  )
}

/** Explains a failed load, with sign-in again for an expired session and retry otherwise. */
export function LoadError({ error, onRetry, what }: { error: ApiError; onRetry: () => void; what: string }) {
  const { signIn } = useThunderID()
  const expired = error.status === 401
  const message = expired
    ? 'Your session has expired. Please sign in again.'
    : error.status === 0
      ? 'We could not reach the BloodLink server. Please try again in a moment.'
      : error.message
  return (
    <MessagePanel
      icon="activity"
      title={`We could not load ${what}`}
      action={
        <button type="button" onClick={expired ? () => signIn() : onRetry} className={buttonClass()}>
          {expired ? 'Sign in again' : 'Try again'}
        </button>
      }
    >
      {message}
    </MessagePanel>
  )
}
