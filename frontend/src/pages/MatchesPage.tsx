import { useState } from 'react'
import { Link } from 'react-router'
import { type ApiError, toApiError, useApi } from '../api/client.ts'
import type { DonorProfile, MatchedRequest, MatchStatus, RequestStatus } from '../api/types.ts'
import { type ResourceState, useResource } from '../api/useResource.ts'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { Alert, Card, LoadError, LoadingCards, PageHeader, PageShell } from '../components/ui.tsx'
import { formatDate, isoDate } from '../dates.ts'
import { MONTHS_BETWEEN_DONATIONS, nextDonationDate } from '../eligibility.ts'
import { bloodGroupLabel, districtLabel } from '../labels.ts'

const STATUS_STYLES: Record<MatchStatus, { label: string; className: string }> = {
  PENDING: { label: 'Waiting for your answer', className: 'bg-pending/25 text-ink' },
  ACCEPTED: { label: 'You accepted', className: 'bg-success/10 text-success' },
  DECLINED: { label: 'You declined', className: 'bg-quiet/10 text-quiet' },
  DONATED: { label: 'Donated', className: 'bg-success/10 text-success' },
}

const CLOSED_LABELS: Record<Exclude<RequestStatus, 'OPEN'>, string> = {
  FULFILLED: 'The hospital has all the blood it needed.',
  CANCELLED: 'The hospital cancelled this request.',
  EXPIRED: 'The needed-by date has passed.',
}

/** Donors: the hospital requests they were matched to, with only what they need to decide. */
export default function MatchesPage() {
  const { state, reload, setData } = useResource<MatchedRequest[]>('/donors/me/matches')
  const profile = useResource<DonorProfile>('/donors/me')

  const replace = (answered: MatchedRequest) => {
    if (state.status === 'ready') setData(state.data.map((match) => (match.id === answered.id ? answered : match)))
  }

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
            <NoMatches profile={profile.state} />
          ) : (
            <ul className="space-y-4">
              {state.data.map((match) => (
                <li key={match.id}>
                  <MatchCard match={match} onAnswered={replace} />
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
              You are matched to a request when your blood group can help, your profile’s district is the hospital’s district, you
              are available, and you are eligible to give by age and time since your last donation.
            </p>
            <p className="mt-4 border-t border-line pt-4 text-sm text-muted">
              Hospitals don’t see who was matched. They only learn your name and phone number if you accept, so they
              can call you to arrange the donation.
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

/** Explains why no requests are reaching the donor, when the profile shows a reason. */
function NoMatches({ profile }: { profile: ResourceState<DonorProfile> }) {
  const [today] = useState(() => isoDate(new Date()))
  let title = 'No requests for you yet'
  let text =
    'When a hospital in your district needs blood you can give, the request appears here. Keep your profile up to date and your availability switched on.'
  let action = 'Check my profile'

  if (profile.status === 'error' && profile.error.status === 404) {
    title = 'Create your donor profile first'
    text = 'Hospitals are matched with donors by blood group and district, so add yours to start receiving requests.'
    action = 'Create my profile'
  } else if (profile.status === 'ready') {
    const last = profile.data.lastDonationDate
    const next = last ? nextDonationDate(last) : null
    if (next && isoDate(next) > today) {
      title = `You can be matched again from ${formatDate(next)}`
      text = `Donors wait ${MONTHS_BETWEEN_DONATIONS} months between donations. Requests will start appearing here from that date.`
    } else if (!profile.data.available) {
      title = 'Your availability is switched off'
      text = 'Switch it on in your profile and you’ll be matched to requests in your district.'
      action = 'Switch it on'
    }
  }

  return (
    <Card className="text-center">
      <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
        <Icon name="bell" className="size-7" />
      </span>
      <h2 className="mt-5 text-xl font-extrabold">{title}</h2>
      <p className="mx-auto mt-2 max-w-md text-muted">{text}</p>
      <Link to="/profile" className={`${buttonClass('secondary')} mt-6`}>
        {action}
        <Icon name="arrowRight" className="size-4" />
      </Link>
    </Card>
  )
}

function MatchCard({ match, onAnswered }: { match: MatchedRequest; onAnswered: (match: MatchedRequest) => void }) {
  const { post } = useApi()
  const [sending, setSending] = useState<'accept' | 'decline' | null>(null)
  const [error, setError] = useState<ApiError | null>(null)
  const status = STATUS_STYLES[match.status]
  const closed = match.requestStatus !== 'OPEN'
  const canAnswer = match.status === 'PENDING' && !closed

  const answer = async (action: 'accept' | 'decline') => {
    setSending(action)
    setError(null)
    try {
      onAnswered(await post<MatchedRequest>(`/donors/me/matches/${match.id}/${action}`))
    } catch (caught) {
      setError(toApiError(caught))
    }
    setSending(null)
  }

  return (
    <article
      className={`flex gap-5 rounded-3xl bg-white p-6 shadow-sm ring-1 ${canAnswer ? 'ring-brand-200' : 'ring-line'}`}
    >
      <span
        className={`flex size-16 shrink-0 items-center justify-center rounded-2xl text-2xl font-extrabold ring-1 ${
          closed ? 'bg-quiet/5 text-quiet ring-line' : 'bg-brand-50 text-brand ring-brand-200'
        }`}
      >
        {bloodGroupLabel(match.bloodGroup)}
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <h3 className="font-bold">{match.hospitalName}</h3>
          {match.urgency === 'URGENT' && !closed && (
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

        {error && (
          <div className="mt-4">
            <Alert tone="error">{error.message}</Alert>
          </div>
        )}

        {canAnswer ? (
          <div className="mt-5 border-t border-line pt-5">
            <p className="text-sm text-muted">
              Accepting shares your name and phone number with {match.hospitalName} so they can call you.
            </p>
            <div className="mt-3 flex flex-wrap gap-3">
              <button type="button" disabled={sending !== null} onClick={() => answer('accept')} className={buttonClass()}>
                <Icon name="check" className="size-4" />
                {sending === 'accept' ? 'Accepting…' : 'Accept'}
              </button>
              <button
                type="button"
                disabled={sending !== null}
                onClick={() => answer('decline')}
                className={buttonClass('secondary')}
              >
                {sending === 'decline' ? 'Declining…' : 'Decline'}
              </button>
            </div>
          </div>
        ) : (
          <div className="mt-4 flex flex-wrap items-center gap-3">
            {closed && match.status === 'PENDING' ? (
              <span className="rounded-full bg-quiet/10 px-2.5 py-0.5 text-xs font-semibold text-quiet">Closed</span>
            ) : (
              <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${status.className}`}>
                {status.label}
              </span>
            )}
            <span className="text-sm text-muted">{statusNote(match)}</span>
          </div>
        )}
      </div>
    </article>
  )
}

function statusNote(match: MatchedRequest): string {
  if (match.status === 'DONATED') return 'Thank you for giving blood.'
  if (match.requestStatus !== 'OPEN') return CLOSED_LABELS[match.requestStatus]
  if (match.status === 'ACCEPTED') return 'The hospital can now see your name and phone number and will contact you.'
  return `Matched ${formatDate(new Date(match.matchedAt))}`
}
