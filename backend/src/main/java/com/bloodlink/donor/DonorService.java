package com.bloodlink.donor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.bloodlink.matching.DonorMatcher;
import com.bloodlink.user.AppUser;
import com.bloodlink.user.HospitalRoleChanged;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DonorService {

	private static final int MIN_AGE = 16;

	private static final int MAX_AGE = 100;

	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

	private final DonorProfileRepository profiles;

	private final DonorMatcher matcher;

	private final Clock clock;

	DonorService(DonorProfileRepository profiles, DonorMatcher matcher, Clock clock) {
		this.profiles = profiles;
		this.matcher = matcher;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public DonorProfile profileOf(AppUser user) {
		return profiles.findByUserId(user.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"You have not created a donor profile yet."));
	}

	/** Creates the donor's profile, or replaces its details if it exists, then brings their matches up to date. */
	@Transactional
	public DonorProfile save(AppUser user, DonorProfileRequest request) {
		checkDates(request);
		checkName(user, request);
		DonorProfile profile = profiles.lockByUserId(user.getId())
				.orElseGet(() -> new DonorProfile(user.getId(), now()));
		if (profile.getId() != null) {
			checkRecordedDonation(profile.getId(), request.lastDonationDate());
		}
		profile.update(request, normalisePhone(request.phone()), now());
		DonorProfile saved = profiles.save(profile);
		matcher.refreshMatches(saved.getId());
		return saved;
	}

	@Transactional
	public DonorProfile setAvailable(AppUser user, boolean available) {
		DonorProfile profile = profiles.lockByUserId(user.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"You have not created a donor profile yet."));
		profile.setAvailable(available, now());
		matcher.refreshMatches(profile.getId());
		return profile;
	}

	/** Sets the donor's last donation date when a hospital confirms a donation. */
	@Transactional
	public void recordDonation(UUID donorProfileId, LocalDate day) {
		profiles.lockById(donorProfileId).orElseThrow().recordDonation(day, now());
		// They must now wait, so their unanswered matches elsewhere are withdrawn.
		matcher.refreshMatches(donorProfileId);
	}

	// Joining a hospital withdraws their unanswered matches; leaving one matches them again.
	@EventListener
	void onHospitalRoleChanged(HospitalRoleChanged event) {
		profiles.findByUserId(event.userId()).ifPresent(profile -> matcher.refreshMatches(profile.getId()));
	}

	// A donation a hospital recorded can't be undone by the donor, or they could skip the 4-month wait.
	private void checkRecordedDonation(UUID profileId, LocalDate lastDonation) {
		matcher.latestRecordedDonation(profileId).ifPresent(recorded -> {
			if (lastDonation == null || lastDonation.isBefore(recorded)) {
				throw badRequest("A hospital recorded your donation on " + DAY.format(recorded)
						+ ". Your last donation date can't be earlier than that.");
			}
		});
	}

	// Hospitals see the donor's name after they accept, and the email is never shared instead.
	private static void checkName(AppUser user, DonorProfileRequest request) {
		boolean accountHasName = user.getGivenName() != null || user.getFamilyName() != null;
		if (!accountHasName && (request.fullName() == null || request.fullName().isBlank())) {
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
					"Some fields are missing or invalid.");
			problem.setProperty("errors", Map.of("fullName", "Enter your name."));
			throw new ErrorResponseException(HttpStatus.BAD_REQUEST, problem, null);
		}
	}

	// Matching applies the 18 to 60 rule; this only catches impossible dates.
	private void checkDates(DonorProfileRequest request) {
		LocalDate today = LocalDate.now(clock);
		if (request.dateOfBirth().isAfter(today.minusYears(MIN_AGE))
				|| request.dateOfBirth().isBefore(today.minusYears(MAX_AGE))) {
			throw badRequest("Date of birth must make you between " + MIN_AGE + " and " + MAX_AGE + " years old.");
		}
		if (request.lastDonationDate() != null && request.lastDonationDate().isBefore(request.dateOfBirth())) {
			throw badRequest("Last donation date can't be before your date of birth.");
		}
	}

	// Stores every number as +947XXXXXXXX.
	static String normalisePhone(String phone) {
		return phone.startsWith("0") ? "+94" + phone.substring(1) : phone;
	}

	private static ResponseStatusException badRequest(String detail) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, detail);
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private Instant now() {
		return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

}
