import { useState } from 'react'
import { Link } from 'react-router'
import type { Donation, DonorProfile } from '../api/types.ts'
import { type ResourceState, useResource } from '../api/useResource.ts'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { Card, LoadError, LoadingCards, PageHeader, PageShell } from '../components/ui.tsx'
import { formatDate, isoDate, parseDate } from '../dates.ts'
import { districtLabel } from '../labels.ts'

const MONTHS_BETWEEN_DONATIONS = 4

// The first day the gap has passed, by the server's rule: 31 October gives 1 March, not 3 March.
function nextDonationDate(last: string): Date {
  const date = parseDate(last)
  const next = new Date(date.getFullYear(), date.getMonth() + MONTHS_BETWEEN_DONATIONS, date.getDate())
  return next.getDate() === date.getDate() ? next : new Date(next.getFullYear(), next.getMonth(), 1)
}

/** Donors: the donations hospitals confirmed, and when they can give again. */
export default function DonationsPage() {
  const donations = useResource<Donation[]>('/donors/me/donations')
  const profile = useResource<DonorProfile>('/donors/me')

  return (
    <PageShell>
      <PageHeader
        eyebrow="Donor"
        title="My donations"
        text="Every donation a hospital has confirmed through BloodLink. Thank you for each one."
      />

      {donations.state.status === 'loading' && <LoadingCards label="Loading your donations" />}
      {donations.state.status === 'error' && (
        <LoadError error={donations.state.error} onRetry={donations.reload} what="your donations" />
      )}

      {donations.state.status === 'ready' && (
        <div className="mt-8 grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
          {donations.state.data.length === 0 ? (
            <Card className="text-center">
              <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
                <Icon name="heartPulse" className="size-7" />
              </span>
              <h2 className="mt-5 text-xl font-extrabold">No donations yet</h2>
              <p className="mx-auto mt-2 max-w-md text-muted">
                When you accept a request and give blood, the hospital confirms it and it appears here.
              </p>
              <Link to="/matches" className={`${buttonClass('secondary')} mt-6`}>
                See requests for you
                <Icon name="arrowRight" className="size-4" />
              </Link>
            </Card>
          ) : (
            <section>
              <p className="text-sm font-semibold text-muted">
                {donations.state.data.length === 1
                  ? '1 confirmed donation'
                  : `${donations.state.data.length} confirmed donations`}
              </p>
              <ol className="mt-4 space-y-3">
                {donations.state.data.map((donation) => (
                  <li key={donation.id} className="flex items-center gap-4 rounded-3xl bg-white p-5 shadow-sm ring-1 ring-line">
                    <span className="flex size-12 shrink-0 items-center justify-center rounded-2xl bg-brand-50 text-brand ring-1 ring-brand-200">
                      <Icon name="droplet" className="size-6" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <h3 className="font-bold">{donation.hospitalName}</h3>
                      <p className="mt-0.5 flex items-center gap-1.5 text-sm text-muted">
                        <Icon name="mapPin" className="size-4" />
                        {districtLabel(donation.district)}
                      </p>
                    </div>
                    <span className="text-right text-sm font-semibold">{formatDate(donation.donatedOn)}</span>
                  </li>
                ))}
              </ol>
            </section>
          )}

          <NextDonationCard state={profile.state} />
        </div>
      )}
    </PageShell>
  )
}

function NextDonationCard({ state }: { state: ResourceState<DonorProfile> }) {
  const [today] = useState(() => isoDate(new Date()))
  if (state.status === 'loading') return <div aria-busy="true" className="h-56 animate-pulse rounded-3xl bg-white ring-1 ring-line" />

  let title = 'Create your donor profile'
  let text = 'Add your blood group and district so hospitals near you can find you.'
  if (state.status === 'ready') {
    const last = state.data.lastDonationDate
    const next = last ? nextDonationDate(last) : null
    if (next && isoDate(next) > today) {
      title = `From ${formatDate(next)}`
      text = `Donors wait ${MONTHS_BETWEEN_DONATIONS} months between donations. You’ll be matched to requests again from this date.`
    } else {
      title = 'You can give now'
      text = state.data.available
        ? 'You’re available, so you’ll be matched to new requests in your district.'
        : 'Switch on your availability to be matched to requests in your district.'
    }
  } else if (state.error.status !== 404) {
    title = 'Couldn’t check'
    text = state.error.message
  }

  return (
    <Card>
      <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
        <Icon name="calendar" className="size-6" />
      </span>
      <p className="mt-5 text-sm font-semibold text-muted">When you can give next</p>
      <h2 className="mt-1 text-xl font-extrabold">{title}</h2>
      <p className="mt-2 text-sm text-muted">{text}</p>
      <Link to="/profile" className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-brand">
        {state.status === 'ready' ? 'Update my profile' : 'Go to my profile'}
        <Icon name="arrowRight" className="size-4" />
      </Link>
    </Card>
  )
}
