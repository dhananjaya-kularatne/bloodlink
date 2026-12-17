// Tailwind class lists shared by forms and buttons on the signed-in pages.

export const inputClass =
  'w-full rounded-lg border border-line bg-white px-3.5 py-2.5 text-[15px] text-ink shadow-xs transition placeholder:text-muted/60 focus:border-brand focus:ring-4 focus:ring-brand-100 focus:outline-none disabled:opacity-60 aria-[invalid=true]:border-error'

const BUTTON_STYLES = {
  primary: 'bg-brand text-white shadow-sm shadow-brand/30 hover:bg-brand-dark',
  secondary: 'border border-line bg-white text-ink hover:border-brand-200 hover:bg-brand-50',
  quiet: 'text-brand hover:bg-brand-50',
}

export function buttonClass(variant: keyof typeof BUTTON_STYLES = 'primary') {
  return `inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2.5 text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-60 ${BUTTON_STYLES[variant]}`
}
