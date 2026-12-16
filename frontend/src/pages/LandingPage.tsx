import { useThunderID } from '@thunderid/react'
import { Link } from 'react-router'
import { goToSignUp } from '../auth/signUp.ts'
import donorCheckup from '../assets/illustrations/donor-checkup.svg'
import hospitalStaff from '../assets/illustrations/hospital-staff.svg'
import medicalTeam from '../assets/illustrations/medical-team.svg'
import HospitalContact from '../components/HospitalContact.tsx'
import Icon, { type IconName } from '../components/Icon.tsx'
import { config } from '../config.ts'

const hasContact = Boolean(config.contactEmail || config.contactPhone)

const TRUST_POINTS: { icon: IconName; label: string }[] = [
  { icon: 'shieldCheck', label: 'Secure sign-in' },
  { icon: 'zap', label: 'Instant matching' },
  { icon: 'lock', label: 'Private until you accept' },
]

const FACTS: { icon: IconName; value: string; label: string }[] = [
  { icon: 'droplet', value: '8', label: 'Blood groups matched' },
  { icon: 'mapPin', value: '25', label: 'Districts in Sri Lanka' },
  { icon: 'calendar', value: '4 months', label: 'Between donations' },
  { icon: 'users', value: '18–60', label: 'Donor age range' },
]

const STEPS: { icon: IconName; title: string; text: string }[] = [
  {
    icon: 'userPlus',
    title: 'Create an account',
    text: 'Donors register with their blood group and district in a few minutes.',
  },
  {
    icon: 'clipboard',
    title: 'Hospital posts a request',
    text: 'Blood bank staff enter the blood group, units, district and urgency.',
  },
  {
    icon: 'bell',
    title: 'Matching donors see it',
    text: 'Only compatible, available and eligible donors nearby get the request in BloodLink.',
  },
  {
    icon: 'heartPulse',
    title: 'Donor accepts and gives',
    text: 'The hospital gets the donor’s number and confirms the donation.',
  },
]

const DONOR_POINTS = [
  'Register once with your blood group and district',
  'Turn availability off whenever you need a break',
  'Accept or decline each request in one tap',
  'Your phone number stays private until you accept',
]

const HOSPITAL_POINTS = [
  'Post urgent and routine requests in under a minute',
  'See how many donors were matched and who said yes',
  'Contact accepted donors directly',
  'Confirm donations to keep donor records accurate',
]

const GROUPS = ['O−', 'O+', 'A−', 'A+', 'B−', 'B+', 'AB−', 'AB+']

// Which patient groups each donor group can give red cells to.
const CAN_GIVE_TO: Record<string, string[]> = {
  'O−': GROUPS,
  'O+': ['O+', 'A+', 'B+', 'AB+'],
  'A−': ['A−', 'A+', 'AB−', 'AB+'],
  'A+': ['A+', 'AB+'],
  'B−': ['B−', 'B+', 'AB−', 'AB+'],
  'B+': ['B+', 'AB+'],
  'AB−': ['AB−', 'AB+'],
  'AB+': ['AB+'],
}

const FAQS = [
  {
    id: 'faq-who-can-register',
    question: 'Who can register as a donor?',
    answer:
      'Anyone aged 18 to 60 who lives in Sri Lanka and knows their blood group. Hospital staff still check that you are fit to donate on the day.',
  },
  {
    id: 'faq-how-often',
    question: 'How often will I be asked to donate?',
    answer:
      'Only when a hospital in your district needs a blood group you can give to, and at least four months have passed since your last donation. You can switch your availability off at any time.',
  },
  {
    id: 'faq-phone-number',
    question: 'Who can see my phone number?',
    answer:
      'Nobody, until you accept a request. Then only the hospital that made that request can see it.',
  },
  {
    id: 'faq-hospitals-join',
    question: 'How does a hospital join BloodLink?',
    answer:
      'The BloodLink team registers each hospital and adds its first administrator. That administrator then adds the rest of the blood bank team.',
    showContact: true,
  },
  {
    id: 'faq-eligibility',
    question: 'Does BloodLink decide whether I can donate?',
    answer:
      'No. BloodLink matches donors with hospital requests. Hospital staff check that you are fit to donate before every donation.',
  },
]

