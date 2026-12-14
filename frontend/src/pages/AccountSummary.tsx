import { Link } from 'react-router'
import type { Me } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { roleLabel } from '../auth/roles.ts'
import Avatar from '../components/Avatar.tsx'
import Icon, { type IconName } from '../components/Icon.tsx'
import { LoadError, PageShell } from '../components/ui.tsx'
import { personName } from '../labels.ts'

interface Feature {
  icon: IconName
  title: string
  text: string
  // Set once the feature is built; the card then links to it.
  to?: string
}

const DONOR_FEATURES: Feature[] = [
  { icon: 'droplet', title: 'Donor profile', text: 'Your blood group, district and availability.', to: '/profile' },
  { icon: 'bell', title: 'Requests for you', text: 'Hospital requests near you that you can help with.', to: '/matches' },
  { icon: 'calendar', title: 'My donations', text: 'Your confirmed donations and when you can give next.', to: '/donations' },
]

const HOSPITAL_FEATURES: Feature[] = [
  { icon: 'hospital', title: 'My hospital', text: 'Your hospital’s details and district.', to: '/my-hospital' },
  { icon: 'clipboard', title: 'Blood requests', text: 'Post requests and see how many donors were matched.', to: '/requests' },
  { icon: 'users', title: 'Donor responses', text: 'Open a request to see who accepted and call them.', to: '/requests' },
]

const ADMIN_FEATURES: Feature[] = [
  { icon: 'hospital', title: 'Hospitals', text: 'Register hospitals and switch them on or off.', to: '/hospitals' },
  { icon: 'users', title: 'Staff accounts', text: 'Link staff accounts to their hospital.', to: '/hospitals' },
  { icon: 'activity', title: 'Platform activity', text: 'Requests, responses and donations across the platform.' },
]

function featuresFor(roles: string[]): Feature[] {
  if (roles.includes('platform_admin')) return ADMIN_FEATURES
  if (roles.includes('hospital_admin') || roles.includes('hospital_staff')) return HOSPITAL_FEATURES
  return DONOR_FEATURES
}

function LoadingState() {
  return (
    <PageShell>
      <div aria-busy="true" aria-label="Loading your account" className="animate-pulse">
        <div className="h-52 rounded-3xl bg-brand-100" />
        <div className="mt-8 grid gap-8 lg:grid-cols-[1fr_2fr]">
          <div className="h-64 rounded-3xl bg-white ring-1 ring-line" />
          <div className="h-64 rounded-3xl bg-white ring-1 ring-line" />
        </div>
      </div>
    </PageShell>
  )
}

function FeatureCard({ feature }: { feature: Feature }) {
  const body = (
    <>
      <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
        <Icon name={feature.icon} className="size-6" />
      </span>
      <h3 className="mt-5 font-bold">{feature.title}</h3>
      <p className="mt-1 text-sm text-muted">{feature.text}</p>
      {feature.to ? (
        <span className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-brand">
          Open
          <Icon name="arrowRight" className="size-4 transition group-hover:translate-x-0.5" />
        </span>
      ) : (
        <span className="mt-4 inline-block rounded-full bg-pending px-2.5 py-0.5 text-xs font-semibold text-ink">
          Coming soon
        </span>
      )}
    </>
  )
  const card = 'block h-full rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line'
  return feature.to ? (
    <Link to={feature.to} className={`group ${card} transition hover:-translate-y-0.5 hover:shadow-md hover:ring-brand-200`}>
      {body}
    </Link>
  ) : (
    <div className={card}>{body}</div>
  )
}

export default function AccountSummary() {
  const { state, reload } = useResource<Me>('/me')

  if (state.status === 'loading') return <LoadingState />
  if (state.status === 'error') {
    return (
      <PageShell>
        <LoadError error={state.error} onRetry={reload} what="your account" />
      </PageShell>
    )
  }

  const me = state.data
  const displayName = personName(me)
  const details = [
    { label: 'Name', value: displayName },
    { label: 'Email', value: me.email || 'Not provided' },
    { label: 'Role', value: roleLabel(me.roles) },
  ]

  return (
    <PageShell>
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-brand to-brand-dark p-8 text-white sm:p-12">
        <div aria-hidden="true" className="absolute -top-24 -right-10 size-80 rounded-full bg-white/10" />
        <div aria-hidden="true" className="absolute -bottom-28 right-64 size-56 rounded-full bg-white/5" />
        <div className="relative">
          <span className="inline-flex items-center gap-2 rounded-full bg-white/15 px-3 py-1 text-sm font-semibold">
            <Icon name="shieldCheck" className="size-4" />
            {roleLabel(me.roles)}
          </span>
          <h1 className="mt-4 text-3xl font-extrabold tracking-tight sm:text-4xl">
            Welcome back{me.givenName ? `, ${me.givenName}` : ''}
          </h1>
          <p className="mt-3 max-w-xl text-brand-100">
            Here is what you can do in BloodLink today. More tools for your role will appear
            here in the next releases.
          </p>
        </div>
      </section>

      <div className="mt-8 grid gap-8 lg:grid-cols-[1fr_2fr]">
        <section className="rounded-3xl bg-white p-8 shadow-sm ring-1 ring-line">
          <div className="flex items-center gap-4">
            <Avatar name={displayName} />
            <div>
              <h2 className="font-bold">Your account</h2>
              <p className="text-sm text-muted">Saved in BloodLink</p>
            </div>
          </div>
          <dl className="mt-6 divide-y divide-line">
            {details.map((row) => (
              <div key={row.label} className="flex justify-between gap-4 py-3 text-sm">
                <dt className="text-muted">{row.label}</dt>
                <dd className="text-right font-semibold break-all">{row.value}</dd>
              </div>
            ))}
          </dl>
        </section>

        <section>
          <h2 className="font-bold">Your tools</h2>
          <ul className="mt-4 grid gap-4 sm:grid-cols-3">
            {featuresFor(me.roles).map((feature) => (
              <li key={feature.title}>
                <FeatureCard feature={feature} />
              </li>
            ))}
          </ul>
        </section>
      </div>
    </PageShell>
  )
}
