package com.bloodlink.user;

import java.util.UUID;

/** Published when a user gains or loses a hospital role, so their donor matches can be brought up to date. */
public record HospitalRoleChanged(UUID userId) {
}
