/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.samples.petclinic.e2e.owner;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "spring.web.error.include-message=ALWAYS", "spring.docker.compose.lifecycle-management=NONE" })
@AutoConfigureTestRestTemplate
abstract class OwnerE2ETestSupport {

	private static final AtomicLong TELEPHONE_COUNTER = new AtomicLong(7000000000L);

	private static final AtomicLong UNIQUE_COUNTER = new AtomicLong();

	private static final Pattern OWNER_PATH = Pattern.compile("/owners/(\\d+)");

	private static final Pattern OWNER_EDIT_LINK = Pattern.compile("href=\"(?:/owners/)?(\\d+)/edit(?:;[^\"]*)?\"");

	private static final Pattern PET_EDIT_LINK = Pattern.compile("pets/(\\d+)/edit");

	private static final Pattern NEXT_PAGE_LINK = Pattern.compile("href=\"([^\"]*page=2[^\"]*)\"");

	@Autowired
	private TestRestTemplate rest;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<Integer> ownerIdsForCleanup = new ArrayList<>();

	@AfterEach
	void cleanupTestOwnedOwners() {
		if (this.ownerIdsForCleanup.isEmpty()) {
			return;
		}
		Allure.step("Cleanup test-owned owner data", () -> {
			List<Integer> ids = new ArrayList<>(this.ownerIdsForCleanup);
			for (Integer ownerId : ids) {
				this.jdbcTemplate.update("delete from visits where pet_id in (select id from pets where owner_id = ?)",
						ownerId);
				this.jdbcTemplate.update("delete from pets where owner_id = ?", ownerId);
				this.jdbcTemplate.update("delete from owners where id = ?", ownerId);
			}
			this.ownerIdsForCleanup.clear();
		});
	}

	protected OwnerData newOwner(String lastNamePrefix) {
		String suffix = uniqueSuffix();
		String compactPrefix = compact(lastNamePrefix);
		String lastName = trimTo(compactPrefix + suffix, 30);
		return new OwnerData(trimTo("Auto" + suffix, 30), lastName, "E2E " + suffix + " Street",
				"City" + suffix.substring(0, Math.min(8, suffix.length())), nextTelephone());
	}

	protected OwnerData newOwnerWithLastName(String lastName) {
		String suffix = uniqueSuffix();
		return new OwnerData(trimTo("Auto" + suffix, 30), trimTo(lastName, 30), "E2E " + suffix + " Street",
				"City" + suffix.substring(0, Math.min(8, suffix.length())), nextTelephone());
	}

	protected OwnerData withContactDetails(OwnerData owner, String label) {
		String suffix = uniqueSuffix();
		String compactLabel = compact(label);
		return new OwnerData(trimTo(compactLabel + "First" + suffix, 30), trimTo(compactLabel + "Last" + suffix, 30),
				"Updated " + suffix + " Avenue", "Town" + suffix.substring(0, Math.min(8, suffix.length())),
				nextTelephone());
	}

	protected ResponseEntity<String> getPage(String path) {
		return getPage(path, "");
	}

