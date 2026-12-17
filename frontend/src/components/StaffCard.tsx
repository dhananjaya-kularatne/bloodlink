import { type FormEvent, useState } from 'react'
import { toApiError, useApi } from '../api/client.ts'
import type { Member } from '../api/types.ts'
import { useResource } from '../api/useResource.ts'
import { fullName, personName } from '../labels.ts'
import Avatar from './Avatar.tsx'
import Icon from './Icon.tsx'
import { buttonClass, inputClass } from './styles.ts'
import { Alert, Card, Field } from './ui.tsx'

const ROLE_LABELS: Record<string, string> = { hospital_admin: 'Admin', hospital_staff: 'Staff' }

type HospitalRole = 'hospital_staff' | 'hospital_admin'

/** A hospital's accounts, with a form to add more by email and role. Used by platform and hospital admins. */
export default function StaffCard(props: {
  path: string
  hint: string
  emptyText: string
  canRemove: (member: Member) => boolean
  defaultRole: HospitalRole
}) {
  const { post, remove } = useApi()
  const { state, setData, reload } = useResource<Member[]>(props.path)
  const [email, setEmail] = useState('')
  const [role, setRole] = useState<HospitalRole>(props.defaultRole)
  const [linking, setLinking] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  // The member whose remove button was clicked once; a second click confirms.
  const [confirming, setConfirming] = useState<string | null>(null)

  const members = state.status === 'ready' ? state.data : []

  const link = async (event: FormEvent) => {
    event.preventDefault()
    setLinking(true)
    setError(null)
    setNotice(null)
    try {
      const member = await post<Member>(props.path, { email: email.trim(), role })
      setData([...members.filter((m) => m.id !== member.id), member])
      setNotice(
        `${fullName(member) || member.email} is now ${role === 'hospital_admin' ? 'an admin' : 'staff'} here. It takes effect the next time they sign in.`,
      )
      setEmail('')
    } catch (caught) {
      const apiError = toApiError(caught)
      setError(apiError.fieldErrors.email ? 'Enter a valid email address.' : apiError.message)
    } finally {
      setLinking(false)
    }
  }

  const unlink = async (member: Member) => {
    setConfirming(null)
    setError(null)
    setNotice(null)
    try {
      await remove(`${props.path}/${member.id}`)
      setData(members.filter((m) => m.id !== member.id))
      setNotice(`${fullName(member) || member.email} was removed from this hospital.`)
    } catch (caught) {
      setError(toApiError(caught).message)
    }
  }

  return (
    <Card>
      <div className="flex items-center justify-between">
        <h2 className="font-bold">Staff accounts</h2>
        {state.status === 'ready' && <span className="text-sm text-muted">{members.length} {members.length === 1 ? 'member' : 'members'}</span>}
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
          <p className="mt-4 rounded-xl bg-brand-50 p-4 text-sm text-muted">{props.emptyText}</p>
        ) : (
          <ul className="mt-4 divide-y divide-line">
            {members.map((member) => (
              <li key={member.id} className="flex flex-wrap items-center gap-3 py-3">
                <Avatar name={fullName(member)} />
                <div className="min-w-0 flex-1">
                  <p className="flex items-center gap-2 text-sm font-semibold">
                    <span className="truncate">{personName(member)}</span>
                    <span className="shrink-0 rounded-full bg-brand-50 px-2 py-0.5 text-xs font-semibold text-brand ring-1 ring-brand-200">
                      {member.role ? ROLE_LABELS[member.role] : 'No role'}
                    </span>
                  </p>
                  {member.username && <p className="truncate text-sm font-medium text-ink/80">{member.username}</p>}
                  <p className="text-sm break-all text-muted">{member.email}</p>
                </div>
                {props.canRemove(member) &&
                  (confirming === member.id ? (
                    <span className="flex basis-full items-center justify-end gap-1.5">
                      <span className="mr-auto text-sm text-muted">Remove from this hospital?</span>
                      <button
                        type="button"
                        onClick={() => unlink(member)}
                        className="rounded-lg bg-brand px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-brand-dark"
                      >
                        Remove
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirming(null)}
                        className="rounded-lg px-3 py-1.5 text-xs font-semibold text-muted ring-1 ring-line transition hover:bg-brand-50"
                      >
                        Keep
                      </button>
                    </span>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setConfirming(member.id)}
                      aria-label={`Remove ${fullName(member) || member.email} from this hospital`}
                      className="rounded-lg p-2 text-muted transition hover:bg-brand-50 hover:text-brand"
                    >
                      <Icon name="trash" className="size-4" />
                    </button>
                  ))}
              </li>
            ))}
          </ul>
        ))}

      <form onSubmit={link} noValidate className="mt-6 border-t border-line pt-6">
        <Field label="Add someone by email" htmlFor="member-email" hint={props.hint}>
          {/* The email gets at least 18rem; the role and Add button move to the next line when it can't. */}
          <div className="flex flex-wrap gap-2">
            <input
              id="member-email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="name@hospital.lk"
              className={`${inputClass} min-w-0 flex-[1_1_18rem]`}
            />
            <select
              aria-label="Role"
              value={role}
              onChange={(event) => setRole(event.target.value as HospitalRole)}
              className={`${inputClass} min-w-0 flex-1 sm:w-32 sm:flex-none`}
            >
              <option value="hospital_staff">Staff</option>
              <option value="hospital_admin">Admin</option>
            </select>
            <button type="submit" disabled={linking || !email.trim()} className={buttonClass()}>
              {linking ? 'Adding…' : 'Add'}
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
