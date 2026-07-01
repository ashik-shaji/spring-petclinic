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

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT,
		properties = { "spring.docker.compose.skip.in-tests=true", "management.endpoints.access.default=none" })
abstract class OwnerE2ETestSupport {

	private static final AtomicInteger UNIQUE = new AtomicInteger();

	private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();

	private final List<Integer> ownerIdsToClean = new ArrayList<>();

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void cleanupTestOwnedOwnerData() {
		if (this.ownerIdsToClean.isEmpty()) {
			return;
		}
		Allure.step("Cleanup test-owned owner data", () -> cleanupOwnerIds(this.ownerIdsToClean));
	}

	protected OwnerForm uniqueOwner(String firstNamePrefix, String lastNamePrefix) {
		int sequence = UNIQUE.incrementAndGet();
		String token = (Long.toString(System.currentTimeMillis(), 36) + Integer.toString(sequence, 36))
			.toUpperCase(Locale.ROOT);
		String firstName = fit(firstNamePrefix + token, 30);
		String lastName = fit(lastNamePrefix + token, 30);
		String telephone = String.format("9%09d", Math.floorMod((token + sequence).hashCode(), 1_000_000_000));
		return new OwnerForm(firstName, lastName, "E2E " + token + " Street", "Testville", telephone);
	}

	protected OwnerForm uniqueOwnerWithLastName(String lastName) {
		return uniqueOwner("F", lastName).withLastName(lastName);
	}

	protected String uniqueLastNamePrefix(String prefix) {
		int sequence = UNIQUE.incrementAndGet();
		String token = (Long.toString(System.nanoTime(), 36) + Integer.toString(sequence, 36)).toUpperCase(Locale.ROOT);
		return fit(prefix + token, 20);
	}

	protected int createOwnerThroughPublicWorkflow(OwnerForm owner) throws IOException, InterruptedException {
		HttpResponse<String> response = submitNewOwnerForm(owner);
		attachHttpResponse("POST /owners/new", response);
		assertThat(response.statusCode()).isBetween(300, 399);
		int ownerId = ownerIdFromRedirect(response);
		trackOwnerForCleanup(ownerId);
		return ownerId;
	}

	protected void trackOwnerForCleanup(int ownerId) {
		this.ownerIdsToClean.add(ownerId);
	}

	protected HttpResponse<String> submitNewOwnerForm(OwnerForm owner) throws IOException, InterruptedException {
		return postForm("/owners/new", owner.toFormFields());
	}

	protected HttpResponse<String> submitNewOwnerForm(OwnerForm owner, Map<String, String> extraFields)
			throws IOException, InterruptedException {
		Map<String, String> fields = new LinkedHashMap<>(owner.toFormFields());
		fields.putAll(extraFields);
		return postForm("/owners/new", fields);
	}

	protected HttpResponse<String> submitOwnerUpdate(int ownerId, OwnerForm owner)
			throws IOException, InterruptedException {
		return postForm("/owners/" + ownerId + "/edit", owner.toFormFields());
	}

	protected HttpResponse<String> submitOwnerUpdate(int ownerId, OwnerForm owner, Map<String, String> extraFields)
			throws IOException, InterruptedException {
		Map<String, String> fields = new LinkedHashMap<>(owner.toFormFields());
		fields.putAll(extraFields);
		return postForm("/owners/" + ownerId + "/edit", fields);
	}

	protected HttpResponse<String> getHtml(String path) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(resolve(path)).header("Accept", "text/html").GET().build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	protected HttpResponse<String> searchOwnersByLastName(String lastName, int page)
			throws IOException, InterruptedException {
		String path = "/owners?lastName=" + urlEncode(lastName) + "&page=" + page;
		return getHtml(path);
	}

	protected HttpResponse<String> searchOwnersWithoutLastName(int page) throws IOException, InterruptedException {
		return getHtml("/owners?page=" + page);
	}

	protected HttpResponse<String> followRedirect(HttpResponse<String> response)
			throws IOException, InterruptedException {
		return getHtml(redirectUri(response).getRawPath());
	}

	protected String ownerProfilePath(int ownerId) {
		return "/owners/" + ownerId;
	}

	protected String ownerEditPath(int ownerId) {
		return "/owners/" + ownerId + "/edit";
	}

	protected int unusedOwnerId() {
		Integer value = this.jdbc.queryForObject("select coalesce(max(id), 0) + 1000 from owners", Integer.class);
		return Objects.requireNonNull(value);
	}

	protected int lastOwnerListPage() {
		Integer count = this.jdbc.queryForObject("select count(*) from owners", Integer.class);
		return Math.max(1, (Objects.requireNonNull(count) + 4) / 5);
	}

	protected PetVisitData addPetAndVisitWithDatabaseSetup(int ownerId, String petName, LocalDate birthDate,
			LocalDate visitDate, String description) {
		Integer typeId = this.jdbc.queryForObject("select id from types where name = ?", Integer.class, "dog");
		int petId = insertPet(ownerId, petName, birthDate, Objects.requireNonNull(typeId));
		this.jdbc.update("insert into visits (pet_id, visit_date, description) values (?, ?, ?)", petId,
				Date.valueOf(visitDate), description);
		return new PetVisitData(petName, birthDate.toString(), "dog", visitDate.toString(), description);
	}

	protected void assertPageShowsOwner(String body, OwnerForm owner) {
		assertThat(body).contains(owner.firstName(), owner.lastName(), owner.address(), owner.city(),
				owner.telephone());
	}

