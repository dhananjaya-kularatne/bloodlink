package com.bloodlink.auth;

/** Gives and takes a user's role in Choreo IAM, so new tokens carry the change. */
public interface IamRoles {

	/** iamUserId is the token's sub claim. */
	void assign(String iamUserId, Role role);

	void remove(String iamUserId, Role role);

}
