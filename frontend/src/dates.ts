// The API sends dates as YYYY-MM-DD with no time zone, so they are handled as local calendar dates.

const DATE_FORMAT: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long', year: 'numeric' }

export function isoDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

// Reads YYYY-MM-DD as a local date, not as midnight UTC.
export function parseDate(value: string): Date {
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day)
}

/** "12 April 1995" from a YYYY-MM-DD string or a Date. */
export function formatDate(value: string | Date): string {
  return (typeof value === 'string' ? parseDate(value) : value).toLocaleDateString('en-GB', DATE_FORMAT)
}
