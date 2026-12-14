import { type FormEvent, useState } from 'react'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { BloodGroup, DonorProfile } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import donorCheckup from '../assets/illustrations/donor-checkup.svg'
import Icon from '../components/Icon.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, PageHeader, PageShell } from '../components/ui.tsx'
import { BLOOD_GROUPS, DISTRICTS } from '../labels.ts'

const DATE_FORMAT: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long', year: 'numeric' }

function isoDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

// Reads YYYY-MM-DD as a local date, not as midnight UTC.
function parseDate(value: string): Date {
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day)
}

function yearsAgo(years: number): string {
  const date = new Date()
  date.setFullYear(date.getFullYear() - years)
  return isoDate(date)
}

// The API stores +947XXXXXXXX; donors usually type 07X XXX XXXX.
function localPhone(phone: string): string {
  return phone.startsWith('+94') ? `0${phone.slice(3)}` : phone
}

/** Donors: their own profile, used to match them with nearby requests. */
export default function DonorProfilePage() {
  const { state, setData, reload } = useResource<DonorProfile>('/donors/me')
  const [draftAvailable, setDraftAvailable] = useState(true)
  const [saved, setSaved] = useState(false)

  // A 404 just means the donor has not created a profile yet.
  const isNew = state.status === 'error' && state.error.status === 404
  const profile = state.status === 'ready' ? state.data : null

  return (
    <PageShell>
      <PageHeader
        eyebrow="Donor"
        title={isNew ? 'Create your donor profile' : 'My donor profile'}
        text="Hospitals near you are matched with donors by blood group and district. Keep these details up to date."
      />

      {state.status === 'loading' && <LoadingCards label="Loading your profile" />}
      {state.status === 'error' && !isNew && <LoadError error={state.error} onRetry={reload} what="your profile" />}

      {(profile || isNew) && (
        <div className="mt-8 grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
          <div className="space-y-6">
            {saved && <Alert tone="success">Your donor profile is saved.</Alert>}
            <ProfileForm
              profile={profile}
              available={profile?.available ?? draftAvailable}
              onSaved={(updated) => {
                setData(updated)
                setSaved(true)
              }}
            />
          </div>
          <div className="space-y-6 lg:sticky lg:top-28">
            <AvailabilityCard
              profile={profile}
              draftAvailable={draftAvailable}
              onDraftChange={setDraftAvailable}
              onChanged={setData}
            />
            <EligibilityCard profile={profile} />
            <Card>
              <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
                <Icon name="lock" className="size-6" />
              </span>
              <h2 className="mt-5 font-bold">Who can see this</h2>
              <p className="mt-2 text-sm text-muted">
                Only you. Hospitals see your blood group and district when you are matched, and your name and
                phone number only after you accept their request.
              </p>
            </Card>
          </div>
        </div>
      )}
    </PageShell>
  )
}

