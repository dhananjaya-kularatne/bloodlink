function required(name: keyof ImportMetaEnv): string {
  const value = import.meta.env[name]
  if (!value) {
    throw new Error(`${name} is not set. Copy .env.example to .env and fill it in.`)
  }
  return value
}

export const config = {
  iamBaseUrl: required('VITE_IAM_BASE_URL'),
  iamClientId: required('VITE_IAM_CLIENT_ID'),
  apiBaseUrl: required('VITE_API_BASE_URL'),
  // Scopes decide which user attributes the tokens carry.
  scopes: ['openid', 'profile', 'email', 'roles'],
}
