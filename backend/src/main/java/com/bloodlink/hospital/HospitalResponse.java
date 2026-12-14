package com.bloodlink.hospital;

import java.time.Instant;
import java.util.UUID;

import com.bloodlink.common.District;

record HospitalResponse(UUID id, String name, District district, boolean active, Instant createdAt) {

	static HospitalResponse of(Hospital hospital) {
		return new HospitalResponse(hospital.getId(), hospital.getName(), hospital.getDistrict(),
				hospital.isActive(), hospital.getCreatedAt());
	}

}
