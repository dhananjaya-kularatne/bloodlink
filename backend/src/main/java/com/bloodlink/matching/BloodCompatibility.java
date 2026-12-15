package com.bloodlink.matching;

import static com.bloodlink.common.BloodGroup.AB_NEG;
import static com.bloodlink.common.BloodGroup.AB_POS;
import static com.bloodlink.common.BloodGroup.A_NEG;
import static com.bloodlink.common.BloodGroup.A_POS;
import static com.bloodlink.common.BloodGroup.B_NEG;
import static com.bloodlink.common.BloodGroup.B_POS;
import static com.bloodlink.common.BloodGroup.O_NEG;
import static com.bloodlink.common.BloodGroup.O_POS;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.bloodlink.common.BloodGroup;

/** Which donors' red cells a patient can receive. */
public final class BloodCompatibility {

	private static final Map<BloodGroup, Set<BloodGroup>> DONORS_FOR = new EnumMap<>(BloodGroup.class);

	static {
		DONORS_FOR.put(O_NEG, EnumSet.of(O_NEG));
		DONORS_FOR.put(O_POS, EnumSet.of(O_NEG, O_POS));
		DONORS_FOR.put(A_NEG, EnumSet.of(O_NEG, A_NEG));
		DONORS_FOR.put(A_POS, EnumSet.of(O_NEG, O_POS, A_NEG, A_POS));
		DONORS_FOR.put(B_NEG, EnumSet.of(O_NEG, B_NEG));
		DONORS_FOR.put(B_POS, EnumSet.of(O_NEG, O_POS, B_NEG, B_POS));
		DONORS_FOR.put(AB_NEG, EnumSet.of(O_NEG, A_NEG, B_NEG, AB_NEG));
		DONORS_FOR.put(AB_POS, EnumSet.allOf(BloodGroup.class));
	}

	private BloodCompatibility() {
	}

	/** The donor groups whose red cells a patient of this group can receive. */
	public static Set<BloodGroup> donorsFor(BloodGroup patient) {
		return Collections.unmodifiableSet(DONORS_FOR.get(patient));
	}

	/** The patient groups a donor of this group can give red cells to. */
	public static Set<BloodGroup> recipientsOf(BloodGroup donor) {
		Set<BloodGroup> recipients = EnumSet.noneOf(BloodGroup.class);
		DONORS_FOR.forEach((patient, donors) -> {
			if (donors.contains(donor)) {
				recipients.add(patient);
			}
		});
		return Collections.unmodifiableSet(recipients);
	}

	public static boolean canDonate(BloodGroup donor, BloodGroup patient) {
		return DONORS_FOR.get(patient).contains(donor);
	}

}
