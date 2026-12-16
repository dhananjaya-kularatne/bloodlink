package com.bloodlink.auth;

import java.util.Optional;

/** Reads user details from Choreo IAM that a token may not carry. */
public interface IamUsers {

	/** The user's Choreo IAM username, or empty if it can't be read right now. */
	Optional<String> username(String iamUserId);

}
