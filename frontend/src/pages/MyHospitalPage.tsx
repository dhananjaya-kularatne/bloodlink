import { type FormEvent, useState } from 'react'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { Hospital } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { useProfile } from '../auth/useProfile.ts'
import Icon from '../components/Icon.tsx'
import StaffCard from '../components/StaffCard.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, MessagePanel, PageHeader, PageShell, StatusBadge } from '../components/ui.tsx'
import { DISTRICTS, districtLabel } from '../labels.ts'

/** Hospital admins and staff: their own hospital. Only admins can edit it and manage its members. */
export default function MyHospitalPage() {
  const profile = useProfile()
  const isAdmin = profile?.roles.includes('hospital_admin') ?? false
  const { state, setData, reload } = useResource<Hospital>('/hospitals/mine')
  const [editing, setEditing] = useState(false)
  const [saved, setSaved] = useState(false)

  return (
    <PageShell>
      <PageHeader
        eyebrow={isAdmin ? 'Hospital administrator' : 'Hospital staff'}
        title="My hospital"
        text="The hospital your account works for. Blood requests you post are matched with donors in its district."
      />

      {state.status === 'loading' && <LoadingCards label="Loading your hospital" />}
      {state.status === 'error' &&
        (state.error.status === 403 ? (
          <MessagePanel icon="hospital" title="Not assigned to a hospital yet">
            Ask your hospital administrator to add you, then reload this page.
          </MessagePanel>
        ) : (
          <LoadError error={state.error} onRetry={reload} what="your hospital" />
        ))}

      {state.status === 'ready' && (
        <div className="mt-8 grid grid-cols-1 items-start gap-8 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
          <div className="space-y-6">
            {!state.data.active && (
              <Alert tone="warning">
                Your hospital is deactivated, so its details can't be changed. Please contact the platform
                administrator to activate it again.
              </Alert>
            )}
            {saved && !editing && <Alert tone="success">Your hospital's details are saved.</Alert>}
            {editing ? (
              <EditHospitalForm
                hospital={state.data}
                onCancel={() => setEditing(false)}
                onSaved={(hospital) => {
                  setData(hospital)
                  setEditing(false)
                  setSaved(true)
                }}
              />
            ) : (
              <HospitalDetails
                hospital={state.data}
                canEdit={isAdmin && state.data.active}
                onEdit={() => {
                  setSaved(false)
                  setEditing(true)
                }}
              />
            )}
            {isAdmin && (
              <StaffCard
                path="/hospitals/mine/members"
                hint="They need a BloodLink account. Ask them to sign up and sign in once first."
                emptyText="No staff are added yet. Add your blood bank staff by their email."
                canRemove={(member) => member.email?.toLowerCase() !== profile?.email.toLowerCase()}
                defaultRole="hospital_staff"
              />
            )}
          </div>

          <Card>
            <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
              <Icon name="users" className="size-6" />
            </span>
            {isAdmin ? (
              <>
                <h2 className="mt-5 font-bold">Adding staff and administrators</h2>
                <ol className="mt-3 list-decimal space-y-2 pl-5 text-sm text-muted">
                  <li>They sign up for BloodLink and sign in once.</li>
                  <li>Add them here by email and pick Staff or Admin.</li>
                  <li>They sign in again to get their new access.</li>
                </ol>
                <p className="mt-4 text-sm text-muted">You can remove anyone except yourself. Removing someone also takes their role away.</p>
              </>
            ) : (
              <>
                <h2 className="mt-5 font-bold">Staff accounts</h2>
                <p className="mt-2 text-sm text-muted">
                  Only your hospital administrator can change these details or add and remove staff.
                </p>
              </>
            )}
          </Card>
        </div>
      )}
    </PageShell>
  )
}

function HospitalDetails(props: { hospital: Hospital; canEdit: boolean; onEdit: () => void }) {
  const { hospital } = props
  const rows = [
    { label: 'Name', value: hospital.name },
    { label: 'District', value: districtLabel(hospital.district) },
    { label: 'Status', value: <StatusBadge active={hospital.active} /> },
    {
      label: 'Joined BloodLink',
      value: new Date(hospital.createdAt).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' }),
    },
  ]
  return (
    <Card>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <span className="flex size-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand to-brand-dark text-white">
            <Icon name="hospital" className="size-7" />
          </span>
          <div>
            <h2 className="text-xl font-extrabold">{hospital.name}</h2>
            <p className="mt-0.5 flex items-center gap-1 text-sm text-muted">
              <Icon name="mapPin" className="size-3.5" />
              {districtLabel(hospital.district)} district
            </p>
          </div>
        </div>
        {props.canEdit && (
          <button type="button" onClick={props.onEdit} className={buttonClass('secondary')}>
            <Icon name="pencil" className="size-4" />
            Edit details
          </button>
        )}
      </div>
      <dl className="mt-6 divide-y divide-line border-t border-line">
        {rows.map((row) => (
          <div key={row.label} className="flex items-center justify-between gap-4 py-3.5 text-sm">
            <dt className="text-muted">{row.label}</dt>
            <dd className="text-right font-semibold">{row.value}</dd>
          </div>
        ))}
      </dl>
    </Card>
  )
}

function EditHospitalForm(props: { hospital: Hospital; onCancel: () => void; onSaved: (hospital: Hospital) => void }) {
  const { put } = useApi()
  const [name, setName] = useState(props.hospital.name)
  const [district, setDistrict] = useState(props.hospital.district)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      props.onSaved(await put<Hospital>('/hospitals/mine', { name, district }))
    } catch (caught) {
      setError(toApiError(caught))
      setSaving(false)
    }
  }

  return (
    <Card>
      <form onSubmit={submit} noValidate>
        {/* Locked while saving, so the reply's errors always match what was sent. */}
        <fieldset disabled={saving} className="min-w-0">
          <h2 className="text-lg font-bold">Edit hospital details</h2>
          <p className="mt-1 text-sm text-muted">
            Changing the district changes which donors are matched to your future requests.
          </p>
          {error && Object.keys(error.fieldErrors).length === 0 && (
            <div className="mt-5">
              <Alert tone="error">{error.message}</Alert>
            </div>
          )}
          <div className="mt-6 grid gap-5 sm:grid-cols-2">
            <Field label="Hospital name" htmlFor="edit-name" error={error?.fieldErrors.name && 'Enter the hospital name.'}>
              <input
                id="edit-name"
                value={name}
                onChange={(event) => {
                  setName(event.target.value)
                  setError((current) => clearFieldError(current, 'name'))
                }}
                maxLength={200}
                aria-invalid={Boolean(error?.fieldErrors.name)}
                className={inputClass}
              />
            </Field>
            <Field label="District" htmlFor="edit-district">
              <select id="edit-district" value={district} onChange={(event) => setDistrict(event.target.value)} className={inputClass}>
                {DISTRICTS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="mt-6 flex justify-end gap-3">
            <button type="button" onClick={props.onCancel} className={buttonClass('secondary')}>
              Cancel
            </button>
            <button type="submit" disabled={saving} className={buttonClass()}>
              {saving ? 'Saving…' : 'Save changes'}
            </button>
          </div>
        </fieldset>
      </form>
    </Card>
  )
}
