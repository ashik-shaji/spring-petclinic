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

package org.springframework.samples.petclinic.owner.e2e;

import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.boot.http.client.HttpRedirects;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.TestRestTemplate.HttpClientOption;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;

abstract class OwnerE2ESupport {

	private static final Pattern OWNER_DETAILS_PATH = Pattern.compile("/owners/(\\d+)");

	private final TestRestTemplate rest = new TestRestTemplate(HttpClientOption.ENABLE_COOKIES)
		.withRedirects(HttpRedirects.DONT_FOLLOW);

	@LocalServerPort
	private int port;

	protected CreatedOwner createOwnerThroughPublicForm(String purpose) {
		OwnerForm owner = uniqueOwner(purpose);
		ResponseEntity<String> creation = postOwnerForm("/owners/new", formData(owner));
		assertThat(creation.getStatusCode().is3xxRedirection()).isTrue();

		String detailsPath = redirectedOwnerDetailsPath(creation);
		ResponseEntity<String> details = getHtml(detailsPath);
		assertThat(details.getStatusCode().is2xxSuccessful()).isTrue();
		assertOwnerDetails(requireBody(details), owner);
		return new CreatedOwner(detailsPath, owner);
	}

	protected ResponseEntity<String> getHtml(String path) {
		return getHtml(uri(path));
	}

	protected ResponseEntity<String> getHtml(URI uri) {
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.TEXT_HTML));
		return this.rest.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), String.class);
	}

	protected ResponseEntity<String> postOwnerForm(String path, MultiValueMap<String, String> form) {
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.TEXT_HTML));
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
		return this.rest.exchange(uri(path), HttpMethod.POST, new HttpEntity<>(form, headers), String.class);
	}

	protected MultiValueMap<String, String> formData(OwnerForm owner) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("firstName", owner.firstName());
		form.add("lastName", owner.lastName());
		form.add("address", owner.address());
		form.add("city", owner.city());
		form.add("telephone", owner.telephone());
		return form;
	}

	protected URI ownersSearch(String lastName) {
		return UriComponentsBuilder.fromUriString(baseUrl())
			.path("/owners")
			.queryParam("lastName", lastName)
			.build()
			.toUri();
	}

	protected String redirectedOwnerDetailsPath(ResponseEntity<String> response) {
		String path = locationPath(response);
		assertThat(path).matches(OWNER_DETAILS_PATH.pattern());
		return path;
	}

	protected String locationPath(ResponseEntity<String> response) {
		return stripPathParameters(locationPathWithParameters(response));
	}

	protected String locationPathWithParameters(ResponseEntity<String> response) {
		URI location = response.getHeaders().getLocation();
		assertThat(location).as("redirect location").isNotNull();
		return location.getPath();
	}

	protected String requireBody(ResponseEntity<String> response) {
		assertThat(response.getBody()).isNotNull();
		return response.getBody();
	}

	protected void assertOwnerDetails(String html, OwnerForm owner) {
		assertThat(html).contains(owner.firstName() + " " + owner.lastName(), owner.address(), owner.city(),
				owner.telephone());
	}

	protected void assertSeededGeorgeFranklinDetails(String html) {
		assertThat(html).contains("George Franklin", "110 W. Liberty St.", "Madison", "6085551023");
	}

	protected void assertOwnerSearchReportsNoMatches(String lastName) {
		ResponseEntity<String> search = getHtml(ownersSearch(lastName));
		assertThat(search.getStatusCode().is2xxSuccessful()).isTrue();
		assertThat(requireBody(search)).contains("Find Owners").containsAnyOf("has not been found", "not found");
	}

	protected OwnerForm uniqueOwner(String purpose) {
		String token = Long.toString(System.nanoTime(), 36);
		return new OwnerForm("Eve", uniqueLastName(purpose + token), "123 E2E Street", "Madison", uniqueTelephone());
	}

	protected String uniqueLastName(String seed) {
		String compact = seed.replaceAll("[^A-Za-z0-9]", "");
		String lastName = "E2E" + compact;
		return lastName.substring(0, Math.min(30, lastName.length()));
	}

	private URI uri(String path) {
		return URI.create(baseUrl() + path);
	}

	private String baseUrl() {
		return "http://localhost:" + this.port;
	}

	private String stripPathParameters(String path) {
		int pathParameterIndex = path.indexOf(';');
		return pathParameterIndex == -1 ? path : path.substring(0, pathParameterIndex);
	}

	private String uniqueTelephone() {
		long suffix = Math.abs(System.nanoTime() % 1_000_000_000L);
		return "6" + String.format("%09d", suffix);
	}

	protected record OwnerForm(String firstName, String lastName, String address, String city, String telephone) {

	}

	protected record CreatedOwner(String path, OwnerForm owner) {

	}

}