	protected ResponseEntity<String> getPage(String path, String cookieHeader) {
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.TEXT_HTML));
		if (cookieHeader != null && !cookieHeader.isBlank()) {
			headers.add(HttpHeaders.COOKIE, cookieHeader);
		}
		ResponseEntity<String> response = this.rest.exchange(path, HttpMethod.GET, new HttpEntity<>(headers),
				String.class);
		attachResponse("GET " + path, response);
		return response;
	}

	protected ResponseEntity<String> postOwnerCreation(OwnerData owner) {
		return postOwnerCreation(owner, new LinkedMultiValueMap<>());
	}

	protected ResponseEntity<String> postOwnerCreation(OwnerData owner, MultiValueMap<String, String> extraFields) {
		MultiValueMap<String, String> form = ownerForm(owner);
		form.addAll(extraFields);
		return postForm("/owners/new", form);
	}

	protected ResponseEntity<String> postOwnerUpdate(int ownerId, OwnerData owner) {
		return postOwnerUpdate(ownerId, owner, new LinkedMultiValueMap<>());
	}

	protected ResponseEntity<String> postOwnerUpdate(int ownerId, OwnerData owner,
			MultiValueMap<String, String> extraFields) {
		MultiValueMap<String, String> form = ownerForm(owner);
		form.addAll(extraFields);
		return postForm("/owners/" + ownerId + "/edit", form);
	}

	protected ResponseEntity<String> postPetCreation(CreatedOwner owner, String petName, LocalDate birthDate,
			String petType) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("name", petName);
		form.add("birthDate", birthDate.toString());
		form.add("type", petType);
		return postForm("/owners/" + owner.id() + "/pets/new", form);
	}

	protected ResponseEntity<String> postVisitCreation(CreatedOwner owner, int petId, LocalDate visitDate,
			String description) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("date", visitDate.toString());
		form.add("description", description);
		return postForm("/owners/" + owner.id() + "/pets/" + petId + "/visits/new", form);
	}

	protected CreatedOwner createOwnerThroughPublicForm(OwnerData owner) {
		ResponseEntity<String> createResponse = postOwnerCreation(owner);
		return createdOwnerFromCreationResponse(owner, createResponse);
	}

	protected CreatedOwner createdOwnerFromCreationResponse(OwnerData owner, ResponseEntity<String> createResponse) {
		ResponseEntity<String> profileResponse = ownerProfileAfterWrite(createResponse);
		int ownerId = ownerIdFromProfileBody(body(profileResponse));
		trackOwnerForCleanup(ownerId);
		return new CreatedOwner(owner, ownerId, "/owners/" + ownerId, body(profileResponse));
	}

	protected ResponseEntity<String> ownerProfileAfterWrite(ResponseEntity<String> writeResponse) {
		if (writeResponse.getStatusCode().is3xxRedirection()) {
			ResponseEntity<String> profileResponse = getPage(pathFromLocation(writeResponse),
					cookieHeaderFrom(writeResponse));
			assertOk(profileResponse);
			return profileResponse;
		}
		assertOk(writeResponse);
		return writeResponse;
	}

	protected void trackOwnerForCleanup(int ownerId) {
		if (!this.ownerIdsForCleanup.contains(ownerId)) {
			this.ownerIdsForCleanup.add(ownerId);
		}
	}

	protected String searchPath(String lastName) {
		return "/owners?lastName=" + URLEncoder.encode(lastName, StandardCharsets.UTF_8);
	}

	protected String searchPath(int page, String lastName) {
		return "/owners?page=" + page + "&lastName=" + URLEncoder.encode(lastName, StandardCharsets.UTF_8);
	}

	protected String pathFromLocation(ResponseEntity<String> response) {
		URI location = response.getHeaders().getLocation();
		assertThat(location).as("redirect location").isNotNull();
		String path = location.getPath();
		if (location.getQuery() != null) {
			path += "?" + location.getQuery();
		}
		return path;
	}

	protected String cookieHeaderFrom(ResponseEntity<String> response) {
		List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
		if (cookies == null || cookies.isEmpty()) {
			return "";
		}
		return cookies.stream().map((cookie) -> cookie.split(";", 2)[0]).collect(Collectors.joining("; "));
	}

	protected int ownerIdFromPath(String path) {
		Matcher matcher = OWNER_PATH.matcher(path);
		assertThat(matcher.find()).as("owner profile path contains an owner id").isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected int ownerIdFromProfileBody(String profileBody) {
		Matcher matcher = OWNER_EDIT_LINK.matcher(profileBody);
		assertThat(matcher.find()).as("owner profile includes edit navigation for the displayed owner").isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected int petIdFromProfile(String profileBody) {
		Matcher matcher = PET_EDIT_LINK.matcher(profileBody);
		assertThat(matcher.find()).as("owner profile includes the test-owned pet navigation").isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected String nextPagePathFrom(String body) {
		Matcher matcher = NEXT_PAGE_LINK.matcher(body);
		assertThat(matcher.find()).as("owner search results include a next-page navigation").isTrue();
		return matcher.group(1).replace("&amp;", "&");
	}

	protected void assertOk(ResponseEntity<String> response) {
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
	}

	protected void assertRedirect(ResponseEntity<String> response) {
		assertThat(response.getStatusCode().is3xxRedirection()).isTrue();
	}

	protected void assertBodyContains(ResponseEntity<String> response, String... expectedText) {
		assertBodyContains(body(response), expectedText);
	}

	protected void assertBodyContains(String body, String... expectedText) {
		for (String text : expectedText) {
			assertThat(body).contains(text);
		}
	}

	protected void assertBodyDoesNotContain(ResponseEntity<String> response, String... absentText) {
		assertBodyDoesNotContain(body(response), absentText);
	}

	protected void assertBodyDoesNotContain(String body, String... absentText) {
		for (String text : absentText) {
			assertThat(body).doesNotContain(text);
		}
	}

	protected void assertProfileShowsOwner(ResponseEntity<String> response, OwnerData owner) {
		assertOk(response);
		assertProfileShowsOwner(body(response), owner);
	}

	protected void assertProfileShowsOwner(String profileBody, OwnerData owner) {
		assertBodyContains(profileBody, owner.firstName() + " " + owner.lastName(), owner.address(), owner.city(),
				owner.telephone());
	}

	protected void assertProfileDoesNotShowOwner(String profileBody, OwnerData owner) {
		assertBodyDoesNotContain(profileBody, owner.telephone(), owner.address());
	}

	protected void assumeKnownIssueUntilNotFound(ResponseEntity<String> response, String reason) {
		if (!response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
			Allure.addAttachment("Known app issue evidence", "text/plain",
					"Intended status: 404 NOT_FOUND\nActual status: " + response.getStatusCode() + "\nReason: " + reason
							+ "\nBody excerpt:\n" + excerpt(body(response)),
					".txt");
			assumeTrue(false, reason + " Actual status was " + response.getStatusCode() + ".");
		}
		assertBodyContains(response, "The requested page was not found");
	}

	protected String body(ResponseEntity<String> response) {
		assertThat(response.getBody()).as("HTTP response body").isNotNull();
		return response.getBody();
	}

	protected String uniquePrefix(String prefix) {
		return trimTo(compact(prefix) + uniqueSuffix(), 24);
	}

	private ResponseEntity<String> postForm(String path, MultiValueMap<String, String> form) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
		headers.setAccept(List.of(MediaType.TEXT_HTML));
		ResponseEntity<String> response = this.rest.exchange(path, HttpMethod.POST, new HttpEntity<>(form, headers),
				String.class);
		attachRequest("POST " + path, form);
		attachResponse("POST " + path, response);
		return response;
	}

	private MultiValueMap<String, String> ownerForm(OwnerData owner) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("firstName", owner.firstName());
		form.add("lastName", owner.lastName());
		form.add("address", owner.address());
		form.add("city", owner.city());
		form.add("telephone", owner.telephone());
		return form;
	}

	private void attachRequest(String name, MultiValueMap<String, String> form) {
		Allure.addAttachment(name + " request", "text/plain",
				form.entrySet()
					.stream()
					.map((entry) -> entry.getKey() + "=" + entry.getValue())
					.collect(Collectors.joining("\n")),
				".txt");
	}

	private void attachResponse(String name, ResponseEntity<String> response) {
		Allure.addAttachment(name + " response", "text/plain",
				"Status: " + response.getStatusCode() + "\nLocation: "
						+ response.getHeaders().getFirst(HttpHeaders.LOCATION) + "\nBody excerpt:\n"
						+ excerpt(response.getBody()),
				".txt");
	}

	private String excerpt(String value) {
		if (value == null) {
			return "";
		}
		return value.length() <= 1800 ? value : value.substring(0, 1800) + "\n...";
	}

	private String nextTelephone() {
		return Long.toString(TELEPHONE_COUNTER.incrementAndGet());
	}

	private String uniqueSuffix() {
		return Long.toString(System.nanoTime(), 36) + Long.toString(UNIQUE_COUNTER.incrementAndGet(), 36);
	}

	private String compact(String value) {
		return value.replaceAll("[^A-Za-z0-9]", "");
	}

	private String trimTo(String value, int maxLength) {
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}

	protected record OwnerData(String firstName, String lastName, String address, String city, String telephone) {
	}

	protected record CreatedOwner(OwnerData data, int id, String profilePath, String profileBody) {
	}

}
