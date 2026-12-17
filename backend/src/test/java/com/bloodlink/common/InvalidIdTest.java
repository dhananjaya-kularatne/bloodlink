package com.bloodlink.common;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;

import com.bloodlink.TestcontainersConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** An ID that isn't a UUID gets a plain 404 on every endpoint, never Spring's conversion message. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class InvalidIdTest {

	@Autowired
	private MockMvc mvc;

	static Stream<Arguments> endpoints() {
		return Stream.of(
				Arguments.of(hospitalStaff("staff"), HttpMethod.GET, "/api/v1/requests/abc"),
				Arguments.of(hospitalStaff("staff"), HttpMethod.GET, "/api/v1/requests/abc/matches"),
				Arguments.of(hospitalStaff("staff"), HttpMethod.POST, "/api/v1/requests/abc/fulfil"),
				Arguments.of(hospitalStaff("staff"), HttpMethod.POST, "/api/v1/requests/abc/cancel"),
				Arguments.of(hospitalStaff("staff"), HttpMethod.POST, "/api/v1/requests/abc/matches/xyz/donated"),
				Arguments.of(hospitalAdmin("admin"), HttpMethod.DELETE, "/api/v1/hospitals/mine/members/abc"),
				Arguments.of(platformAdmin("pa"), HttpMethod.POST, "/api/v1/hospitals/abc/activate"),
				Arguments.of(platformAdmin("pa"), HttpMethod.POST, "/api/v1/hospitals/abc/deactivate"),
				Arguments.of(platformAdmin("pa"), HttpMethod.GET, "/api/v1/hospitals/abc/members"),
				Arguments.of(platformAdmin("pa"), HttpMethod.POST, "/api/v1/hospitals/abc/members"),
				Arguments.of(platformAdmin("pa"), HttpMethod.DELETE, "/api/v1/hospitals/abc/members/xyz"),
				Arguments.of(donor("donor"), HttpMethod.POST, "/api/v1/donors/me/matches/abc/accept"),
				Arguments.of(donor("donor"), HttpMethod.POST, "/api/v1/donors/me/matches/abc/decline"));
	}

	@ParameterizedTest(name = "{1} {2}")
	@MethodSource("endpoints")
	void malformedIdIsNotFound(RequestPostProcessor user, HttpMethod method, String path) throws Exception {
		String body = mvc.perform(request(method, path).with(user)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\": \"someone@example.com\", \"role\": \"hospital_staff\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Not found."))
				.andReturn().getResponse().getContentAsString();

		assertThat(body).doesNotContain("convert", "abc", "UUID");
	}

}
