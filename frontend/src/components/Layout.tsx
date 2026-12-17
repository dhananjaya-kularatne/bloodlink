import { useEffect } from 'react'
import { Outlet, useLocation } from 'react-router'
import Footer from './Footer.tsx'
import Header from './Header.tsx'
import SignInNotice from './SignInNotice.tsx'

// Each new page starts at the top; a #section link scrolls to that section and opens it if it folds.
function ScrollToTop() {
  const { pathname, hash } = useLocation()
  useEffect(() => {
    if (!hash) {
      window.scrollTo({ top: 0, behavior: 'instant' })
      return
    }
    // On first load the section appears only after sign-in has been checked, so keep looking for up to 5 seconds.
    const id = decodeURIComponent(hash.slice(1))
    const started = Date.now()
    let frame = 0
    let cancelled = false
    const find = () => {
      const target = document.getElementById(id)
      if (!target) {
        if (Date.now() - started < 5000) frame = requestAnimationFrame(find)
        return
      }
      if (target instanceof HTMLDetailsElement) target.open = true
      // Fonts and pictures still loading would push the section down after the scroll.
      const images = [...document.images].map((image) => image.decode().catch(() => {}))
      Promise.all([document.fonts.ready, ...images]).then(() => {
        if (!cancelled) target.scrollIntoView({ behavior: 'smooth', block: 'start' })
      })
    }
    frame = requestAnimationFrame(find)
    return () => {
      cancelled = true
      cancelAnimationFrame(frame)
    }
  }, [pathname, hash])
  return null
}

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
      <SignInNotice />
      <main id="main" className="flex-1">
        <Outlet />
      </main>
      <Footer />
      <ScrollToTop />
    </div>
  )
}
