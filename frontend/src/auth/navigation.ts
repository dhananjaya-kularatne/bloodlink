import { isDonor, isHospitalUser } from './roles.ts'

/** The pages a signed-in user can open, by role. */
export function appLinks(roles: string[]): { label: string; to: string }[] {
  const links = [{ label: 'Dashboard', to: '/' }]
  if (roles.includes('platform_admin')) links.push({ label: 'Hospitals', to: '/hospitals' })
  if (isHospitalUser(roles)) {
    links.push({ label: 'Blood requests', to: '/requests' }, { label: 'My hospital', to: '/my-hospital' })
  }
  if (isDonor(roles)) {
    links.push(
      { label: 'Requests for you', to: '/matches' },
      { label: 'My donations', to: '/donations' },
      { label: 'My profile', to: '/profile' },
    )
  }
  return links
}
