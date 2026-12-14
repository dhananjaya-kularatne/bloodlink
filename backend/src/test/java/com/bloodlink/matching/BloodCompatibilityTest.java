package com.bloodlink.matching;

import static com.bloodlink.common.BloodGroup.AB_NEG;
import static com.bloodlink.common.BloodGroup.AB_POS;
import static com.bloodlink.common.BloodGroup.A_NEG;
import static com.bloodlink.common.BloodGroup.A_POS;
import static com.bloodlink.common.BloodGroup.B_NEG;
import static com.bloodlink.common.BloodGroup.B_POS;
import static com.bloodlink.common.BloodGroup.O_NEG;
import static com.bloodlink.common.BloodGroup.O_POS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

import com.bloodlink.common.BloodGroup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class BloodCompatibilityTest {

	// The brief's table, one row per patient group.
	static Stream<Arguments> table() {
		return Stream.of(
				Arguments.of(O_NEG, EnumSet.of(O_NEG)),
				Arguments.of(O_POS, EnumSet.of(O_NEG, O_POS)),
				Arguments.of(A_NEG, EnumSet.of(O_NEG, A_NEG)),
				Arguments.of(A_POS, EnumSet.of(O_NEG, O_POS, A_NEG, A_POS)),
				Arguments.of(B_NEG, EnumSet.of(O_NEG, B_NEG)),
				Arguments.of(B_POS, EnumSet.of(O_NEG, O_POS, B_NEG, B_POS)),
				Arguments.of(AB_NEG, EnumSet.of(O_NEG, A_NEG, B_NEG, AB_NEG)),
				Arguments.of(AB_POS, EnumSet.allOf(BloodGroup.class)));
	}

	@ParameterizedTest(name = "{0} patient receives from {1}")
	@MethodSource("table")
	void donorsForEachPatientGroup(BloodGroup patient, Set<BloodGroup> donors) {
		assertThat(BloodCompatibility.donorsFor(patient)).containsExactlyInAnyOrderElementsOf(donors);
	}

	@ParameterizedTest(name = "{0} patient")
	@MethodSource("table")
	void canDonateAgreesWithTheTable(BloodGroup patient, Set<BloodGroup> donors) {
		for (BloodGroup donor : BloodGroup.values()) {
			assertThat(BloodCompatibility.canDonate(donor, patient)).as("%s to %s", donor, patient)
					.isEqualTo(donors.contains(donor));
		}
	}

	@Test
	void recipientsOfIsTheTableReadTheOtherWay() {
		for (BloodGroup donor : BloodGroup.values()) {
			for (BloodGroup patient : BloodGroup.values()) {
				assertThat(BloodCompatibility.recipientsOf(donor).contains(patient)).as("%s to %s", donor, patient)
						.isEqualTo(BloodCompatibility.canDonate(donor, patient));
			}
		}
		assertThat(BloodCompatibility.recipientsOf(O_NEG)).hasSize(BloodGroup.values().length);
		assertThat(BloodCompatibility.recipientsOf(AB_POS)).containsExactly(AB_POS);
	}

	@Test
	void tableCoversEveryGroup() {
		assertThat(table()).hasSize(BloodGroup.values().length);
	}

	@Test
	void oNegativeGivesToEveryoneAndAbPositiveReceivesFromEveryone() {
		for (BloodGroup group : BloodGroup.values()) {
			assertThat(BloodCompatibility.canDonate(O_NEG, group)).isTrue();
			assertThat(BloodCompatibility.canDonate(group, AB_POS)).isTrue();
		}
	}

	@Test
	void returnedSetCannotBeChanged() {
		assertThatThrownBy(() -> BloodCompatibility.donorsFor(A_POS).add(B_POS))
				.isInstanceOf(UnsupportedOperationException.class);
	}

}
