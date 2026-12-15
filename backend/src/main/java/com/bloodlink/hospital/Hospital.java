package com.bloodlink.hospital;

import java.time.Instant;
import java.util.UUID;

import com.bloodlink.common.District;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A hospital blood bank that can post blood requests while it is active. */
@Entity
@Table(name = "hospital")
public class Hospital {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private District district;

	@Column(nullable = false)
	private boolean active;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected Hospital() {
	}

	Hospital(String name, District district, Instant now) {
		this.name = name;
		this.district = district;
		this.active = true;
		this.createdAt = now;
		this.updatedAt = now;
	}

	void updateDetails(String name, District district, Instant now) {
		this.name = name;
		this.district = district;
		this.updatedAt = now;
	}

	void setActive(boolean active, Instant now) {
		if (this.active != active) {
			this.active = active;
			this.updatedAt = now;
		}
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public District getDistrict() {
		return district;
	}

	public boolean isActive() {
		return active;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