function ProfileForm(props: { profile: DonorProfile | null; available: boolean; onSaved: (profile: DonorProfile) => void }) {
  const { put } = useApi()
  const [bloodGroup, setBloodGroup] = useState<BloodGroup | ''>(props.profile?.bloodGroup ?? '')
  const [district, setDistrict] = useState(props.profile?.district ?? '')
  const [phone, setPhone] = useState(props.profile ? localPhone(props.profile.phone) : '')
  const [dateOfBirth, setDateOfBirth] = useState(props.profile?.dateOfBirth ?? '')
  const [lastDonationDate, setLastDonationDate] = useState(props.profile?.lastDonationDate ?? '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const [limits] = useState(() => ({ latestBirth: yearsAgo(16), today: isoDate(new Date()) }))

  const fieldError = (name: string) => error?.fieldErrors[name]
  const edited = (name: string) => setError((current) => clearFieldError(current, name))

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      const saved = await put<DonorProfile>('/donors/me', {
        bloodGroup: bloodGroup || null,
        district: district || null,
        phone: phone.replace(/[\s-]/g, ''),
        dateOfBirth: dateOfBirth || null,
        lastDonationDate: lastDonationDate || null,
        available: props.available,
      })
      props.onSaved(saved)
    } catch (caught) {
      setError(toApiError(caught))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card>
      <form onSubmit={submit} noValidate>
        {!props.profile && (
          <div className="mb-8 flex items-center gap-6 rounded-2xl bg-brand-50 p-5">
            <img src={donorCheckup} alt="" className="hidden h-24 w-auto sm:block" />
            <p className="text-sm text-ink/80">
              Fill this in once. You can change any detail later, and switch availability off whenever you need a
              break.
            </p>
          </div>
        )}
        {error && Object.keys(error.fieldErrors).length === 0 && (
          <div className="mb-6">
            <Alert tone="error">{error.message}</Alert>
          </div>
        )}

        <fieldset>
          <legend className="text-sm font-semibold">Blood group</legend>
          <div role="radiogroup" className="mt-2 grid grid-cols-4 gap-2 sm:grid-cols-8">
            {BLOOD_GROUPS.map((group) => {
              const checked = bloodGroup === group.value
              return (
                <button
                  key={group.value}
                  type="button"
                  role="radio"
                  aria-checked={checked}
                  onClick={() => {
                    setBloodGroup(group.value)
                    edited('bloodGroup')
                  }}
                  className={`rounded-xl py-3 text-lg font-extrabold ring-1 transition ${
                    checked
                      ? 'bg-brand text-white shadow-sm shadow-brand/30 ring-brand'
                      : 'bg-white text-ink ring-line hover:bg-brand-50 hover:ring-brand-200'
                  }`}
                >
                  {group.label}
                </button>
              )
            })}
          </div>
          {fieldError('bloodGroup') ? (
            <p className="mt-1.5 text-sm font-medium text-error">Choose your blood group.</p>
          ) : (
            <p className="mt-1.5 text-sm text-muted">It is on your donor card or a past blood test.</p>
          )}
        </fieldset>

        <div className="mt-6 grid gap-5 sm:grid-cols-2">
          <Field label="District" htmlFor="donor-district" error={fieldError('district') && 'Choose your district.'} hint="Where you live or work, so nearby hospitals can reach you.">
            <select
              id="donor-district"
              value={district}
              onChange={(event) => {
                setDistrict(event.target.value)
                edited('district')
              }}
              aria-invalid={Boolean(fieldError('district'))}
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
          <Field label="Mobile number" htmlFor="donor-phone" error={fieldError('phone')} hint="A Sri Lankan mobile number, such as 077 123 4567.">
            <input
              id="donor-phone"
              type="tel"
              inputMode="tel"
              autoComplete="tel"
              value={phone}
              onChange={(event) => {
                setPhone(event.target.value)
                edited('phone')
              }}
              placeholder="077 123 4567"
              aria-invalid={Boolean(fieldError('phone'))}
              className={inputClass}
            />
          </Field>
          <Field label="Date of birth" htmlFor="donor-dob" error={fieldError('dateOfBirth') && 'Enter your date of birth.'}>
            <input
              id="donor-dob"
              type="date"
              value={dateOfBirth}
              max={limits.latestBirth}
              onChange={(event) => {
                setDateOfBirth(event.target.value)
                edited('dateOfBirth')
              }}
              aria-invalid={Boolean(fieldError('dateOfBirth'))}
              className={inputClass}
            />
          </Field>
          <Field
            label="Last donation (optional)"
            htmlFor="donor-last"
            error={fieldError('lastDonationDate') && 'This date can’t be in the future.'}
            hint="Leave empty if you have never donated."
          >
            <input
              id="donor-last"
              type="date"
              value={lastDonationDate}
              max={limits.today}
              onChange={(event) => {
                setLastDonationDate(event.target.value)
                edited('lastDonationDate')
              }}
              aria-invalid={Boolean(fieldError('lastDonationDate'))}
              className={inputClass}
            />
          </Field>
        </div>

        <div className="mt-8 flex justify-end border-t border-line pt-6">
          <button type="submit" disabled={saving} className={buttonClass()}>
            {saving ? 'Saving…' : props.profile ? 'Save changes' : 'Create profile'}
          </button>
        </div>
      </form>
    </Card>
  )
}

