import type { BloodGroup } from './api/types.ts'

export const BLOOD_GROUPS: { value: BloodGroup; label: string }[] = [
  { value: 'O_NEG', label: 'O−' },
  { value: 'O_POS', label: 'O+' },
  { value: 'A_NEG', label: 'A−' },
  { value: 'A_POS', label: 'A+' },
  { value: 'B_NEG', label: 'B−' },
  { value: 'B_POS', label: 'B+' },
  { value: 'AB_NEG', label: 'AB−' },
  { value: 'AB_POS', label: 'AB+' },
]

// Sri Lanka's 25 districts, keyed by the API's enum names.
export const DISTRICTS: { value: string; label: string }[] = [
  'Ampara', 'Anuradhapura', 'Badulla', 'Batticaloa', 'Colombo', 'Galle', 'Gampaha', 'Hambantota',
  'Jaffna', 'Kalutara', 'Kandy', 'Kegalle', 'Kilinochchi', 'Kurunegala', 'Mannar', 'Matale', 'Matara',
  'Monaragala', 'Mullaitivu', 'Nuwara Eliya', 'Polonnaruwa', 'Puttalam', 'Ratnapura', 'Trincomalee',
  'Vavuniya',
].map((label) => ({ value: label.toUpperCase().replace(' ', '_'), label }))

export function bloodGroupLabel(value: BloodGroup): string {
  return BLOOD_GROUPS.find((group) => group.value === value)?.label ?? value
}

export function districtLabel(value: string): string {
  return DISTRICTS.find((district) => district.value === value)?.label ?? value
}

type Named = { givenName: string | null; familyName: string | null }

/** The account's name, or an empty string. Never falls back to the email. */
export function fullName(person: Named): string {
  return [person.givenName, person.familyName].filter(Boolean).join(' ')
}

export function personName(person: Named): string {
  return fullName(person) || 'Name not provided'
}
