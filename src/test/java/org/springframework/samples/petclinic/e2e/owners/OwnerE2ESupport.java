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

package org.springframework.samples.petclinic.e2e.owners;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledInNativeImage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "management.endpoints.access.default=none", "spring.web.error.include-message=ALWAYS" })
@DisabledInNativeImage
@DisabledInAotMode
@Tag("backend-e2e")
public abstract class OwnerE2ESupport {

	private static final Pattern OWNER_PROFILE_PATH = Pattern.compile(".*/owners/(\\d+)$");

	private static final int RESPONSE_EXCERPT_LENGTH = 1200;

	@LocalServerPort
	private int port;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();

	private final List<String> cleanupPrefixes = new ArrayList<>();

	@AfterEach
	void cleanupRemainingOwnerData() {
		List.copyOf(this.cleanupPrefixes)
			.forEach((prefix) -> Allure.step("Cleanup owner test data for last-name prefix " + prefix,
					() -> cleanupOwnersByLastNamePrefix(prefix)));
	}

	protected String uniqueLastNamePrefix(String label) {
		String normalized = label.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
		if (normalized.length() > 8) {
			normalized = normalized.substring(0, 8);
		}
		return "E2E" + normalized + randomDigits(6);
	}

	protected OwnerDraft ownerDraft(String lastNamePrefix, String suffix) {
		return new OwnerDraft("E2E" + suffix, lastNamePrefix + suffix, "10 " + suffix + " Test Street", "Madison",
				nextTelephone());
	}

	protected OwnerDraft ownerDraftWithTelephone(String lastNamePrefix, String suffix, String telephone) {
		return new OwnerDraft("E2E" + suffix, lastNamePrefix + suffix, "10 " + suffix + " Test Street", "Madison",
				telephone);
	}

	protected OwnerDraft ownerDraftWithRequiredBlanks(String lastNamePrefix) {
		return new OwnerDraft("", lastNamePrefix + "Blank", "", "", "");
	}

	protected HttpResponse submitNewOwner(OwnerDraft owner) {
		return submitNewOwner(owner, null);
	}

	protected HttpResponse submitNewOwner(OwnerDraft owner, Integer suppliedOwnerId) {
		return exchange(HttpRequest.newBuilder(uri("/owners/new"))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(BodyPublishers.ofString(ownerForm(owner, suppliedOwnerId)))
			.build());
	}

	protected HttpResponse submitOwnerUpdate(CreatedOwner owner, OwnerDraft update) {
		return submitOwnerUpdate(owner, update, null);
	}

	protected HttpResponse submitOwnerUpdate(CreatedOwner owner, OwnerDraft update, Integer suppliedOwnerId) {
		return exchange(HttpRequest.newBuilder(uri(owner.profilePath() + "/edit"))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(BodyPublishers.ofString(ownerForm(update, suppliedOwnerId)))
			.build());
	}

	protected HttpResponse searchOwners(String lastName, int page) {
		URI searchUri = UriComponentsBuilder.fromUri(uri("/owners"))
			.queryParam("page", page)
			.queryParam("lastName", lastName)
			.build()
			.toUri();
		return exchange(HttpRequest.newBuilder(searchUri).GET().build());
	}

	protected HttpResponse openOwnerProfile(CreatedOwner owner) {
		return openPath(owner.profilePath());
	}

	protected HttpResponse openPath(String path) {
		return exchange(HttpRequest.newBuilder(uri(path)).GET().build());
	}

	protected CreatedOwner createOwnerThroughHttp(OwnerDraft owner) {
		HttpResponse response = submitNewOwner(owner);
		attachHttpEvidence("Created owner setup response", response);
		assertThat(response.statusCode()).isBetween(300, 399);
		CreatedOwner createdOwner = createdOwnerFromResponse(owner, response);
		rememberCleanupPrefix(lastNameCleanupPrefix(owner.lastName()));
		return createdOwner;
	}

	protected CreatedOwner createdOwnerFromResponse(OwnerDraft owner, HttpResponse response) {
		String profilePath = responseLocationPath(response);
		return new CreatedOwner(owner, profilePath, ownerIdFromProfilePath(profilePath));
	}

	protected String responseLocationPath(HttpResponse response) {
		String location = response.header("Location");
		assertThat(location).as("redirect Location").isNotBlank();
		if (location.startsWith("http://") || location.startsWith("https://")) {
			return stripMatrixParameters(URI.create(location).getPath());
		}
		return stripMatrixParameters(location);
	}

