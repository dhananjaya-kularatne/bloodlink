import { Outlet } from 'react-router'
import Header from './Header.tsx'

export default function Layout() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8">
        <Outlet />
      </main>
      <footer className="border-t border-line bg-white">
        <p className="mx-auto max-w-5xl px-4 py-4 text-xs text-muted">
          BloodLink helps hospitals reach willing donors faster. It does not decide medical
          eligibility; medical staff decide that at the time of donation. Demo data only.
        </p>
      </footer>
    </div>
  )
}
