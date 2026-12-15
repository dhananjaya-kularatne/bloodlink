import { Outlet, ScrollRestoration } from 'react-router'
import Footer from './Footer.tsx'
import Header from './Header.tsx'

export default function Layout() {
  return (
    <div id="top" className="flex min-h-screen flex-col">
      <a
        href="#main"
        className="sr-only rounded-lg bg-brand px-4 py-2 text-white focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50"
      >
        Skip to main content
      </a>
      <Header />
      <main id="main" className="flex-1">
        <Outlet />
      </main>
      <Footer />
      {/* New pages start at the top; Back returns to where you were. */}
      <ScrollRestoration />
    </div>
  )
}
