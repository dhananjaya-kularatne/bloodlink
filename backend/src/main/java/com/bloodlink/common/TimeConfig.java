package com.bloodlink.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TimeConfig {

	// Dates such as "today" follow Sri Lanka time, wherever the server runs.
	@Bean
	Clock clock() {
		return Clock.system(ZoneId.of("Asia/Colombo"));
	}

}
