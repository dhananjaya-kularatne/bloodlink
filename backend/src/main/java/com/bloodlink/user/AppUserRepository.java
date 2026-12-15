package com.bloodlink.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

	Optional<AppUser> findByIamSubject(String iamSubject);

	List<AppUser> findByEmailIgnoreCase(String email);

	List<AppUser> findByHospitalIdOrderByGivenNameAscFamilyNameAsc(UUID hospitalId);

}
