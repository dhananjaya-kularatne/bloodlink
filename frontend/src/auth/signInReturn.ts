// Read before the sign-in library tidies the address: did Choreo IAM just send the user back here?
const params = new URLSearchParams(window.location.search)

export const returnedFromSignIn = params.has('code') || params.has('error')
