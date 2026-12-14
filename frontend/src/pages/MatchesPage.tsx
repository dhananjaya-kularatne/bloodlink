import { Link } from 'react-router'
import type { MatchedRequest, MatchStatus } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { Card, LoadError, LoadingCards, PageHeader, PageShell } from '../components/ui.tsx'
import { formatDate } from '../dates.ts'
import { bloodGroupLabel, districtLabel } from '../labels.ts'

const STATUS_STYLES: Record<MatchStatus, { label: string; className: string }> = {
  PENDING: { label: 'Waiting for your answer', className: 'bg-pending/25 text-ink' },
  ACCEPTED: { label: 'You accepted', className: 'bg-success/10 text-success' },
  DECLINED: { label: 'You declined', className: 'bg-quiet/10 text-quiet' },
  DONATED: { label: 'Donated', className: 'bg-success/10 text-success' },
}

/** Donors: the hospital requests they were matched to, with only what they need to decide. */
export default function MatchesPage() {
  const { state, reload } = useResource<MatchedRequest[]>('/donors/me/matches')

  return (
    <PageShell>
      <PageHeader
        eyebrow="Donor"
        title="Requests for you"
        text="Hospitals in your district that need blood you can give. Your name and phone number stay private until you accept a request."
      />

      {state.status === 'loading' && <LoadingCards label="Loading your requests" />}
      {state.status === 'error' && <LoadError error={state.error} onRetry={reload} what="your requests" />}

      {state.status === 'ready' && (
        <div className="mt-8 grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
          {state.data.length === 0 ? (
            <Card className="text-center">
              <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
                <Icon name="bell" className="size-7" />
              </span>
              <h2 className="mt-5 text-xl font-extrabold">No requests for you yet</h2>
              <p className="mx-auto mt-2 max-w-md text-muted">
                When a hospital in your district needs blood you can give, the request appears here. Keep your
                profile up to date and your availability switched on.
              </p>
              <Link to="/profile" className={`${buttonClass('secondary')} mt-6`}>
                Check my profile
                <Icon name="arrowRight" className="size-4" />
              </Link>
            </Card>
          ) : (
            <ul className="space-y-4">
              {state.data.map((match) => (
                <li key={match.id}>
                  <MatchCard match={match} />
                </li>
              ))}
            </ul>
          )}

          <Card>
            <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
              <Icon name="shieldCheck" className="size-6" />
            </span>
            <h2 className="mt-5 font-bold">How matching works</h2>
            <p className="mt-2 text-sm text-muted">
              You are matched to a request when your blood group can help, you live in the hospital’s district, you
              are available, and you are eligible to give by age and time since your last donation.
            </p>
            <p className="mt-4 border-t border-line pt-4 text-sm text-muted">
              Hospitals don’t see who was matched. They only learn your name and phone number if you accept.
            </p>
            <Link to="/profile" className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-brand">
              Update my profile
              <Icon name="arrowRight" className="size-4" />
            </Link>
          </Card>
        </div>
      )}
    </PageShell>
  )
}

function MatchCard({ match }: { match: MatchedRequest }) {
  const status = STATUS_STYLES[match.status]
  return (
    <article className="flex gap-5 rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line">
      <span className="flex size-16 shrink-0 items-center justify-center rounded-2xl bg-brand-50 text-2xl font-extrabold text-brand ring-1 ring-brand-200">
        {bloodGroupLabel(match.bloodGroup)}
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <h3 className="font-bold">{match.hospitalName}</h3>
          {match.urgency === 'URGENT' && (
            <span className="rounded-full bg-urgent px-2.5 py-0.5 text-xs font-semibold text-white">Urgent</span>
          )}
        </div>
        <p className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-muted">
          <span className="flex items-center gap-1.5">
            <Icon name="mapPin" className="size-4" />
            {districtLabel(match.district)}
          </span>
          <span className="flex items-center gap-1.5">
            <Icon name="calendar" className="size-4" />
            Needed by {formatDate(match.neededBy)}
          </span>
        </p>
        <p className="mt-3 text-sm">
          Needs <span className="font-semibold">{bloodGroupLabel(match.bloodGroup)}</span> blood, and yours is a match.
        </p>
        <div className="mt-4 flex flex-wrap items-center gap-3">
          <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${status.className}`}>{status.label}</span>
          <span className="text-sm text-muted">Matched {formatDate(new Date(match.matchedAt))}</span>
        </div>
      </div>
    </article>
  )
}
