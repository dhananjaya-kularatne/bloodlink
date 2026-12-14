import Logo from './Logo.tsx'

const COLUMNS = [
  {
    heading: 'Platform',
    links: [
      { label: 'How it works', href: '/#how-it-works' },
      { label: 'For donors', href: '/#for-donors' },
      { label: 'For hospitals', href: '/#for-hospitals' },
      { label: 'Blood compatibility', href: '/#compatibility' },
    ],
  },
  {
    heading: 'Help',
    links: [
      { label: 'FAQs', href: '/#faqs' },
      { label: 'Who sees my number?', href: '/#faqs' },
      { label: 'How hospitals join', href: '/#faqs' },
    ],
  },
  {
    heading: 'Project',
    links: [
      { label: 'Source code on GitHub', href: 'https://github.com/dhananjaya-kularatne/bloodlink' },
      { label: 'Illustrations by unDraw', href: 'https://undraw.co' },
    ],
  },
]

export default function Footer() {
  return (
    <footer className="bg-brand-dark text-white">
      <div className="mx-auto grid max-w-7xl gap-12 px-6 py-16 md:grid-cols-[1.4fr_1fr_1fr_1fr]">
        <div>
          <Logo inverted />
          <p className="mt-5 max-w-sm text-sm leading-relaxed text-brand-100">
            BloodLink connects hospital blood banks in Sri Lanka with voluntary donors who are
            compatible, nearby and eligible to give.
          </p>
        </div>
        {COLUMNS.map((column) => (
          <div key={column.heading}>
            <h2 className="text-sm font-bold">{column.heading}</h2>
            <ul className="mt-5 space-y-3 text-sm text-brand-100">
              {column.links.map((link) => (
                <li key={link.label}>
                  <a href={link.href} className="transition hover:text-white">
                    {link.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </div>
      <div className="border-t border-white/15">
        <div className="mx-auto flex max-w-7xl flex-col gap-2 px-6 py-6 text-xs text-brand-100 sm:flex-row sm:justify-between">
          <p>© 2026 BloodLink. A portfolio project with demonstration data.</p>
          <p>Not a medical service. Hospital staff confirm eligibility at the time of donation.</p>
        </div>
      </div>
    </footer>
  )
}
