import { type FormEvent, useState } from 'react'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { Hospital, Member } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import hospitalStaff from '../assets/illustrations/hospital-staff.svg'
import Avatar from '../components/Avatar.tsx'
import Icon from '../components/Icon.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, PageHeader, PageShell, StatusBadge } from '../components/ui.tsx'
import { DISTRICTS, districtLabel, personName } from '../labels.ts'

/** Platform admin: add hospitals, switch them on or off, and link staff accounts. */
export default function HospitalsPage() {
  const { state, setData, reload } = useResource<Hospital[]>('/hospitals')
  const [adding, setAdding] = useState(false)
  const [selectedId, setSelectedId] = useState<string | null>(null)

  const hospitals = state.status === 'ready' ? state.data : []
  const selected = hospitals.find((hospital) => hospital.id === selectedId) ?? hospitals[0]

  const replace = (changed: Hospital) =>
    setData(
      [...hospitals.filter((hospital) => hospital.id !== changed.id), changed].sort((a, b) =>
        a.name.localeCompare(b.name),
      ),
    )

  return (
    <PageShell>
      <PageHeader
        eyebrow="Platform admin"
        title="Hospitals"
        text="Add hospital blood banks, switch them on or off, and link each hospital's staff accounts."
        action={
          hospitals.length > 0 &&
          !adding && (
            <button type="button" onClick={() => setAdding(true)} className={buttonClass()}>
              <Icon name="plus" className="size-4" />
              Add hospital
            </button>
          )
        }
      />

      {state.status === 'loading' && <LoadingCards label="Loading hospitals" />}
      {state.status === 'error' && (
        <LoadError error={state.error} onRetry={reload} what="hospitals" />
      )}

      {state.status === 'ready' && (
        <>
          {adding && (
            <AddHospitalForm
              onCancel={() => setAdding(false)}
              onAdded={(hospital) => {
                replace(hospital)
                setSelectedId(hospital.id)
                setAdding(false)
              }}
            />
          )}

          {hospitals.length === 0 ? (
            !adding && <EmptyState onAdd={() => setAdding(true)} />
          ) : (
            <div className="mt-8 grid items-start gap-8 lg:grid-cols-[1fr_26rem]">
              <section className="overflow-hidden rounded-3xl bg-white shadow-sm ring-1 ring-line">
                <div className="flex items-center justify-between border-b border-line px-6 py-4">
                  <h2 className="font-bold">All hospitals</h2>
                  <p className="text-sm text-muted">
                    {hospitals.length} total · {hospitals.filter((hospital) => hospital.active).length} active
                  </p>
                </div>
                <ul className="divide-y divide-line">
                  {hospitals.map((hospital) => {
                    const isSelected = hospital.id === selected?.id
                    return (
                      <li key={hospital.id}>
                        <button
                          type="button"
                          aria-current={isSelected}
                          onClick={() => setSelectedId(hospital.id)}
                          className={`flex w-full items-center gap-4 px-6 py-4 text-left transition ${
                            isSelected ? 'bg-brand-50' : 'hover:bg-brand-50/50'
                          }`}
                        >
                          <span
                            className={`flex size-11 shrink-0 items-center justify-center rounded-2xl ${
                              hospital.active ? 'bg-brand-100 text-brand' : 'bg-quiet/10 text-quiet'
                            }`}
                          >
                            <Icon name="hospital" className="size-5" />
                          </span>
                          <span className="min-w-0 flex-1">
                            <span className="block truncate font-semibold">{hospital.name}</span>
                            <span className="mt-0.5 flex items-center gap-1 text-sm text-muted">
                              <Icon name="mapPin" className="size-3.5" />
                              {districtLabel(hospital.district)}
                            </span>
                          </span>
                          <StatusBadge active={hospital.active} />
                        </button>
                      </li>
                    )
                  })}
                </ul>
              </section>

              {selected && <HospitalPanel key={selected.id} hospital={selected} onChanged={replace} />}
            </div>
          )}
        </>
      )}
    </PageShell>
  )
}

