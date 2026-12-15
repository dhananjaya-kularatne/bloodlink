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

export function personName(person: { givenName: string | null; familyName: string | null; email: string | null }) {
  return [person.givenName, person.familyName].filter(Boolean).join(' ') || person.email || 'Unnamed account'
}
