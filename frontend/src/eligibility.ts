import { parseDate } from './dates.ts'

export const MONTHS_BETWEEN_DONATIONS = 4

/** The first day a donor can be matched again, by the server's rule: 31 October gives 1 March, not 3 March. */
export function nextDonationDate(lastDonation: string): Date {
  const last = parseDate(lastDonation)
  const next = new Date(last.getFullYear(), last.getMonth() + MONTHS_BETWEEN_DONATIONS, last.getDate())
  return next.getDate() === last.getDate() ? next : new Date(next.getFullYear(), next.getMonth(), 1)
}