	protected void assertPageDoesNotShowOwner(String body, OwnerForm owner) {
		assertThat(body).doesNotContain(owner.telephone(), owner.address());
	}

	protected void assertNotFoundFeedback(String body) {
		String visibleText = body.toLowerCase(Locale.ROOT);
		assertThat(visibleText.contains("not found") || visibleText.contains("has not been found")).isTrue();
	}

	protected void assertRedirectsToOwnerProfile(HttpResponse<String> response, int ownerId) {
		assertThat(response.statusCode()).isBetween(300, 399);
		assertThat(pathWithoutParameters(redirectUri(response).getPath())).isEqualTo(ownerProfilePath(ownerId));
	}

	protected int ownerIdFromRedirect(HttpResponse<String> response) {
		URI redirect = redirectUri(response);
		String[] pathSegments = redirect.getPath().split("/");
		for (int index = 0; index < pathSegments.length - 1; index++) {
			if ("owners".equals(pathSegments[index])) {
				String ownerSegment = pathSegments[index + 1];
				int pathParameterStart = ownerSegment.indexOf(';');
				if (pathParameterStart >= 0) {
					ownerSegment = ownerSegment.substring(0, pathParameterStart);
				}
				return Integer.parseInt(ownerSegment);
			}
		}
		throw new AssertionError("Redirect location did not contain an owner identity: " + redirect);
	}

	protected URI redirectUri(HttpResponse<String> response) {
		String location = response.headers()
			.firstValue("location")
			.orElseThrow(() -> new AssertionError("Response did not include a Location header."));
		return resolve(location);
	}

	protected void attachHttpResponse(String name, HttpResponse<String> response) {
		String body = response.body() == null ? "" : response.body().replaceAll("\\s+", " ");
		String excerpt = body.substring(0, Math.min(body.length(), 800));
		String location = response.headers().firstValue("location").orElse("");
		Allure.addAttachment(name, "text/plain",
				"status=" + response.statusCode() + "\nlocation=" + location + "\nbodyExcerpt=" + excerpt);
	}

	private HttpResponse<String> postForm(String path, Map<String, String> fields)
			throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(resolve(path))
			.header("Accept", "text/html")
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(HttpRequest.BodyPublishers.ofString(formBody(fields)))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private String formBody(Map<String, String> fields) {
		return fields.entrySet()
			.stream()
			.map((entry) -> urlEncode(entry.getKey()) + "=" + urlEncode(entry.getValue()))
			.collect(Collectors.joining("&"));
	}

	private String urlEncode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private URI resolve(String pathOrLocation) {
		return URI.create("http://localhost:" + this.port).resolve(pathOrLocation);
	}

	private int insertPet(int ownerId, String petName, LocalDate birthDate, int typeId) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		this.jdbc.update((connection) -> {
			PreparedStatement statement = connection.prepareStatement(
					"insert into pets (name, birth_date, type_id, owner_id) values (?, ?, ?, ?)",
					Statement.RETURN_GENERATED_KEYS);
			statement.setString(1, petName);
			statement.setDate(2, Date.valueOf(birthDate));
			statement.setInt(3, typeId);
			statement.setInt(4, ownerId);
			return statement;
		}, keyHolder);
		return Objects.requireNonNull(keyHolder.getKey()).intValue();
	}

	private String pathWithoutParameters(String path) {
		String[] pathSegments = path.split("/", -1);
		for (int index = 0; index < pathSegments.length; index++) {
			int pathParameterStart = pathSegments[index].indexOf(';');
			if (pathParameterStart >= 0) {
				pathSegments[index] = pathSegments[index].substring(0, pathParameterStart);
			}
		}
		return String.join("/", pathSegments);
	}

	private void cleanupOwnerIds(Collection<Integer> ownerIds) {
		String placeholders = ownerIds.stream().map((id) -> "?").collect(Collectors.joining(","));
		Object[] args = ownerIds.toArray();
		this.jdbc.update(
				"delete from visits where pet_id in (select id from pets where owner_id in (" + placeholders + "))",
				args);
		this.jdbc.update("delete from pets where owner_id in (" + placeholders + ")", args);
		this.jdbc.update("delete from owners where id in (" + placeholders + ")", args);
	}

	private String fit(String value, int maxLength) {
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}

	record OwnerForm(String firstName, String lastName, String address, String city, String telephone) {

		Map<String, String> toFormFields() {
			Map<String, String> fields = new LinkedHashMap<>();
			fields.put("firstName", this.firstName);
			fields.put("lastName", this.lastName);
			fields.put("address", this.address);
			fields.put("city", this.city);
			fields.put("telephone", this.telephone);
			return fields;
		}

		OwnerForm withLastName(String value) {
			return new OwnerForm(this.firstName, value, this.address, this.city, this.telephone);
		}

		OwnerForm withAddress(String value) {
			return new OwnerForm(this.firstName, this.lastName, value, this.city, this.telephone);
		}

		OwnerForm withCity(String value) {
			return new OwnerForm(this.firstName, this.lastName, this.address, value, this.telephone);
		}

		OwnerForm withTelephone(String value) {
			return new OwnerForm(this.firstName, this.lastName, this.address, this.city, value);
		}

	}

	record PetVisitData(String petName, String birthDate, String petType, String visitDate, String visitDescription) {

	}

}
