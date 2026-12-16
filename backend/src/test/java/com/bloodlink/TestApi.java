package com.bloodlink;

import static com.bloodlink.TestTokens.platformAdmin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Setup steps that go through the real API, so tests start from data a user could create. */
public final class TestApi {

	private TestApi() {
	}

	public static String createHospital(MockMvc mvc, String name, String district) throws Exception {
		String body = mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"" + name + "\", \"district\": \"" + district + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	/** Signs the user in once, then has the platform admin link them with the hospital role in their token. */
	public static void link(MockMvc mvc, RequestPostProcessor user, String hospitalId) throws Exception {
		String me = mvc.perform(get("/api/v1/me").with(user)).andReturn().getResponse().getContentAsString();
		List<String> roles = JsonPath.read(me, "$.roles");
		String role = roles.contains("hospital_admin") ? "hospital_admin" : "hospital_staff";
		mvc.perform(post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(memberJson(JsonPath.read(me, "$.email"), role)))
				.andExpect(status().isCreated());
	}

	public static String memberJson(String email, String role) {
		return "{\"email\": \"" + email + "\", \"role\": \"" + role + "\"}";
	}

	public static void saveDonorProfile(MockMvc mvc, RequestPostProcessor donor, String bloodGroup, String district,
			LocalDate dateOfBirth, LocalDate lastDonationDate, boolean available) throws Exception {
		saveDonorProfile(mvc, donor, bloodGroup, district, dateOfBirth, lastDonationDate, available, "0771234567");
	}

	public static void saveDonorProfile(MockMvc mvc, RequestPostProcessor donor, String bloodGroup, String district,
			LocalDate dateOfBirth, LocalDate lastDonationDate, boolean available, String phone) throws Exception {
		String lastDonation = lastDonationDate == null ? "null" : "\"" + lastDonationDate + "\"";
		mvc.perform(put("/api/v1/donors/me").with(donor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bloodGroup": "%s", "district": "%s", "phone": "%s",
						 "dateOfBirth": "%s", "lastDonationDate": %s, "available": %s}
						""".formatted(bloodGroup, district, phone, dateOfBirth, lastDonation, available)))
				.andExpect(status().isOk());
	}

}