function EmptyState({ onAdd }: { onAdd: () => void }) {
  return (
    <Card className="mt-8 flex flex-col items-center text-center">
      <img src={hospitalStaff} alt="" className="h-44 w-auto" />
      <h2 className="mt-6 text-xl font-extrabold">No hospitals yet</h2>
      <p className="mt-2 max-w-md text-muted">
        Add the first hospital blood bank. You can then link its administrators and staff to it.
      </p>
      <button type="button" onClick={onAdd} className={`${buttonClass()} mt-6`}>
        <Icon name="plus" className="size-4" />
        Add hospital
      </button>
    </Card>
  )
}

function AddHospitalForm({ onCancel, onAdded }: { onCancel: () => void; onAdded: (hospital: Hospital) => void }) {
  const { post } = useApi()
  const [name, setName] = useState('')
  const [district, setDistrict] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      onAdded(await post<Hospital>('/hospitals', { name, district: district || null }))
    } catch (caught) {
      setError(toApiError(caught))
      setSaving(false)
    }
  }

  return (
    <Card className="mt-8">
      <form onSubmit={submit} noValidate>
        <h2 className="text-lg font-bold">Add a hospital</h2>
        <p className="mt-1 text-sm text-muted">New hospitals start active. Donors are matched within the same district.</p>
        {error && Object.keys(error.fieldErrors).length === 0 && (
          <div className="mt-5">
            <Alert tone="error">{error.message}</Alert>
          </div>
        )}
        <div className="mt-6 grid gap-5 sm:grid-cols-2">
          <Field label="Hospital name" htmlFor="hospital-name" error={error?.fieldErrors.name && 'Enter the hospital name.'}>
            <input
              id="hospital-name"
              value={name}
              onChange={(event) => {
                setName(event.target.value)
                setError((current) => clearFieldError(current, 'name'))
              }}
              maxLength={200}
              placeholder="e.g. Colombo North Teaching Hospital"
              aria-invalid={Boolean(error?.fieldErrors.name)}
              className={inputClass}
            />
          </Field>
          <Field label="District" htmlFor="hospital-district" error={error?.fieldErrors.district && 'Choose a district.'}>
            <select
              id="hospital-district"
              value={district}
              onChange={(event) => {
                setDistrict(event.target.value)
                setError((current) => clearFieldError(current, 'district'))
              }}
              aria-invalid={Boolean(error?.fieldErrors.district)}
              className={inputClass}
            >
              <option value="">Choose a district</option>
              {DISTRICTS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
          </Field>
        </div>
        <div className="mt-6 flex justify-end gap-3">
          <button type="button" onClick={onCancel} className={buttonClass('secondary')}>
            Cancel
          </button>
          <button type="submit" disabled={saving} className={buttonClass()}>
            {saving ? 'Adding…' : 'Add hospital'}
          </button>
        </div>
      </form>
    </Card>
  )
}

/** The selected hospital: its status and its linked staff accounts. */
function HospitalPanel({ hospital, onChanged }: { hospital: Hospital; onChanged: (hospital: Hospital) => void }) {
  const { post } = useApi()
  const [switching, setSwitching] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const toggleActive = async () => {
    setSwitching(true)
    setError(null)
    try {
      onChanged(await post<Hospital>(`/hospitals/${hospital.id}/${hospital.active ? 'deactivate' : 'activate'}`))
    } catch (caught) {
      setError(toApiError(caught).message)
    } finally {
      setSwitching(false)
    }
  }

  return (
    <div className="space-y-6 lg:sticky lg:top-28">
      <Card>
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <h2 className="text-lg font-bold">{hospital.name}</h2>
            <p className="mt-1 flex items-center gap-1 text-sm text-muted">
              <Icon name="mapPin" className="size-3.5" />
              {districtLabel(hospital.district)} district
            </p>
          </div>
          <StatusBadge active={hospital.active} />
        </div>
        <p className="mt-5 text-sm text-muted">
          {hospital.active
            ? 'Staff can sign in and work for this hospital. Deactivate it to pause its access without losing any records.'
            : 'This hospital is paused. Its staff cannot post requests or change its details until you activate it again.'}
        </p>
        {error && (
          <div className="mt-4">
            <Alert tone="error">{error}</Alert>
          </div>
        )}
        <button
          type="button"
          onClick={toggleActive}
          disabled={switching}
          className={`${buttonClass(hospital.active ? 'secondary' : 'primary')} mt-5 w-full`}
        >
          {switching ? 'Saving…' : hospital.active ? 'Deactivate hospital' : 'Activate hospital'}
        </button>
      </Card>
      <StaffCard hospital={hospital} />
    </div>
  )
}

