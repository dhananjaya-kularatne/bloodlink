import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { type ApiError, toApiError, useApi } from '../api/client.ts'
import type { BloodRequest, DonorMatch, Hospital, MatchStatus } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { useProfile } from '../auth/useProfile.ts'
import Avatar from '../components/Avatar.tsx'
import Icon from '../components/Icon.tsx'
import { buttonClass } from '../components/styles.ts'
import { Alert, Card, LoadError, LoadingCards, MessagePanel, PageShell } from '../components/ui.tsx'
import { formatDate } from '../dates.ts'
import { bloodGroupLabel } from '../labels.ts'
import { formatPhone, matchedText, REQUEST_STATUS_STYLES, requestTitle } from '../requests.ts'

const MATCH_STYLES: Record<MatchStatus, { label: string; className: string }> = {
  PENDING: { label: 'Waiting for an answer', className: 'bg-pending/25 text-ink' },
  ACCEPTED: { label: 'Accepted', className: 'bg-success/10 text-success' },
  DECLINED: { label: 'Declined', className: 'bg-quiet/10 text-quiet' },
  DONATED: { label: 'Donated', className: 'bg-success/10 text-success' },
}

// A pending donor on a closed request will never answer.
const NO_ANSWER = { label: 'No answer', className: 'bg-quiet/10 text-quiet' }

function matchStyle(donor: DonorMatch, request: BloodRequest) {
  return donor.status === 'PENDING' && request.status !== 'OPEN' ? NO_ANSWER : MATCH_STYLES[donor.status]
}

// Donors who said yes come first, then those still deciding.
const ORDER: MatchStatus[] = ['ACCEPTED', 'DONATED', 'PENDING', 'DECLINED']

/** Hospital admins and staff: one request, the donors matched to it, and what happened. */
export default function RequestDetailPage() {
  const { id } = useParams()
  const request = useResource<BloodRequest>(`/requests/${id}`)
  const donors = useResource<DonorMatch[]>(`/requests/${id}/matches`)

  const replaceDonor = (changed: DonorMatch) => {
    if (donors.state.status === 'ready') {
      donors.setData(donors.state.data.map((donor) => (donor.id === changed.id ? changed : donor)))
    }
  }

  return (
    <PageShell>
      <Link to="/requests" className="inline-flex items-center gap-1.5 text-sm font-semibold text-brand">
        <Icon name="arrowRight" className="size-4 rotate-180" />
        All requests
      </Link>

      {request.state.status === 'loading' && <LoadingCards label="Loading the request" />}
      {request.state.status === 'error' &&
        (request.state.error.status === 404 ? (
          <MessagePanel
            icon="clipboard"
            title="Request not found"
            action={<Link to="/requests" className={buttonClass()}>Back to requests</Link>}
          >
            It may have been posted by another hospital, or the link is wrong.
          </MessagePanel>
        ) : (
          <LoadError error={request.state.error} onRetry={request.reload} what="this request" />
        ))}

      {request.state.status === 'ready' && (
        <>
          <RequestSummary request={request.state.data} onChanged={request.setData} />
          <div className="mt-8 grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
            <section>
              <h2 className="text-xl font-extrabold">Matched donors</h2>
              {donors.state.status === 'loading' && (
                <div aria-busy="true" className="mt-4 h-40 animate-pulse rounded-3xl bg-white ring-1 ring-line" />
              )}
              {donors.state.status === 'error' && (
                <LoadError error={donors.state.error} onRetry={donors.reload} what="the matched donors" />
              )}
              {donors.state.status === 'ready' && (
                <DonorList
                  request={request.state.data}
                  donors={donors.state.data}
                  onChanged={replaceDonor}
                />
              )}
            </section>

            <Card>
              <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
                <Icon name="shieldCheck" className="size-6" />
              </span>
              <h2 className="mt-5 font-bold">Donor privacy</h2>
              <p className="mt-2 text-sm text-muted">
                A donor’s name and phone number are shown only after they accept. Until then, donors are listed by
                number.
              </p>
              <p className="mt-4 border-t border-line pt-4 text-sm text-muted">
                Contact accepted donors to arrange a time. After a donation, mark the donor as donated. BloodLink
                then pauses their matching for 4 months.
              </p>
            </Card>
          </div>
        </>
      )}
    </PageShell>
  )
}

