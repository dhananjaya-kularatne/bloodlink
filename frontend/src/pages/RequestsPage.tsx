import { type FormEvent, useRef, useState } from 'react'
import { Link } from 'react-router'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { BloodGroup, BloodRequest, Hospital, Urgency } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { useProfile } from '../auth/useProfile.ts'
import BloodGroupPicker from '../components/BloodGroupPicker.tsx'
import Icon from '../components/Icon.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, MessagePanel, PageHeader, PageShell } from '../components/ui.tsx'
import { useScrollToFirstError } from '../components/useScrollToFirstError.ts'
import { formatDate, isoDate } from '../dates.ts'
import { bloodGroupLabel } from '../labels.ts'
import { byPriority, matchedText, REQUEST_STATUS_STYLES, requestTitle } from '../requests.ts'

/** Hospital admins and staff: post blood requests and follow their own hospital's requests. */
export default function RequestsPage() {
  const profile = useProfile()
  const isAdmin = profile?.roles.includes('hospital_admin') ?? false
  const { state, setData, reload } = useResource<BloodRequest[]>('/requests')
  const [formOpen, setFormOpen] = useState(false)
  const [posted, setPosted] = useState<BloodRequest | null>(null)
  const { state: hospital } = useResource<Hospital>('/hospitals/mine')
  const deactivated = hospital.status === 'ready' && !hospital.data.active

  const requests = state.status === 'ready' ? state.data : null
  const openForm = () => {
    setPosted(null)
    setFormOpen(true)
  }

  return (
    <PageShell>
      <PageHeader
        eyebrow={isAdmin ? 'Hospital administrator' : 'Hospital staff'}
        title="Blood requests"
        text="Post a request and BloodLink matches donors in your hospital’s district who are compatible, available and eligible to give."
        action={
          requests && requests.length > 0 && !formOpen && !deactivated ? (
            <button type="button" onClick={openForm} className={buttonClass()}>
              <Icon name="plus" className="size-4" />
              New request
            </button>
          ) : undefined
        }
      />

      {state.status === 'loading' && <LoadingCards label="Loading your hospital's requests" />}
      {state.status === 'error' &&
        (state.error.status === 403 ? (
          <MessagePanel icon="hospital" title="Not assigned to a hospital yet">
            Ask your hospital administrator to add you, then reload this page.
          </MessagePanel>
        ) : (
          <LoadError error={state.error} onRetry={reload} what="your hospital's requests" />
        ))}

      {requests && (
        <div className="mt-8 grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
          <div className="min-w-0 space-y-6">
            {deactivated && (
              <Alert tone="warning">
                Your hospital is deactivated, so you can’t post requests and donors aren’t matched to your open ones.
                Please contact the platform administrator.
              </Alert>
            )}
            {posted && (
              <Alert tone="success">
                Request posted. {posted.matchedDonors === 0
                  ? 'No donors in your district match it right now.'
                  : `${matchedText(posted.matchedDonors)} and will see it in BloodLink.`}
              </Alert>
            )}
            {formOpen && (
              <NewRequestForm
                onCancel={() => setFormOpen(false)}
                onPosted={(request) => {
                  setData([request, ...requests].sort(byPriority))
                  setPosted(request)
                  setFormOpen(false)
                }}
              />
            )}
            {requests.length === 0 && !formOpen ? (
              <Card className="text-center">
                <span className="mx-auto flex size-14 items-center justify-center rounded-full bg-brand-100 text-brand">
                  <Icon name="clipboard" className="size-7" />
                </span>
                <h2 className="mt-5 text-xl font-extrabold">No requests yet</h2>
                <p className="mx-auto mt-2 max-w-md text-muted">
                  When your hospital needs blood, post a request here. Matching donors are found as soon as you post it.
                </p>
                {!deactivated && (
                  <button type="button" onClick={openForm} className={`${buttonClass()} mt-6`}>
                    <Icon name="plus" className="size-4" />
                    Post a request
                  </button>
                )}
              </Card>
            ) : (
              requests.length > 0 && (
                <ul className="space-y-4">
                  {requests.map((request) => (
                    <li key={request.id}>
                      <RequestCard request={request} paused={deactivated && request.status === 'OPEN'} />
                    </li>
                  ))}
                </ul>
              )
            )}
          </div>

          <Card>
            <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
              <Icon name="users" className="size-6" />
            </span>
            <h2 className="mt-5 font-bold">Who gets matched</h2>
            <ul className="mt-3 space-y-2.5 text-sm text-muted">
              {[
                'Their blood group can give to the group you need',
                'Their profile’s district is your hospital’s district',
                'They have marked themselves available',
                'Their last donation was at least 4 months ago',
                'They are between 18 and 60 years old',
              ].map((rule) => (
                <li key={rule} className="flex gap-2">
                  <Icon name="check" className="mt-0.5 size-4 shrink-0 text-success" />
                  {rule}
                </li>
              ))}
            </ul>
            <p className="mt-4 border-t border-line pt-4 text-sm text-muted">
              Donors’ names and phone numbers stay private until a donor accepts your request.
            </p>
          </Card>
        </div>
      )}
    </PageShell>
  )
}

