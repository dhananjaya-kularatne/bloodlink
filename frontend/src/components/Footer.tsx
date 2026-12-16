import type { ReactNode } from 'react'
import { useThunderID } from '@thunderid/react'
import { Link } from 'react-router'
import { goToSignUp } from '../auth/signUp.ts'
import { config } from '../config.ts'
import HospitalContact from './HospitalContact.tsx'
import Logo from './Logo.tsx'

const linkClass = 'transition hover:text-white'

const YEAR = new Date().getFullYear()

function FooterColumn({ heading, children }: { heading: string; children: ReactNode }) {
  return (
    <div>
      <h2 className="text-sm font-bold">{heading}</h2>
      <ul className="mt-5 space-y-3 text-sm text-brand-100">{children}</ul>
    </div>
  )
}

export default function Footer() {
  const { isSignedIn, signIn } = useThunderID()
  // Signed-in people see their dashboard at /, so the information page lives at /about for them.
  const info = isSignedIn ? '/about' : '/'

  const sections = [
    { label: 'How it works', hash: 'how-it-works' },
    { label: 'For donors', hash: 'for-donors' },
    { label: 'For hospitals', hash: 'for-hospitals' },
    { label: 'Blood compatibility', hash: 'compatibility' },
  ]
  const help = [
    { label: 'FAQs', hash: 'faqs' },
    { label: 'Who sees my number?', hash: 'faq-phone-number' },
    { label: 'How hospitals join', hash: 'faq-hospitals-join' },
    { label: 'Who can donate?', hash: 'faq-who-can-register' },
  ]

  return (
    <footer className="bg-brand-dark text-white">
      <div className="mx-auto grid max-w-7xl gap-12 px-6 py-16 md:grid-cols-[1.4fr_1fr_1fr_1fr]">
        <div>
          <Logo inverted />
          <p className="mt-5 max-w-sm text-sm leading-relaxed text-brand-100">
            BloodLink connects hospital blood banks in Sri Lanka with voluntary donors who are
            compatible, nearby and eligible to give.
          </p>
          {(config.contactEmail || config.contactPhone) && (
            <div className="mt-6">
              <h2 className="mb-3 text-sm font-bold">Hospital enquiries</h2>
              <HospitalContact dark />
            </div>
          )}
        </div>
        <FooterColumn heading="Platform">
          {sections.map((link) => (
            <li key={link.hash}>
              <Link to={`${info}#${link.hash}`} className={linkClass}>{link.label}</Link>
            </li>
          ))}
        </FooterColumn>
        <FooterColumn heading="Help">
          {help.map((link) => (
            <li key={link.hash}>
              <Link to={`${info}#${link.hash}`} className={linkClass}>{link.label}</Link>
            </li>
          ))}
        </FooterColumn>
        <FooterColumn heading="Get started">
          {isSignedIn ? (
            <li>
              <Link to="/" className={linkClass}>Your dashboard</Link>
            </li>
          ) : (
            <>
              <li>
                <button type="button" onClick={goToSignUp} className={linkClass}>Become a donor</button>
              </li>
              <li>
                <button type="button" onClick={() => signIn()} className={linkClass}>Sign in</button>
              </li>
              <li>
                <Link to="/#faq-hospitals-join" className={linkClass}>Register a hospital</Link>
              </li>
            </>
          )}
        </FooterColumn>
      </div>
      <div className="border-t border-white/15">
        <div className="mx-auto flex max-w-7xl flex-col gap-2 px-6 py-6 text-xs text-brand-100 sm:flex-row sm:justify-between">
          <p>© {YEAR} BloodLink. All rights reserved.</p>
          <p>BloodLink does not give medical advice. Hospital staff confirm eligibility before every donation.</p>
        </div>
      </div>
    </footer>
  )
}
