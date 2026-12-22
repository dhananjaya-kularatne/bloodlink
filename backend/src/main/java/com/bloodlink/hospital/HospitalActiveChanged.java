package com.bloodlink.hospital;

import java.util.UUID;

/** Published when a hospital is deactivated or activated again, so its donor matches can be paused or resumed. */
public record HospitalActiveChanged(UUID hospitalId, boolean active) {
}
