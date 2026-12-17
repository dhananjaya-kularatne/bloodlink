import { type FormEvent, useRef, useState } from 'react'
import { ApiError, clearFieldError, toApiError, useApi } from '../api/client.ts'
import type { BloodGroup, DonorProfile } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { useProfile } from '../auth/useProfile.ts'
import donorCheckup from '../assets/illustrations/donor-checkup.svg'
import BloodGroupPicker from '../components/BloodGroupPicker.tsx'
import Icon from '../components/Icon.tsx'
import { buttonClass, inputClass } from '../components/styles.ts'
import { Alert, Card, Field, LoadError, LoadingCards, PageHeader, PageShell } from '../components/ui.tsx'
import { useScrollToFirstError } from '../components/useScrollToFirstError.ts'
import { formatDate, isoDate, parseDate } from '../dates.ts'
import { nextDonationDate } from '../eligibility.ts'
import { DISTRICTS } from '../labels.ts'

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
  const available = profile?.available ?? draftAvailable
  const waitingUntil = waitEnd(profile)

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
              waitingUntil={waitingUntil}
              draftAvailable={draftAvailable}
              onDraftChange={setDraftAvailable}
              onChanged={setData}
            />
            <EligibilityCard profile={profile} available={available} waitingUntil={waitingUntil} />
            <Card>
              <span className="flex size-12 items-center justify-center rounded-2xl bg-brand-100 text-brand">
                <Icon name="lock" className="size-6" />
              </span>
              <h2 className="mt-5 font-bold">Who can see this</h2>
              <p className="mt-2 text-sm text-muted">
                Only you. Hospitals see nothing about you when you are matched. If you accept a request, that
                hospital sees your name, phone number and blood group. Your district and date of birth stay private.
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
  const [name, setName] = useState(props.profile?.fullName ?? '')
  // Asked only when the account itself has no name, since hospitals see the name after the donor accepts.
  const account = useProfile()
  const askName = Boolean(props.profile?.fullName) || (account !== null && !account.givenName && !account.familyName)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const [limits] = useState(() => ({ latestBirth: yearsAgo(16), today: isoDate(new Date()) }))

  const fieldError = (name: string) => error?.fieldErrors[name]
  const edited = (name: string) => setError((current) => clearFieldError(current, name))
  const formRef = useRef<HTMLFormElement>(null)
  useScrollToFirstError(formRef, error)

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
        fullName: name.trim() || null,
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
      <form ref={formRef} onSubmit={submit} noValidate>
        {/* Locked while saving, so the reply's errors always match what was sent. */}
        <fieldset disabled={saving} className="min-w-0">
          {!props.profile && (
            <div className="mb-8 flex items-center gap-6 rounded-2xl bg-brand-50 p-5">
              <img src={donorCheckup} alt="" className="hidden h-24 w-auto sm:block" />
              <p className="text-sm text-ink/80">
                Fill this in once. You can change any detail later, and switch availability off whenever you need a
                break.
              </p>
            </div>
          )}

          {askName && (
            <div className="mb-6">
              <Field
                label="Your name"
                htmlFor="donor-name"
                error={fieldError('fullName') && 'Enter your name.'}
                hint={
                  props.profile?.fullName
                    ? 'A hospital sees this name only after you accept its request.'
                    : 'Your account has no name. A hospital sees this name only after you accept its request.'
                }
              >
                <input
                  id="donor-name"
                  type="text"
                  autoComplete="name"
                  maxLength={255}
                  value={name}
                  onChange={(event) => {
                    setName(event.target.value)
                    edited('fullName')
                  }}
                  aria-invalid={Boolean(fieldError('fullName'))}
                  className={inputClass}
                />
              </Field>
            </div>
          )}

          <BloodGroupPicker
            label="Blood group"
            value={bloodGroup}
            onChange={(value) => {
              setBloodGroup(value)
              edited('bloodGroup')
            }}
            error={fieldError('bloodGroup') && 'Choose your blood group.'}
            hint="It is on your donor card or a past blood test."
          />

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
            <Field
              label="Mobile number"
              htmlFor="donor-phone"
              error={fieldError('phone') && (phone.trim() ? fieldError('phone') : 'Enter your mobile number.')}
              hint="A Sri Lankan mobile number, for example 077 123 4567.">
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

          {error && Object.keys(error.fieldErrors).length === 0 && (
            <div className="mt-8">
              <Alert tone="error">{error.message}</Alert>
            </div>
          )}
          <div className="mt-8 flex justify-end border-t border-line pt-6">
            <button type="submit" disabled={saving} className={buttonClass()}>
              {saving ? 'Saving…' : props.profile ? 'Save changes' : 'Create profile'}
            </button>
          </div>
        </fieldset>
      </form>
    </Card>
  )
}

// The day a donor still in the 4-month wait can be matched again; null once the wait is over.
function waitEnd(profile: DonorProfile | null): Date | null {
  if (!profile?.lastDonationDate) return null
  const next = nextDonationDate(profile.lastDonationDate)
  return next > new Date() ? next : null
}

function AvailabilityCard(props: {
  profile: DonorProfile | null
  waitingUntil: Date | null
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
            {!available
              ? 'You won’t be matched with any requests until you switch this on.'
              : props.waitingUntil
                ? `You will be matched with requests near you again from ${formatDate(props.waitingUntil)}.`
                : 'You will be matched with requests near you.'}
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
function EligibilityCard({ profile, available, waitingUntil }: { profile: DonorProfile | null; available: boolean; waitingUntil: Date | null }) {
  const [today] = useState(() => new Date())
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
      text: waitingUntil
        ? available
          ? `You can be matched again from ${formatDate(waitingUntil)}.`
          : `Your waiting period ends on ${formatDate(waitingUntil)}. Availability is off.`
        : available
          ? 'You can be matched now.'
          : 'Your waiting period is over, but availability is off.',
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
