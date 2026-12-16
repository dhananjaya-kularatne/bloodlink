import { createBrowserRouter, RouterProvider } from 'react-router'
import RequireRole from './auth/RequireRole.tsx'
import Layout from './components/Layout.tsx'
import DonationsPage from './pages/DonationsPage.tsx'
import DonorProfilePage from './pages/DonorProfilePage.tsx'
import HomePage from './pages/HomePage.tsx'
import HospitalsPage from './pages/HospitalsPage.tsx'
import LandingPage from './pages/LandingPage.tsx'
import MatchesPage from './pages/MatchesPage.tsx'
import MyHospitalPage from './pages/MyHospitalPage.tsx'
import NotFoundPage from './pages/NotFoundPage.tsx'
import RequestDetailPage from './pages/RequestDetailPage.tsx'
import RequestsPage from './pages/RequestsPage.tsx'
import SignedUpPage from './pages/SignedUpPage.tsx'

const router = createBrowserRouter([
  {
    element: <Layout />,
    children: [
      { path: '/', element: <HomePage /> },
      // The public information page, also reachable when signed in.
      { path: '/about', element: <LandingPage /> },
      {
        path: '/hospitals',
        element: <RequireRole roles={['platform_admin']}><HospitalsPage /></RequireRole>,
      },
      {
        path: '/requests',
        element: <RequireRole roles={['hospital_admin', 'hospital_staff']}><RequestsPage /></RequireRole>,
      },
      {
        path: '/requests/:id',
        element: <RequireRole roles={['hospital_admin', 'hospital_staff']}><RequestDetailPage /></RequireRole>,
      },
      {
        path: '/my-hospital',
        element: <RequireRole roles={['hospital_admin', 'hospital_staff']}><MyHospitalPage /></RequireRole>,
      },
      {
        path: '/matches',
        element: <RequireRole roles={['donor']}><MatchesPage /></RequireRole>,
      },
      {
        path: '/donations',
        element: <RequireRole roles={['donor']}><DonationsPage /></RequireRole>,
      },
      {
        path: '/profile',
        element: <RequireRole roles={['donor']}><DonorProfilePage /></RequireRole>,
      },
      { path: '/signed-up', element: <SignedUpPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])

export default function App() {
  return <RouterProvider router={router} />
}