	protected int ownerIdFromProfilePath(String profilePath) {
		Matcher matcher = OWNER_PROFILE_PATH.matcher(profilePath);
		assertThat(matcher.matches()).as("owner profile path " + profilePath).isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected int missingOwnerId() {
		Integer maxId = this.jdbcTemplate.queryForObject("select coalesce(max(id), 0) from owners", Integer.class);
		return (maxId == null ? 0 : maxId) + 100000;
	}

	protected void rememberCleanupPrefix(String lastNamePrefix) {
		if (!this.cleanupPrefixes.contains(lastNamePrefix)) {
			this.cleanupPrefixes.add(lastNamePrefix);
		}
	}

	protected void cleanupOwnersByLastNamePrefix(String lastNamePrefix) {
		List<Integer> ownerIds = this.jdbcTemplate.queryForList("select id from owners where last_name like ?",
				Integer.class, lastNamePrefix + "%");
		ownerIds.forEach((ownerId) -> {
			this.jdbcTemplate.update("delete from visits where pet_id in (select id from pets where owner_id = ?)",
					ownerId);
			this.jdbcTemplate.update("delete from pets where owner_id = ?", ownerId);
			this.jdbcTemplate.update("delete from owners where id = ?", ownerId);
		});
		this.cleanupPrefixes.remove(lastNamePrefix);
	}

	protected void attachHttpEvidence(String name, HttpResponse response) {
		String body = response.asString();
		String excerpt = body.length() > RESPONSE_EXCERPT_LENGTH
				? body.substring(0, RESPONSE_EXCERPT_LENGTH) + System.lineSeparator() + "...[truncated]" : body;
		String evidence = "Status: " + response.statusCode() + System.lineSeparator() + "Location: "
				+ response.header("Location") + System.lineSeparator() + "Body excerpt:" + System.lineSeparator()
				+ excerpt;
		Allure.addAttachment(name, "text/plain", evidence, ".txt");
	}

	protected void assertOwnerPageShows(String page, OwnerDraft owner) {
		assertThat(page).contains(owner.fullName(), owner.address(), owner.city(), owner.telephone());
	}

	protected void assertOwnerPageDoesNotShow(String page, OwnerDraft owner) {
		assertThat(page).doesNotContain(owner.fullName(), owner.telephone());
	}

	protected String lastNameCleanupPrefix(String lastName) {
		return lastName.length() <= 3 ? lastName : lastName.substring(0, lastName.length() - 1);
	}

	private String ownerForm(OwnerDraft owner, Integer suppliedOwnerId) {
		Map<String, String> values = new LinkedHashMap<>();
		values.put("firstName", owner.firstName());
		values.put("lastName", owner.lastName());
		values.put("address", owner.address());
		values.put("city", owner.city());
		values.put("telephone", owner.telephone());
		if (suppliedOwnerId != null) {
			values.put("id", suppliedOwnerId.toString());
		}
		return formEncode(values);
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	private String stripMatrixParameters(String path) {
		int matrixStart = path.indexOf(';');
		return matrixStart >= 0 ? path.substring(0, matrixStart) : path;
	}

	private HttpResponse exchange(HttpRequest request) {
		try {
			java.net.http.HttpResponse<String> response = this.http.send(request, BodyHandlers.ofString());
			return new HttpResponse(response.statusCode(), response.headers(), response.body());
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(
					"HTTP request was interrupted for " + request.method() + " " + request.uri(), ex);
		}
		catch (IOException ex) {
			throw new IllegalStateException("HTTP request failed for " + request.method() + " " + request.uri(), ex);
		}
	}

	private String formEncode(Map<String, String> values) {
		StringBuilder encoded = new StringBuilder();
		values.forEach((name, value) -> {
			if (encoded.length() > 0) {
				encoded.append('&');
			}
			encoded.append(URLEncoder.encode(name, StandardCharsets.UTF_8));
			encoded.append('=');
			encoded.append(URLEncoder.encode(value, StandardCharsets.UTF_8));
		});
		return encoded.toString();
	}

	private String nextTelephone() {
		return "9" + randomDigits(9);
	}

	private String randomDigits(int length) {
		StringBuilder digits = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			digits.append(ThreadLocalRandom.current().nextInt(10));
		}
		return digits.toString();
	}

	public record OwnerDraft(String firstName, String lastName, String address, String city, String telephone) {

		public String fullName() {
			return this.firstName + " " + this.lastName;
		}

	}

	public record CreatedOwner(OwnerDraft draft, String profilePath, int id) {

	}

	public record HttpResponse(int statusCode, java.net.http.HttpHeaders headers, String body) {

		public String header(String name) {
			return this.headers.firstValue(name).orElse(null);
		}

		public String asString() {
			return this.body;
		}

	}

}