function AvailabilityCard(props: {
  profile: DonorProfile | null
  draftAvailable: boolean
  onDraftChange: (available: boolean) => void
  onChanged: (profile: DonorProfile) => void
}) {
  const { put } = useApi()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const available = props.profile?.available ?? props.draftAvailable

  const toggle = async () => {
    if (!props.profile) {
      props.onDraftChange(!available)
      return
    }
    setSaving(true)
    setError(null)
    try {
      props.onChanged(await put<DonorProfile>('/donors/me/availability', { available: !available }))
    } catch (caught) {
      setError(toApiError(caught).message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card>
      <div className="flex items-start justify-between gap-4">
        <div>
          <h2 id="availability-label" className="font-bold">
            Available to donate
          </h2>
          <p className="mt-1 text-sm text-muted">
            {available
              ? 'You will be matched with requests near you.'
              : 'You won’t be matched with any requests until you switch this on.'}
          </p>
        </div>
        <button
          type="button"
          role="switch"
          aria-checked={available}
          aria-labelledby="availability-label"
          onClick={toggle}
          disabled={saving}
          className={`relative mt-1 inline-flex h-7 w-12 shrink-0 rounded-full transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand disabled:opacity-60 ${
            available ? 'bg-success' : 'bg-quiet/30'
          }`}
        >
          <span
            className={`absolute top-1 size-5 rounded-full bg-white shadow transition-all ${available ? 'left-6' : 'left-1'}`}
          />
        </button>
      </div>
      {!props.profile && <p className="mt-3 text-xs text-muted">This is saved with your profile.</p>}
      {error && (
        <div className="mt-4">
          <Alert tone="error">{error}</Alert>
        </div>
      )}
    </Card>
  )
}

/** Shows the matching rules that apply to this donor, worked out from their saved dates. */
function EligibilityCard({ profile }: { profile: DonorProfile | null }) {
  const [today] = useState(() => new Date())
  let nextDonation: Date | null = null
  if (profile?.lastDonationDate) {
    nextDonation = parseDate(profile.lastDonationDate)
    nextDonation.setMonth(nextDonation.getMonth() + 4)
  }
  let age: number | null = null
  if (profile) {
    const born = parseDate(profile.dateOfBirth)
    age = today.getFullYear() - born.getFullYear()
    if (today < new Date(today.getFullYear(), born.getMonth(), born.getDate())) age -= 1
  }

  const rows = [
    {
      icon: 'calendar' as const,
      title: 'Four months between donations',
      text:
        nextDonation && nextDonation > today
          ? `You can be matched again from ${nextDonation.toLocaleDateString('en-GB', DATE_FORMAT)}.`
          : 'You can be matched now.',
    },
    {
      icon: 'user' as const,
      title: 'Aged 18 to 60',
      text:
        age === null
          ? 'Worked out from your date of birth.'
          : age < 18 || age > 60
            ? `You are ${age}, so you won’t be matched for now.`
            : `You are ${age}, so you can be matched.`,
    },
  ]

  return (
    <Card>
      <h2 className="font-bold">When you are matched</h2>
      <ul className="mt-4 space-y-4">
        {rows.map((row) => (
          <li key={row.title} className="flex gap-3">
            <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand">
              <Icon name={row.icon} className="size-4" />
            </span>
            <div>
              <p className="text-sm font-semibold">{row.title}</p>
              <p className="text-sm text-muted">{row.text}</p>
            </div>
          </li>
        ))}
      </ul>
      <p className="mt-5 border-t border-line pt-4 text-xs text-muted">
        Medical staff always make the final decision at the time of donation.
      </p>
    </Card>
  )
}
