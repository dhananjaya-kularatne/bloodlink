const ROLE_LABELS: Record<string, string> = {
  platform_admin: 'Platform administrator',
  hospital_admin: 'Hospital administrator',
  hospital_staff: 'Hospital staff',
}

/** Users with none of the staff roles are donors. */
export function roleLabel(roles: string[]): string {
  const known = roles.filter((role) => role in ROLE_LABELS)
  return known.length > 0 ? known.map((role) => ROLE_LABELS[role]).join(', ') : 'Donor'
}
