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
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.samples.petclinic.owner.OwnerRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

abstract class OwnerBackendE2ETestSupport {

	private static final Pattern OWNER_DETAILS_PATH = Pattern.compile(".*/owners/(\\d+).*");

	@LocalServerPort
	private int port;

	@Autowired
	private OwnerRepository owners;

	private final List<Integer> createdOwnerIds = new ArrayList<>();

	@AfterEach
	void deleteOwnersCreatedByE2ETests() {
		for (int index = createdOwnerIds.size() - 1; index >= 0; index--) {
			Integer ownerId = createdOwnerIds.get(index);
			this.owners.findById(ownerId).ifPresent(this.owners::delete);
		}
		createdOwnerIds.clear();
	}

	protected CreatedOwner createOwnerThroughPublicForm(HttpClient client, OwnerData owner) throws Exception {
		HttpResponse<String> response = postOwner(client, "/owners/new", owner);
		assertRedirectToOwnerDetails(response);
		int ownerId = trackCreatedOwnerFrom(response);
		HttpResponse<String> detailsResponse = get(client, redirectUri(response));
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), owner);
		return new CreatedOwner(ownerId, owner);
	}

	protected void assertOwnerIsNotReachableByUniqueLastName(HttpClient client, String lastName) throws Exception {
		HttpResponse<String> searchResponse = get(client, ownerSearchPath(lastName));
		assertThat(searchResponse.statusCode()).isEqualTo(200);
		assertThat(searchResponse.body()).contains("Find Owners", "has not been found");
	}

	protected void assertOwnerDetails(String body, OwnerData owner) {
		assertThat(body).contains(owner.firstName() + " " + owner.lastName(), owner.address(), owner.city(),
				owner.telephone());
	}

	protected void assertRedirectToOwnerDetails(HttpResponse<String> response) {
		assertThat(response.statusCode()).isBetween(300, 399);
		assertThat(response.headers().firstValue("Location")).hasValueSatisfying((location) -> {
			Matcher matcher = OWNER_DETAILS_PATH.matcher(location);
			assertThat(matcher.matches()).isTrue();
		});
	}

	protected void assertRedirectTo(HttpResponse<String> response, String expectedPath) {
		assertThat(response.statusCode()).isBetween(300, 399);
		assertThat(response.headers().firstValue("Location"))
			.hasValueSatisfying((location) -> assertThat(URI.create(location).getPath()).isEqualTo(expectedPath));
	}

	protected int trackCreatedOwnerFrom(HttpResponse<String> response) {
		String location = response.headers()
			.firstValue("Location")
			.orElseThrow(() -> new AssertionError("Expected redirect Location header"));
		Matcher matcher = OWNER_DETAILS_PATH.matcher(location);
		if (!matcher.matches()) {
			fail("Expected owner details redirect but got %s", location);
		}
		int ownerId = Integer.parseInt(matcher.group(1));
		createdOwnerIds.add(ownerId);
		return ownerId;
	}

	protected HttpClient httpClient() {
		return HttpClient.newBuilder()
			.cookieHandler(new CookieManager())
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	}

	protected HttpResponse<String> get(HttpClient client, String path) throws IOException, InterruptedException {
		return get(client, uri(path));
	}

	protected HttpResponse<String> get(HttpClient client, URI uri) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
		return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	protected HttpResponse<String> postOwner(HttpClient client, String path, OwnerData owner, String... extraFields)
			throws IOException, InterruptedException {
		List<String> fields = new ArrayList<>(List.of("firstName", owner.firstName(), "lastName", owner.lastName(),
				"address", owner.address(), "city", owner.city(), "telephone", owner.telephone()));
		fields.addAll(List.of(extraFields));
		HttpRequest request = HttpRequest.newBuilder(uri(path))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(HttpRequest.BodyPublishers.ofString(formBody(fields)))
			.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	private String formBody(List<String> fields) {
		assertThat(fields.size() % 2).isZero();
		List<String> encodedFields = new ArrayList<>();
		for (int index = 0; index < fields.size(); index += 2) {
			encodedFields.add(urlEncode(fields.get(index)) + "=" + urlEncode(fields.get(index + 1)));
		}
		return String.join("&", encodedFields);
	}

	protected URI redirectUri(HttpResponse<String> response) {
		String location = response.headers()
			.firstValue("Location")
			.orElseThrow(() -> new AssertionError("Expected redirect Location header"));
		return uri("/").resolve(location);
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	protected String ownerSearchPath(String lastName) {
		return "/owners?lastName=" + urlEncode(lastName);
	}

	private String urlEncode(String value) {
		return URLEncoder.encode(Optional.ofNullable(value).orElse(""), StandardCharsets.UTF_8);
	}

	protected OwnerData uniqueOwner(String purpose) {
		return new OwnerData("E2E" + purpose, "Owner" + uniqueSuffix(), "10 Test Automation Way", "Madison",
				uniqueTelephone());
	}

	protected String uniqueSuffix() {
		String suffix = Long.toUnsignedString(System.nanoTime(), 36);
		return suffix.length() > 10 ? suffix.substring(suffix.length() - 10) : suffix;
	}

	protected String uniqueTelephone() {
		long value = Math.floorMod(System.nanoTime(), 10_000_000_000L);
		return String.format("%010d", value);
	}

	protected record CreatedOwner(int id, OwnerData data) {
	}

	protected record OwnerData(String firstName, String lastName, String address, String city, String telephone) {

		OwnerData withFirstName(String value) {
			return new OwnerData(value, this.lastName, this.address, this.city, this.telephone);
		}

		OwnerData withLastName(String value) {
			return new OwnerData(this.firstName, value, this.address, this.city, this.telephone);
		}

		OwnerData withAddress(String value) {
			return new OwnerData(this.firstName, this.lastName, value, this.city, this.telephone);
		}

		OwnerData withCity(String value) {
			return new OwnerData(this.firstName, this.lastName, this.address, value, this.telephone);
		}

		OwnerData withTelephone(String value) {
			return new OwnerData(this.firstName, this.lastName, this.address, this.city, value);
		}

	}

}
