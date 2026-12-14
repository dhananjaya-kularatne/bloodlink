import { useProfile } from '../auth/useProfile.ts'
import { roleLabel } from '../auth/roles.ts'
import Avatar from '../components/Avatar.tsx'
import Icon, { type IconName } from '../components/Icon.tsx'

interface Feature {
  icon: IconName
  title: string
  text: string
}

const DONOR_FEATURES: Feature[] = [
  { icon: 'droplet', title: 'Donor profile', text: 'Your blood group, district and availability.' },
  { icon: 'bell', title: 'Requests near you', text: 'Requests you can help with, to accept or decline.' },
  { icon: 'calendar', title: 'Donation history', text: 'Your confirmed donations and when you can give next.' },
]

const HOSPITAL_FEATURES: Feature[] = [
  { icon: 'clipboard', title: 'Blood requests', text: 'Post requests and follow them until they are fulfilled.' },
  { icon: 'users', title: 'Donor responses', text: 'See who accepted and contact them directly.' },
  { icon: 'heartPulse', title: 'Confirm donations', text: 'Record donations to keep donor records accurate.' },
]

const ADMIN_FEATURES: Feature[] = [
  { icon: 'hospital', title: 'Hospitals', text: 'Register hospitals and their districts.' },
  { icon: 'users', title: 'Staff accounts', text: 'Link staff accounts to their hospital.' },
  { icon: 'activity', title: 'Platform activity', text: 'Requests, responses and donations across the platform.' },
]

function featuresFor(roles: string[]): Feature[] {
  if (roles.includes('platform_admin')) return ADMIN_FEATURES
  if (roles.includes('hospital_admin') || roles.includes('hospital_staff')) return HOSPITAL_FEATURES
  return DONOR_FEATURES
}

export default function AccountSummary() {
  const profile = useProfile()

  if (!profile) return null

  const details = [
    { label: 'Name', value: profile.displayName },
    { label: 'Email', value: profile.email || 'Not provided' },
    { label: 'Role', value: roleLabel(profile.roles) },
  ]

  return (
    <div className="bg-brand-50/60">
      <div className="mx-auto max-w-7xl px-6 py-10">
        <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-brand to-brand-dark p-8 text-white sm:p-12">
          <div aria-hidden="true" className="absolute -top-24 -right-10 size-80 rounded-full bg-white/10" />
          <div aria-hidden="true" className="absolute -bottom-28 right-64 size-56 rounded-full bg-white/5" />
          <div className="relative">
            <span className="inline-flex items-center gap-2 rounded-full bg-white/15 px-3 py-1 text-sm font-semibold">
              <Icon name="shieldCheck" className="size-4" />
              {roleLabel(profile.roles)}
            </span>
            <h1 className="mt-4 text-3xl font-extrabold tracking-tight sm:text-4xl">
              Welcome back{profile.givenName ? `, ${profile.givenName}` : ''}
            </h1>
            <p className="mt-3 max-w-xl text-brand-100">
              You are signed in to BloodLink. The tools for your role are being built and will
              appear here in the next releases.
            </p>
          </div>
        </section>

        <div className="mt-8 grid gap-8 lg:grid-cols-[1fr_2fr]">
          <section className="rounded-3xl bg-white p-8 shadow-sm ring-1 ring-line">
            <div className="flex items-center gap-4">
              <Avatar name={profile.displayName} />
              <div>
                <h2 className="font-bold">Your account</h2>
                <p className="text-sm text-muted">From your BloodLink sign-in</p>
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
            <h2 className="font-bold">Coming to your dashboard</h2>
            <ul className="mt-4 grid gap-4 sm:grid-cols-3">
              {featuresFor(profile.roles).map((feature) => (
                <li key={feature.title} className="rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line">
                  <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
                    <Icon name={feature.icon} className="size-6" />
                  </span>
                  <h3 className="mt-5 font-bold">{feature.title}</h3>
                  <p className="mt-1 text-sm text-muted">{feature.text}</p>
                  <span className="mt-4 inline-block rounded-full bg-pending px-2.5 py-0.5 text-xs font-semibold text-ink">
                    Coming soon
                  </span>
                </li>
              ))}
            </ul>
          </section>
        </div>
      </div>
    </div>
  )
}