function RequestSummary({ request, onChanged }: { request: BloodRequest; onChanged: (request: BloodRequest) => void }) {
  const { post } = useApi()
  const isAdmin = useProfile()?.roles.includes('hospital_admin') ?? false
  const { state: hospital } = useResource<Hospital>('/hospitals/mine')
  // A deactivated hospital can still record donations, but can't close requests.
  const deactivated = hospital.status === 'ready' && !hospital.data.active
  const [confirming, setConfirming] = useState<'fulfil' | 'cancel' | null>(null)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const status = REQUEST_STATUS_STYLES[request.status]

  const close = async (action: 'fulfil' | 'cancel') => {
    setSending(true)
    setError(null)
    try {
      onChanged(await post<BloodRequest>(`/requests/${request.id}/${action}`))
      setConfirming(null)
    } catch (caught) {
      setError(toApiError(caught))
    }
    setSending(false)
  }

  return (
    <section className="mt-6 rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line sm:p-8">
      <div className="flex flex-wrap items-start gap-6">
        <span className="flex size-20 shrink-0 items-center justify-center rounded-2xl bg-brand-50 text-3xl font-extrabold text-brand ring-1 ring-brand-200">
          {bloodGroupLabel(request.bloodGroup)}
        </span>
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-extrabold tracking-tight sm:text-3xl">{requestTitle(request)}</h1>
            {request.urgency === 'URGENT' && (
              <span className="rounded-full bg-urgent px-2.5 py-0.5 text-xs font-semibold text-white">Urgent</span>
            )}
            <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${status.className}`}>{status.label}</span>
          </div>
          <p className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-muted">
            <span className="flex items-center gap-1.5">
              <Icon name="calendar" className="size-4" />
              Needed by {formatDate(request.neededBy)}
            </span>
            <span className="flex items-center gap-1.5">
              <Icon name="users" className="size-4" />
              {matchedText(request.matchedDonors, deactivated && request.status === 'OPEN')}
            </span>
            <span>Posted {formatDate(new Date(request.createdAt))}</span>
          </p>
          {request.notes && <p className="mt-3 text-sm break-words">{request.notes}</p>}
        </div>

        {request.status === 'OPEN' && deactivated && (
          <p className="w-full text-sm text-muted sm:w-auto sm:max-w-xs">
            Your hospital is deactivated, so this request can’t be closed. You can still record donations.
          </p>
        )}
        {request.status === 'OPEN' && !confirming && !deactivated && (
          <div className="flex flex-wrap gap-3">
            <button type="button" onClick={() => setConfirming('fulfil')} className={buttonClass()}>
              <Icon name="check" className="size-4" />
              Mark fulfilled
            </button>
            {isAdmin && (
              <button type="button" onClick={() => setConfirming('cancel')} className={buttonClass('secondary')}>
                Cancel request
              </button>
            )}
          </div>
        )}
      </div>

      {confirming && (
        <div className="mt-6 rounded-2xl bg-brand-50 p-5 ring-1 ring-brand-200">
          <p className="font-semibold">
            {confirming === 'fulfil' ? 'Mark this request fulfilled?' : 'Cancel this request?'}
          </p>
          <p className="mt-1 text-sm text-muted">
            {confirming === 'fulfil'
              ? 'Do this once you have all the blood you need. Donors who haven’t answered will see it as closed.'
              : 'Matched donors will see it as cancelled. This can’t be undone.'}
          </p>
          {error && (
            <div className="mt-4">
              <Alert tone="error">{error.message}</Alert>
            </div>
          )}
          <div className="mt-4 flex flex-wrap gap-3">
            <button type="button" disabled={sending} onClick={() => close(confirming)} className={buttonClass()}>
              {sending ? 'Saving…' : confirming === 'fulfil' ? 'Yes, mark fulfilled' : 'Yes, cancel request'}
            </button>
            <button
              type="button"
              disabled={sending}
              onClick={() => {
                setConfirming(null)
                setError(null)
              }}
              className={buttonClass('secondary')}
            >
              {confirming === 'fulfil' ? 'Not yet' : 'Keep it open'}
            </button>
          </div>
        </div>
      )}
    </section>
  )
}

function DonorList(props: { request: BloodRequest; donors: DonorMatch[]; onChanged: (donor: DonorMatch) => void }) {
  if (props.donors.length === 0) {
    return (
      <Card className="mt-4 text-center">
        <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
          <Icon name="users" className="size-7" />
        </span>
        <h3 className="mt-5 text-lg font-extrabold">No donors matched yet</h3>
        <p className="mx-auto mt-2 max-w-md text-sm text-muted">
          There are no eligible donors in your district at the moment. Donors who register or become available are
          matched automatically while this request is open.
        </p>
      </Card>
    )
  }

  const sorted = [...props.donors].sort((a, b) => ORDER.indexOf(a.status) - ORDER.indexOf(b.status))
  // Only anonymous donors get a number, counted in the order they were matched.
  const anonymous = props.donors.filter((donor) => !isRevealed(donor))
  const pendingLabel = props.request.status === 'OPEN' ? MATCH_STYLES.PENDING.label : NO_ANSWER.label
  const counts = ORDER.map((status) => ({
    label: status === 'PENDING' ? pendingLabel : MATCH_STYLES[status].label,
    count: props.donors.filter((donor) => donor.status === status).length,
  })).filter(({ count }) => count > 0)

  return (
    <>
      <p className="mt-2 text-sm text-muted">
        {counts.map(({ label, count }) => `${count} ${label.toLowerCase()}`).join(' · ')}
      </p>
      <ul className="mt-4 space-y-3">
        {sorted.map((donor) => (
          <li key={donor.id}>
            <DonorRow
              request={props.request}
              donor={donor}
              number={anonymous.indexOf(donor) + 1}
              onChanged={props.onChanged}
            />
          </li>
        ))}
      </ul>
    </>
  )
}

function DonorRow(props: { request: BloodRequest; donor: DonorMatch; number: number; onChanged: (donor: DonorMatch) => void }) {
  const { post } = useApi()
  const { donor } = props
  const [confirming, setConfirming] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const style = matchStyle(donor, props.request)
  const canMarkDonated = donor.status === 'ACCEPTED' && props.request.status !== 'CANCELLED'
  const revealed = isRevealed(donor)
  const name = revealed ? donor.name || 'Name not provided' : `Donor ${props.number}`

  const markDonated = async () => {
    setSending(true)
    setError(null)
    try {
      props.onChanged(await post<DonorMatch>(`/requests/${props.request.id}/matches/${donor.id}/donated`))
      setConfirming(false)
    } catch (caught) {
      setError(toApiError(caught))
    }
    setSending(false)
  }

  return (
    <article className="rounded-3xl bg-white p-5 shadow-sm ring-1 ring-line">
      <div className="flex flex-wrap items-center gap-4">
        {revealed ? (
          <Avatar name={donor.name ?? ''} size="md" />
        ) : (
          <span className="flex size-11 shrink-0 items-center justify-center rounded-full bg-quiet/10 text-quiet">
            <Icon name="user" className="size-5" />
          </span>
        )}
        <div className="min-w-0 flex-1 basis-48">
          <div className="flex flex-wrap items-center gap-2">
            <h3 className={`font-bold ${revealed && !donor.name ? 'text-muted' : ''}`}>{name}</h3>
            {donor.bloodGroup && (
              <span className="rounded-full bg-brand-50 px-2 py-0.5 text-xs font-bold text-brand ring-1 ring-brand-200">
                {bloodGroupLabel(donor.bloodGroup)}
              </span>
            )}
            <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${style.className}`}>
              {donor.status === 'DONATED' && donor.donatedOn ? `Donated ${formatDate(donor.donatedOn)}` : style.label}
            </span>
          </div>
          {donor.phone ? (
            <a
              href={`tel:${donor.phone}`}
              className="mt-1 inline-flex items-center gap-1.5 text-sm font-semibold text-brand hover:underline"
            >
              <Icon name="phone" className="size-4" />
              {formatPhone(donor.phone)}
            </a>
          ) : (
            <p className="mt-1 text-sm text-muted">
              {donor.status === 'DECLINED'
                ? 'Can’t help with this request.'
                : props.request.status === 'OPEN'
                  ? 'Name and phone appear if they accept.'
                  : 'Didn’t answer before the request closed.'}
            </p>
          )}
        </div>
        {canMarkDonated && !confirming && (
          <button type="button" onClick={() => setConfirming(true)} className={buttonClass('secondary')}>
            <Icon name="droplet" className="size-4" />
            Mark as donated
          </button>
        )}
      </div>

      {confirming && (
        <div className="mt-4 rounded-2xl bg-brand-50 p-4 ring-1 ring-brand-200">
          <p className="text-sm font-semibold">Did {donor.name || 'this donor'} give blood today?</p>
          <p className="mt-1 text-sm text-muted">This records today’s donation and pauses their matching for 4 months.</p>
          {error && (
            <div className="mt-3">
              <Alert tone="error">{error.message}</Alert>
            </div>
          )}
          <div className="mt-3 flex flex-wrap gap-3">
            <button type="button" disabled={sending} onClick={markDonated} className={buttonClass()}>
              {sending ? 'Saving…' : 'Yes, they donated'}
            </button>
            <button
              type="button"
              disabled={sending}
              onClick={() => {
                setConfirming(false)
                setError(null)
              }}
              className={buttonClass('secondary')}
            >
              Not yet
            </button>
          </div>
        </div>
      )}
    </article>
  )
}

// The API sends a name and phone only once the donor has accepted.
function isRevealed(donor: DonorMatch): boolean {
  return donor.status === 'ACCEPTED' || donor.status === 'DONATED'
}
