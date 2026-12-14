package com.bloodlink.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;

import com.bloodlink.TestcontainersConfiguration;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Guards against date checks drifting to the server's time zone, as on a UTC build server after midnight here. */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ValidationClockTest {

	@Autowired
	private ValidatorFactory validatorFactory;

	@Test
	void validationUsesSriLankaTime() {
		assertThat(validatorFactory.getClockProvider().getClock().getZone()).isEqualTo(ZoneId.of("Asia/Colombo"));
	}

}
