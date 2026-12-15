package com.bloodlink.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.validation.autoconfigure.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TimeConfig {

	// Dates such as "today" follow Sri Lanka time, wherever the server runs.
	@Bean
	Clock clock() {
		return Clock.system(ZoneId.of("Asia/Colombo"));
	}

	// Checks such as @PastOrPresent would otherwise use the server's time zone.
	@Bean
	ValidationConfigurationCustomizer validationClock(Clock clock) {
		return configuration -> configuration.clockProvider(() -> clock);
	}

}