function SectionHeading({ title, light = false }: { title: string; light?: boolean }) {
  return (
    <div className="text-center">
      <h2 className={`text-3xl font-extrabold tracking-tight sm:text-4xl ${light ? 'text-white' : ''}`}>
        {title}
      </h2>
      <div className="mt-4 flex items-center justify-center gap-2" aria-hidden="true">
        <span className={`h-px w-16 ${light ? 'bg-white/60' : 'bg-brand/40'}`} />
        <Icon name="droplet" className={`size-3.5 ${light ? 'fill-white text-white' : 'fill-brand text-brand'}`} />
        <span className={`h-px w-16 ${light ? 'bg-white/60' : 'bg-brand/40'}`} />
      </div>
    </div>
  )
}

export default function LandingPage() {
  const { signIn, isSignedIn } = useThunderID()

  return (
    <>
      {/* Hero */}
      <section className="relative overflow-hidden bg-gradient-to-b from-brand-50 via-brand-50 to-white">
        <div aria-hidden="true" className="pointer-events-none absolute inset-0 select-none font-extrabold text-brand/[0.05]">
          <span className="absolute top-10 left-[3%] text-8xl">A+</span>
          <span className="absolute top-24 left-[46%] text-6xl">O−</span>
          <span className="absolute top-8 right-[6%] text-8xl">B+</span>
          <span className="absolute bottom-40 left-[40%] text-7xl">AB</span>
        </div>

        <div className="relative mx-auto grid max-w-7xl items-center gap-12 px-6 pt-14 pb-36 lg:grid-cols-[1.1fr_1fr] lg:pt-20">
          <div>
            <p className="inline-flex items-center gap-2 rounded-full bg-white px-4 py-1.5 text-sm font-semibold text-brand shadow-sm ring-1 ring-brand-200">
              <Icon name="heartPulse" className="size-4" />
              Every request reaches the right donor
            </p>
            <h1 className="mt-6 text-4xl leading-[1.1] font-extrabold tracking-tight sm:text-5xl xl:text-[3.25rem]">
              Find the right donor,
              <span className="block text-brand">when minutes matter.</span>
            </h1>
            <p className="mt-6 max-w-xl text-lg leading-relaxed text-muted">
              <span className="font-semibold text-brand">BloodLink</span> connects hospital blood
              banks with voluntary donors across Sri Lanka. Hospitals post what they need, and only
              donors who are compatible, nearby and eligible see the request in BloodLink.
            </p>
            <div className="mt-9 flex flex-wrap gap-4">
              {isSignedIn ? (
                <Link
                  to="/"
                  className="inline-flex items-center gap-2 rounded-lg bg-brand px-7 py-3.5 font-semibold text-white shadow-lg shadow-brand/25 transition hover:bg-brand-dark"
                >
                  Go to your dashboard
                  <Icon name="arrowRight" className="size-4" />
                </Link>
              ) : (
                <button
                  type="button"
                  onClick={goToSignUp}
                  className="inline-flex items-center gap-2 rounded-lg bg-brand px-7 py-3.5 font-semibold text-white shadow-lg shadow-brand/25 transition hover:bg-brand-dark"
                >
                  Become a donor
                  <Icon name="arrowRight" className="size-4" />
                </button>
              )}
              <a
                href="#how-it-works"
                className="inline-flex items-center gap-2 rounded-lg border border-brand bg-white px-7 py-3.5 font-semibold text-brand transition hover:bg-brand-50"
              >
                How it works
                <Icon name="arrowRight" className="size-4" />
              </a>
            </div>
            <ul className="mt-9 flex flex-wrap gap-3">
              {TRUST_POINTS.map((point) => (
                <li
                  key={point.label}
                  className="flex items-center gap-2 rounded-full bg-white px-4 py-2 text-sm font-medium shadow-sm ring-1 ring-line"
                >
                  <span className="flex size-7 items-center justify-center rounded-full bg-brand-100 text-brand">
                    <Icon name={point.icon} className="size-4" />
                  </span>
                  {point.label}
                </li>
              ))}
            </ul>
          </div>

          <div className="relative">
            <div aria-hidden="true" className="absolute inset-6 rounded-full bg-brand-100/70 blur-3xl" />
            <img
              src={medicalTeam}
              alt="Hospital staff beside a large heart with a heartbeat line"
              className="relative w-full"
            />
            <div className="absolute top-4 -left-2 flex items-center gap-3 rounded-2xl bg-white p-3 pr-5 shadow-xl shadow-brand/10 ring-1 ring-line sm:left-0">
              <span className="flex size-11 items-center justify-center rounded-xl bg-brand text-white">
                <Icon name="bell" className="size-5" />
              </span>
              <div className="leading-tight">
                <p className="text-sm font-bold">Urgent requests</p>
                <p className="text-xs text-muted">Sent to compatible donors</p>
              </div>
            </div>
            <div className="absolute right-0 bottom-2 flex items-center gap-3 rounded-2xl bg-white p-3 pr-5 shadow-xl shadow-brand/10 ring-1 ring-line">
              <span className="flex size-11 items-center justify-center rounded-xl bg-success/10 text-success">
                <Icon name="check" className="size-6" />
              </span>
              <div className="leading-tight">
                <p className="text-sm font-bold">Donor accepted</p>
                <p className="text-xs text-muted">Contact details shared</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Facts bar and how it works */}
      <section id="how-it-works" className="relative scroll-mt-20 bg-brand pb-24 text-white">
        <svg
          aria-hidden="true"
          viewBox="0 0 1440 90"
          preserveAspectRatio="none"
          className="absolute -top-px left-0 h-16 w-full fill-white sm:h-24"
        >
          <path d="M0 0h1440v8C1080 96 360 96 0 8Z" />
        </svg>

        <div className="relative mx-auto -mt-20 max-w-6xl px-6">
          <ul className="grid grid-cols-2 gap-y-6 rounded-3xl bg-white px-6 py-7 text-ink shadow-2xl shadow-brand-dark/20 lg:grid-cols-4 lg:divide-x lg:divide-line">
            {FACTS.map((fact) => (
              <li key={fact.label} className="flex items-center justify-center gap-4 px-4">
                <span className="flex size-14 shrink-0 items-center justify-center rounded-full bg-brand-100 text-brand">
                  <Icon name={fact.icon} className="size-6" />
                </span>
                <div>
                  <p className="text-xl font-extrabold whitespace-nowrap text-brand sm:text-2xl">{fact.value}</p>
                  <p className="text-sm text-muted">{fact.label}</p>
                </div>
              </li>
            ))}
          </ul>
        </div>

        <div className="mx-auto mt-20 max-w-7xl px-6">
          <SectionHeading title="How BloodLink works" light />
          <ol className="mt-14 grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
            {STEPS.map((step, index) => (
              <li key={step.title} className="relative flex flex-col items-center text-center">
                {index < STEPS.length - 1 && (
                  <span
                    aria-hidden="true"
                    className="absolute top-11 left-[calc(50%+3.5rem)] hidden w-[calc(100%-7rem)] border-t-2 border-dashed border-white/40 lg:block"
                  />
                )}
                <span className="flex size-22 items-center justify-center rounded-full bg-white text-brand shadow-lg ring-8 ring-white/15">
                  <Icon name={step.icon} className="size-9" />
                </span>
                <h3 className="mt-6 text-lg font-bold">
                  {index + 1}. {step.title}
                </h3>
                <p className="mt-2 max-w-60 text-sm leading-relaxed text-brand-100">{step.text}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      {/* Donors and hospitals */}
      <section className="bg-white py-24">
        <div className="mx-auto max-w-7xl px-6">
          <SectionHeading title="Built for both sides of a request" />
          <div className="mt-14 grid gap-8 lg:grid-cols-2">
            <article id="for-donors" className="scroll-mt-28 overflow-hidden rounded-3xl bg-brand-50 ring-1 ring-brand-200">
              <div className="flex h-60 items-end justify-center bg-gradient-to-b from-brand-100 to-brand-50 px-10 pt-8">
                <img src={donorCheckup} alt="A donor talking with a doctor" className="h-full" />
              </div>
              <div className="p-8 sm:p-10">
                <p className="text-sm font-bold tracking-wider text-brand uppercase">For donors</p>
                <h3 className="mt-2 text-2xl font-extrabold">Give when it matters most</h3>
                <ul className="mt-6 space-y-3">
                  {DONOR_POINTS.map((point) => (
                    <li key={point} className="flex gap-3">
                      <Icon name="check" className="mt-0.5 size-5 shrink-0 text-brand" />
                      <span className="text-muted">{point}</span>
                    </li>
                  ))}
                </ul>
                {!isSignedIn && (
                  <button
                    type="button"
                    onClick={goToSignUp}
                    className="mt-8 inline-flex items-center gap-2 rounded-lg bg-brand px-6 py-3 font-semibold text-white transition hover:bg-brand-dark"
                  >
                    Become a donor
                    <Icon name="arrowRight" className="size-4" />
                  </button>
                )}
              </div>
            </article>

            <article id="for-hospitals" className="scroll-mt-28 overflow-hidden rounded-3xl bg-brand-50 ring-1 ring-brand-200">
              <div className="flex h-60 items-end justify-center bg-gradient-to-b from-brand-100 to-brand-50 px-10 pt-8">
                <img src={hospitalStaff} alt="Two doctors with a clipboard" className="h-full" />
              </div>
              <div className="p-8 sm:p-10">
                <p className="text-sm font-bold tracking-wider text-brand uppercase">For hospitals</p>
                <h3 className="mt-2 text-2xl font-extrabold">Reach eligible donors faster</h3>
                <ul className="mt-6 space-y-3">
                  {HOSPITAL_POINTS.map((point) => (
                    <li key={point} className="flex gap-3">
                      <Icon name="check" className="mt-0.5 size-5 shrink-0 text-brand" />
                      <span className="text-muted">{point}</span>
                    </li>
                  ))}
                </ul>
                {!isSignedIn && (
                  <button
                    type="button"
                    onClick={() => signIn()}
                    className="mt-8 inline-flex items-center gap-2 rounded-lg border border-brand bg-white px-6 py-3 font-semibold text-brand transition hover:bg-brand-50"
                  >
                    Hospital sign in
                    <Icon name="arrowRight" className="size-4" />
                  </button>
                )}
              </div>
            </article>
          </div>
        </div>
      </section>

      {/* Compatibility */}
      <section id="compatibility" className="scroll-mt-20 bg-brand-50 py-24">
        <div className="mx-auto grid max-w-7xl items-center gap-14 px-6 lg:grid-cols-[1fr_1.15fr]">
          <div>
            <p className="text-sm font-bold tracking-wider text-brand uppercase">Smart matching</p>
            <h2 className="mt-2 text-3xl font-extrabold tracking-tight sm:text-4xl">
              Only the donors who can actually help
            </h2>
            <p className="mt-5 text-lg leading-relaxed text-muted">
              Before a donor sees a request, BloodLink checks five things: a compatible blood group,
              the same district, availability, at least four months since the last donation, and an
              age between 18 and 60.
            </p>
            <p className="mt-4 text-muted">
              O− donors can give to everyone. AB+ patients can receive from everyone.
            </p>
          </div>
          <div className="overflow-x-auto rounded-3xl bg-white p-6 shadow-xl shadow-brand/5 ring-1 ring-line sm:p-8">
            <table className="w-full border-separate border-spacing-1.5 text-center text-sm">
              <caption className="mb-4 text-left font-bold">
                Who can give to whom
                <span className="block text-sm font-normal text-muted">
                  Rows are the donor, columns are the patient
                </span>
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    <span className="sr-only">Donor</span>
                  </th>
                  {GROUPS.map((group) => (
                    <th key={group} scope="col" className="pb-1 font-bold text-muted">
                      {group}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {GROUPS.map((donor) => (
                  <tr key={donor}>
                    <th scope="row" className="pr-2 text-left font-bold text-muted">
                      {donor}
                    </th>
                    {GROUPS.map((patient) => {
                      const compatible = CAN_GIVE_TO[donor].includes(patient)
                      return (
                        <td
                          key={patient}
                          className={`h-9 rounded-md ${compatible ? 'bg-brand text-white' : 'bg-line/60'}`}
                        >
                          {compatible ? (
                            <Icon name="droplet" className="mx-auto size-3.5 fill-white" />
                          ) : null}
                          <span className="sr-only">{compatible ? 'Compatible' : 'Not compatible'}</span>
                        </td>
                      )
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      {/* FAQs */}
      <section id="faqs" className="scroll-mt-20 bg-white py-24">
        <div className="mx-auto max-w-3xl px-6">
          <SectionHeading title="Frequently asked questions" />
          <div className="mt-12 space-y-4">
            {FAQS.map((faq) => (
              <details
                key={faq.id}
                id={faq.id}
                className="group scroll-mt-28 rounded-2xl bg-brand-50 px-6 py-5 ring-1 ring-brand-200 open:bg-white open:shadow-lg open:shadow-brand/5"
              >
                <summary className="flex cursor-pointer list-none items-center justify-between gap-4 font-bold">
                  {faq.question}
                  <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-white text-brand ring-1 ring-brand-200 transition group-open:rotate-180 group-open:bg-brand group-open:text-white">
                    <Icon name="chevronDown" className="size-4" />
                  </span>
                </summary>
                <p className="mt-3 leading-relaxed text-muted">{faq.answer}</p>
                {'showContact' in faq && hasContact && (
                  <div className="mt-4">
                    <p className="mb-2 leading-relaxed text-muted">To register your hospital, contact the BloodLink team:</p>
                    <HospitalContact />
                  </div>
                )}
              </details>
            ))}
          </div>
        </div>
      </section>

      {/* Call to action */}
      {!isSignedIn && (
      <section className="bg-white px-6 pb-24">
        <div className="relative mx-auto max-w-7xl overflow-hidden rounded-3xl bg-gradient-to-br from-brand to-brand-dark px-8 py-14 text-white sm:px-14">
          <div aria-hidden="true" className="absolute -top-20 -right-16 size-72 rounded-full bg-white/10" />
          <div aria-hidden="true" className="absolute -bottom-24 right-48 size-56 rounded-full bg-white/5" />
          <div className="relative flex flex-col items-start justify-between gap-8 lg:flex-row lg:items-center">
            <div>
              <h2 className="text-3xl font-extrabold tracking-tight sm:text-4xl">
                Become a blood donor
              </h2>
              <p className="mt-3 max-w-xl text-lg text-brand-100">
                Registration takes a few minutes, and you only receive requests you can help with.
              </p>
            </div>
            <button
              type="button"
              onClick={goToSignUp}
              className="inline-flex shrink-0 items-center gap-2 rounded-lg bg-white px-7 py-3.5 font-bold text-brand shadow-lg transition hover:bg-brand-50"
            >
              Create an account
              <Icon name="arrowRight" className="size-4" />
            </button>
          </div>
        </div>
      </section>
      )}
    </>
  )
}
