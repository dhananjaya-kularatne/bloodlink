import { config } from '../config.ts'
import Icon from './Icon.tsx'

// Keeps only digits and + so the link dials on every phone.
const tel = (phone: string) => `tel:${phone.replace(/[^\d+]/g, '')}`

/** The BloodLink team's email and phone, for hospitals that want to join. */
export default function HospitalContact({ dark = false }: { dark?: boolean }) {
  const { contactEmail, contactPhone } = config
  if (!contactEmail && !contactPhone) return null

  const link = dark
    ? 'inline-flex items-center gap-2 text-brand-100 transition hover:text-white'
    : 'inline-flex items-center gap-2 font-semibold text-brand transition hover:text-brand-dark'

  return (
    <ul className="flex flex-col gap-2 text-sm">
      {contactEmail && (
        <li>
          <a href={`mailto:${contactEmail}`} className={`${link} break-all`}>
            <Icon name="mail" className="size-4 shrink-0" />
            {contactEmail}
          </a>
        </li>
      )}
      {contactPhone && (
        <li>
          <a href={tel(contactPhone)} className={link}>
            <Icon name="phone" className="size-4 shrink-0" />
            {contactPhone}
          </a>
        </li>
      )}
    </ul>
  )
}
