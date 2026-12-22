import { type FormEvent, useEffect, useRef, useState } from 'react'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { Hospital } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import hospitalStaff from '../assets/illustrations/hospital-staff.svg'
import Icon from '../components/Icon.tsx'
import StaffCard from '../components/StaffCard.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, PageHeader, PageShell, StatusBadge } from '../components/ui.tsx'
import { DISTRICTS, districtLabel } from '../labels.ts'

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
        eyebrow="Platform administrator"
        title="Hospitals"
        text="Add hospital blood banks, activate or deactivate them, and add each hospital's administrators."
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
            <div className="mt-8 grid grid-cols-1 items-start gap-8 lg:grid-cols-[minmax(0,1fr)_26rem]">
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
                            <span className="block font-semibold break-words">{hospital.name}</span>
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
        Add the first hospital blood bank, then add its administrator.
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
  const formRef = useRef<HTMLFormElement>(null)

  // Opening from the empty state swaps a tall card for this shorter one, which can leave its title under the header.
  useEffect(() => {
    const form = formRef.current
    if (form && form.getBoundingClientRect().top < 112) form.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, [])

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
      <form ref={formRef} onSubmit={submit} noValidate className="scroll-mt-36">
        {/* Locked while saving, so the reply's errors always match what was sent. */}
        <fieldset disabled={saving} className="min-w-0">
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
        </fieldset>
      </form>
    </Card>
  )
}

/** The selected hospital: its status and its linked staff accounts. */
function HospitalPanel({ hospital, onChanged }: { hospital: Hospital; onChanged: (hospital: Hospital) => void }) {
  const { post } = useApi()
  const [switching, setSwitching] = useState(false)
  const [error, setError] = useState<string | null>(null)
  // Deactivating cuts off a hospital's staff, so it asks first; activating doesn't.
  const [confirming, setConfirming] = useState(false)

  const toggleActive = async () => {
    setSwitching(true)
    setError(null)
    try {
      onChanged(await post<Hospital>(`/hospitals/${hospital.id}/${hospital.active ? 'deactivate' : 'activate'}`))
      setConfirming(false)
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
            : 'This hospital is deactivated. Its staff can view requests and record donations, but can’t post or close requests or change its details. Donors aren’t matched to its requests until you activate it again.'}
        </p>
        {error && (
          <div className="mt-4">
            <Alert tone="error">{error}</Alert>
          </div>
        )}
        {confirming ? (
          <div className="mt-5 rounded-xl bg-brand-50 p-4">
            <p className="text-sm font-semibold">Deactivate {hospital.name}?</p>
            <p className="mt-1 text-sm text-muted">
              Its staff can only view requests and record donations, and donors who haven’t answered stop seeing its
              requests, until you activate it again.
            </p>
            <div className="mt-4 flex gap-2">
              <button type="button" onClick={toggleActive} disabled={switching} className={buttonClass()}>
                {switching ? 'Saving…' : 'Yes, deactivate'}
              </button>
              <button type="button" onClick={() => setConfirming(false)} className={buttonClass('secondary')}>
                Keep active
              </button>
            </div>
          </div>
        ) : (
          <button
            type="button"
            onClick={hospital.active ? () => setConfirming(true) : toggleActive}
            disabled={switching}
            className={`${buttonClass(hospital.active ? 'secondary' : 'primary')} mt-5 w-full`}
          >
            {switching ? 'Saving…' : hospital.active ? 'Deactivate hospital' : 'Activate hospital'}
          </button>
        )}
      </Card>
      <StaffCard
        key={hospital.id}
        path={`/hospitals/${hospital.id}/members`}
        hint="They need a BloodLink account. Ask them to sign up and sign in once first."
        emptyText="No accounts are added yet. Add the hospital administrator first."
        canRemove={() => true}
        defaultRole="hospital_admin"
      />
    </div>
  )
}
