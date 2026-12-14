import { config } from '../config.ts'

/** Opens Choreo IAM's hosted sign-up page; the SDK's signUp() would need our own sign-up form. */
export function goToSignUp() {
  window.location.assign(config.signUpUrl)
}