function RequestCard({ request, paused }: { request: BloodRequest; paused: boolean }) {
  const status = REQUEST_STATUS_STYLES[request.status]
  return (
    <Link
      to={`/requests/${request.id}`}
      className="group flex gap-5 rounded-3xl bg-white p-6 shadow-sm ring-1 ring-line transition hover:-translate-y-0.5 hover:shadow-md hover:ring-brand-200"
    >
      <span className="flex size-16 shrink-0 items-center justify-center rounded-2xl bg-brand-50 text-2xl font-extrabold text-brand ring-1 ring-brand-200">
        {bloodGroupLabel(request.bloodGroup)}
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <h3 className="font-bold">{requestTitle(request)}</h3>
          {request.urgency === 'URGENT' && (
            <span className="rounded-full bg-urgent px-2.5 py-0.5 text-xs font-semibold text-white">Urgent</span>
          )}
          <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${status.className}`}>{status.label}</span>
        </div>
        <p className="mt-1 flex items-center gap-1.5 text-sm text-muted">
          <Icon name="calendar" className="size-4" />
          Needed by {formatDate(request.neededBy)}
        </p>
        {request.notes && <p className="mt-3 text-sm break-words">{request.notes}</p>}
        <p
          className={`mt-4 flex items-center gap-1.5 text-sm font-semibold ${
            request.matchedDonors > 0 ? 'text-ink' : 'text-muted'
          }`}
        >
          <Icon name="users" className="size-4" />
          {matchedText(request.matchedDonors, paused)}
          <span className="font-normal text-muted">· posted {formatDate(new Date(request.createdAt))}</span>
        </p>
      </div>
      <Icon name="arrowRight" className="size-5 shrink-0 self-center text-muted transition group-hover:translate-x-0.5 group-hover:text-brand" />
    </Link>
  )
}

function NewRequestForm(props: { onCancel: () => void; onPosted: (request: BloodRequest) => void }) {
  const { post } = useApi()
  const [today] = useState(() => isoDate(new Date()))
  const [bloodGroup, setBloodGroup] = useState<BloodGroup | ''>('')
  const [units, setUnits] = useState('1')
  const [urgency, setUrgency] = useState<Urgency>('NORMAL')
  const [neededBy, setNeededBy] = useState(today)
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const fieldError = (name: string) => error?.fieldErrors[name]
  const edited = (name: string) => setError((current) => clearFieldError(current, name))
  const formRef = useRef<HTMLFormElement>(null)
  useScrollToFirstError(formRef, error)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      props.onPosted(
        await post<BloodRequest>('/requests', {
          bloodGroup: bloodGroup || null,
          unitsNeeded: units === '' ? null : Number(units),
          urgency,
          neededBy: neededBy || null,
          notes: notes.trim() || null,
        }),
      )
    } catch (caught) {
      setError(toApiError(caught))
      setSaving(false)
    }
  }

  return (
    <Card>
      <form ref={formRef} onSubmit={submit} noValidate>
        {/* Locked while saving, so the reply's errors always match what was sent. */}
        <fieldset disabled={saving} className="min-w-0">
          <h2 className="text-lg font-bold">New blood request</h2>
          <p className="mt-1 text-sm text-muted">Matching donors are found as soon as you post it.</p>

          <div className="mt-6">
            <BloodGroupPicker
              label="Blood group needed"
              value={bloodGroup}
              onChange={(value) => {
                setBloodGroup(value)
                edited('bloodGroup')
              }}
              error={fieldError('bloodGroup') && 'Choose the blood group you need.'}
              hint="The patient’s group. Donors of every compatible group are matched."
            />
          </div>

          <div className="mt-6 grid gap-5 sm:grid-cols-2">
            <Field label="Units needed" htmlFor="request-units" error={fieldError('unitsNeeded') && 'Enter between 1 and 20 units.'}>
              <input
                id="request-units"
                type="number"
                inputMode="numeric"
                min={1}
                max={20}
                value={units}
                onChange={(event) => {
                  setUnits(event.target.value)
                  edited('unitsNeeded')
                }}
                aria-invalid={Boolean(fieldError('unitsNeeded'))}
                className={inputClass}
              />
            </Field>
            <Field label="Needed by" htmlFor="request-needed-by" error={fieldError('neededBy') && 'Choose the date you need it by.'}>
              <input
                id="request-needed-by"
                type="date"
                min={today}
                value={neededBy}
                onChange={(event) => {
                  setNeededBy(event.target.value)
                  edited('neededBy')
                }}
                aria-invalid={Boolean(fieldError('neededBy'))}
                className={inputClass}
              />
            </Field>
          </div>

          <fieldset className="mt-6">
            <legend className="text-sm font-semibold">Urgency</legend>
            <div role="radiogroup" className="mt-2 grid grid-cols-2 gap-2 sm:max-w-sm">
              {(['NORMAL', 'URGENT'] as const).map((value) => {
                const checked = urgency === value
                return (
                  <button
                    key={value}
                    type="button"
                    role="radio"
                    aria-checked={checked}
                    onClick={() => setUrgency(value)}
                    className={`rounded-xl py-2.5 text-sm font-bold ring-1 transition disabled:opacity-60 ${
                      checked
                        ? value === 'URGENT'
                          ? 'bg-urgent text-white ring-urgent'
                          : 'bg-ink text-white ring-ink'
                        : 'bg-white text-ink ring-line hover:bg-brand-50 hover:ring-brand-200'
                    }`}
                  >
                    {value === 'URGENT' ? 'Urgent' : 'Normal'}
                  </button>
                )
              })}
            </div>
          </fieldset>

          <div className="mt-6">
            <Field
              label="Notes (optional)"
              htmlFor="request-notes"
              error={fieldError('notes') && 'Keep notes under 500 characters.'}
              hint="Seen only by your hospital. Don’t include patient names."
            >
              <textarea
                id="request-notes"
                rows={3}
                maxLength={500}
                value={notes}
                onChange={(event) => {
                  setNotes(event.target.value)
                  edited('notes')
                }}
                className={inputClass}
              />
            </Field>
          </div>

          {error && Object.keys(error.fieldErrors).length === 0 && (
            <div className="mt-6">
              <Alert tone="error">{error.message}</Alert>
            </div>
          )}
          <div className="mt-6 flex justify-end gap-3">
            <button type="button" onClick={props.onCancel} className={buttonClass('secondary')}>
              Cancel
            </button>
            <button type="submit" disabled={saving} className={buttonClass()}>
              {saving ? 'Posting…' : 'Post request'}
            </button>
          </div>
        </fieldset>
      </form>
    </Card>
  )
}
