interface ImportMetaEnv {
  readonly VITE_IAM_BASE_URL?: string
  readonly VITE_IAM_CLIENT_ID?: string
  readonly VITE_IAM_APPLICATION_ID?: string
  readonly VITE_API_BASE_URL?: string
  readonly VITE_CONTACT_EMAIL?: string
  readonly VITE_CONTACT_PHONE?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
