function required(name: keyof ImportMetaEnv): string {
  const value = import.meta.env[name]
  if (!value) {
    throw new Error(`${name} is not set. Copy .env.example to .env and fill it in.`)
  }
  return value
}

const iamBaseUrl = required('VITE_IAM_BASE_URL')

export const config = {
  iamBaseUrl,
  iamClientId: required('VITE_IAM_CLIENT_ID'),
  // Choreo IAM's hosted sign-up page for this application.
  signUpUrl: `${iamBaseUrl}/gate/signup?applicationId=${encodeURIComponent(required('VITE_IAM_APPLICATION_ID'))}`,
  apiBaseUrl: required('VITE_API_BASE_URL'),
  // Scopes decide which user attributes the tokens carry.
  scopes: ['openid', 'profile', 'email', 'roles'],
  // Where hospitals ask to join; each is hidden when left empty.
  contactEmail: import.meta.env.VITE_CONTACT_EMAIL?.trim() ?? '',
  contactPhone: import.meta.env.VITE_CONTACT_PHONE?.trim() ?? '',
}
