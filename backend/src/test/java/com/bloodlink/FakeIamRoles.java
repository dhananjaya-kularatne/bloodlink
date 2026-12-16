package com.bloodlink;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.bloodlink.auth.IamRoles;
import com.bloodlink.auth.IamUsers;
import com.bloodlink.auth.Role;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Stands in for Choreo IAM in tests: remembers roles and usernames, and can be told to fail. */
public class FakeIamRoles implements IamRoles, IamUsers {

	private final Map<String, Set<Role>> roles = new ConcurrentHashMap<>();

	private final Map<String, String> usernames = new ConcurrentHashMap<>();

	private final Map<String, Integer> usernameReads = new ConcurrentHashMap<>();

	private volatile boolean failing;

	@Override
	public void assign(String iamUserId, Role role) {
		failIfAsked();
		roles.computeIfAbsent(iamUserId, id -> ConcurrentHashMap.newKeySet()).add(role);
	}

	@Override
	public void remove(String iamUserId, Role role) {
		failIfAsked();
		roles.computeIfPresent(iamUserId, (id, held) -> {
			held.remove(role);
			return held;
		});
	}

	@Override
	public Optional<String> username(String iamUserId) {
		usernameReads.merge(iamUserId, 1, Integer::sum);
		return Optional.ofNullable(usernames.get(iamUserId));
	}

	public void setUsername(String iamUserId, String username) {
		usernames.put(iamUserId, username);
	}

	public int usernameReads(String iamUserId) {
		return usernameReads.getOrDefault(iamUserId, 0);
	}

	public Set<Role> rolesOf(String iamUserId) {
		return Set.copyOf(roles.getOrDefault(iamUserId, Set.of()));
	}

	public void setFailing(boolean failing) {
		this.failing = failing;
	}

	public void reset() {
		roles.clear();
		usernames.clear();
		usernameReads.clear();
		failing = false;
	}

	private void failIfAsked() {
		if (failing) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Choreo IAM couldn't update the role. Try again in a moment.");
		}
	}

}