function StaffCard({ hospital }: { hospital: Hospital }) {
  const { post, remove } = useApi()
  const { state, setData, reload } = useResource<Member[]>(`/hospitals/${hospital.id}/members`)
  const [email, setEmail] = useState('')
  const [linking, setLinking] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const members = state.status === 'ready' ? state.data : []

  const link = async (event: FormEvent) => {
    event.preventDefault()
    setLinking(true)
    setError(null)
    setNotice(null)
    try {
      const member = await post<Member>(`/hospitals/${hospital.id}/members`, { email: email.trim() })
      setData([...members.filter((m) => m.id !== member.id), member])
      setNotice(`${personName(member)} is now linked to this hospital.`)
      setEmail('')
    } catch (caught) {
      const apiError = toApiError(caught)
      setError(apiError.fieldErrors.email ? 'Enter a valid email address.' : apiError.message)
    } finally {
      setLinking(false)
    }
  }

  const unlink = async (member: Member) => {
    setError(null)
    setNotice(null)
    try {
      await remove(`/hospitals/${hospital.id}/members/${member.id}`)
      setData(members.filter((m) => m.id !== member.id))
      setNotice(`${personName(member)} was removed from this hospital.`)
    } catch (caught) {
      setError(toApiError(caught).message)
    }
  }

  return (
    <Card>
      <div className="flex items-center justify-between">
        <h2 className="font-bold">Staff accounts</h2>
        {state.status === 'ready' && <span className="text-sm text-muted">{members.length} linked</span>}
      </div>

      {state.status === 'loading' && <div className="mt-4 h-16 animate-pulse rounded-xl bg-brand-50" />}
      {state.status === 'error' && (
        <div className="mt-4">
          <Alert tone="error">
            {state.error.message}{' '}
            <button type="button" onClick={reload} className="underline">
              Try again
            </button>
          </Alert>
        </div>
      )}
      {state.status === 'ready' &&
        (members.length === 0 ? (
          <p className="mt-4 rounded-xl bg-brand-50 p-4 text-sm text-muted">
            No accounts are linked yet. Link the hospital administrator first.
          </p>
        ) : (
          <ul className="mt-4 divide-y divide-line">
            {members.map((member) => (
              <li key={member.id} className="flex items-center gap-3 py-3">
                <Avatar name={personName(member)} />
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold">{personName(member)}</p>
                  <p className="truncate text-sm text-muted">{member.email}</p>
                </div>
                <button
                  type="button"
                  onClick={() => unlink(member)}
                  aria-label={`Remove ${personName(member)} from this hospital`}
                  className="rounded-lg p-2 text-muted transition hover:bg-brand-50 hover:text-brand"
                >
                  <Icon name="trash" className="size-4" />
                </button>
              </li>
            ))}
          </ul>
        ))}

      <form onSubmit={link} noValidate className="mt-6 border-t border-line pt-6">
        <Field
          label="Link an account by email"
          htmlFor="member-email"
          hint="The person must have signed in to BloodLink once. Their role comes from Choreo IAM."
        >
          <div className="flex gap-2">
            <input
              id="member-email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="name@hospital.lk"
              className={inputClass}
            />
            <button type="submit" disabled={linking || !email.trim()} className={buttonClass()}>
              {linking ? 'Linking…' : 'Link'}
            </button>
          </div>
        </Field>
        <div aria-live="polite" className="mt-4 empty:hidden">
          {error && <Alert tone="error">{error}</Alert>}
          {notice && <Alert tone="success">{notice}</Alert>}
        </div>
      </form>
    </Card>
  )
}
