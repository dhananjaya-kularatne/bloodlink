import type { BloodRequest, RequestStatus } from './api/types.ts'
import { bloodGroupLabel } from './labels.ts'

// Shared by the request list and the request page.

export const REQUEST_STATUS_STYLES: Record<RequestStatus, { label: string; className: string }> = {
  OPEN: { label: 'Open', className: 'bg-info/10 text-info' },
  FULFILLED: { label: 'Fulfilled', className: 'bg-success/10 text-success' },
  CANCELLED: { label: 'Cancelled', className: 'bg-quiet/10 text-quiet' },
  EXPIRED: { label: 'Expired', className: 'bg-quiet/10 text-quiet' },
}

/** The API's order for a hospital's requests: open first, urgent first, then the earliest needed-by date. */
export function byPriority(a: BloodRequest, b: BloodRequest): number {
  const open = Number(b.status === 'OPEN') - Number(a.status === 'OPEN')
  if (open !== 0) return open
  if (a.status === 'OPEN') {
    const urgent = Number(b.urgency === 'URGENT') - Number(a.urgency === 'URGENT')
    if (urgent !== 0) return urgent
    if (a.neededBy !== b.neededBy) return a.neededBy < b.neededBy ? -1 : 1
  }
  return b.createdAt.localeCompare(a.createdAt)
}

// A deactivated hospital's open requests are paused, so donors aren't being matched.
export function matchedText(count: number, paused = false): string {
  if (count === 0) return paused ? 'Paused while your hospital is deactivated' : 'No eligible donors yet'
  return count === 1 ? '1 donor matched' : `${count} donors matched`
}

/** "2 units of O−" */
export function requestTitle(request: BloodRequest): string {
  return `${request.unitsNeeded} ${request.unitsNeeded === 1 ? 'unit' : 'units'} of ${bloodGroupLabel(request.bloodGroup)}`
}

/** "+94 77 123 4567" from "+94771234567". */
export function formatPhone(phone: string): string {
  const match = phone.match(/^\+94(\d{2})(\d{3})(\d{4})$/)
  return match ? `+94 ${match[1]} ${match[2]} ${match[3]}` : phone
}
