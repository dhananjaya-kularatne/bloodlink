import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { ThunderIDProvider } from '@thunderid/react'
import './index.css'
import App from './App.tsx'
import { config } from './config.ts'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ThunderIDProvider
      baseUrl={config.iamBaseUrl}
      clientId={config.iamClientId}
      scopes={config.scopes}
      afterSignInUrl={window.location.origin}
      afterSignOutUrl={window.location.origin}
    >
      <App />
    </ThunderIDProvider>
  </StrictMode>,
)
