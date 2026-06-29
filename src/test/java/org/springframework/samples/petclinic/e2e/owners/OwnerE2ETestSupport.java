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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.qameta.allure.Allure;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureTestRestTemplate
public abstract class OwnerE2ETestSupport {

	private static final Pattern OWNER_LOCATION = Pattern.compile(".*/owners/(\\d+)(?:\\D.*)?$");

	@Autowired
	protected TestRestTemplate rest;

	@Autowired
	protected OwnerRepository owners;

	protected ResponseEntity<String> getPage(String path) {
		return getPage(path, htmlHeaders());
	}

	protected ResponseEntity<String> getPage(String path, HttpHeaders headers) {
		ResponseEntity<String> response = this.rest.exchange(path, HttpMethod.GET, new HttpEntity<>(headers),
				String.class);
		attachHttpEvidence("HTTP GET " + path, "GET", path, response);
		return response;
	}

	protected ResponseEntity<String> postForm(String path, Map<String, String> formFields) {
		HttpHeaders headers = htmlHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		formFields.forEach(form::add);

		ResponseEntity<String> response = this.rest.exchange(path, HttpMethod.POST, new HttpEntity<>(form, headers),
				String.class);
		attachHttpEvidence("HTTP POST " + path, "POST", path, response);
		return response;
	}

	protected ResponseEntity<String> followRedirect(ResponseEntity<String> redirectResponse) {
		URI location = redirectResponse.getHeaders().getLocation();
		assertThat(location).as("redirect location").isNotNull();

		String path = location.toString();
		HttpHeaders headers = htmlHeaders();
		List<String> setCookies = redirectResponse.getHeaders().get(HttpHeaders.SET_COOKIE);
		if (setCookies != null && !setCookies.isEmpty()) {
			headers.put(HttpHeaders.COOKIE, setCookies.stream().map(cookie -> cookie.split(";", 2)[0]).toList());
		}

		return getPage(path, headers);
	}

	protected HttpHeaders htmlHeaders() {
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.TEXT_HTML));
		return headers;
	}

	protected void assertSuccessfulPage(ResponseEntity<String> response) {
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isNotBlank();
	}

	protected void assertRedirect(ResponseEntity<String> response) {
		assertThat(response.getStatusCode().is3xxRedirection()).as("response is a redirect").isTrue();
		assertThat(response.getHeaders().getLocation()).as("redirect location").isNotNull();
	}

	protected ResponseEntity<String> finalPageFrom(ResponseEntity<String> response) {
		if (response.getStatusCode().is3xxRedirection()) {
			return followRedirect(response);
		}
		assertSuccessfulPage(response);
		return response;
	}

	protected void assertPageTextContains(ResponseEntity<String> response, String... expectedText) {
		String text = visibleText(response.getBody());
		assertThat(text).contains(expectedText);
	}

	protected void assertPageTextDoesNotContain(ResponseEntity<String> response, String... unexpectedText) {
		String text = visibleText(response.getBody());
		assertThat(text).doesNotContain(unexpectedText);
	}

	protected void assertFormContainsValues(ResponseEntity<String> response, String... expectedValues) {
		Document document = Jsoup.parse(response.getBody());
		List<String> inputValues = document.select("input").eachAttr("value");
		assertThat(inputValues).contains(expectedValues);
	}

	protected int ownerIdFromRedirect(ResponseEntity<String> redirectResponse) {
		URI location = redirectResponse.getHeaders().getLocation();
		assertThat(location).as("owner redirect location").isNotNull();

		Matcher matcher = OWNER_LOCATION.matcher(location.toString());
		assertThat(matcher.matches()).as("redirect points to an owner profile").isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected Owner createOwner(String firstName, String lastName, String address, String city, String telephone) {
		Owner owner = new Owner();
		owner.setFirstName(firstName);
		owner.setLastName(lastName);
		owner.setAddress(address);
		owner.setCity(city);
		owner.setTelephone(telephone);
		return this.owners.save(owner);
	}

	protected Map<String, String> ownerForm(String firstName, String lastName, String address, String city,
			String telephone) {
		return Map.of("firstName", firstName, "lastName", lastName, "address", address, "city", city, "telephone",
				telephone);
	}

	protected String uniqueToken() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
	}

	protected String uniqueDigits() {
		String digits = Long.toString(System.currentTimeMillis()) + Long.toString(Math.abs(System.nanoTime()));
		return digits.substring(digits.length() - 10);
	}

	protected void cleanupOwner(Integer ownerId) {
		if (ownerId == null) {
			return;
		}
		this.owners.findById(ownerId).ifPresent(this.owners::delete);
	}

	protected void cleanupOwnersByLastName(String lastName) {
		this.owners.findByLastNameStartingWith(lastName, Pageable.unpaged())
			.stream()
			.filter(owner -> lastName.equals(owner.getLastName()))
			.forEach(this.owners::delete);
	}

	protected Integer ownerIdByLastName(String lastName) {
		return this.owners.findByLastNameStartingWith(lastName, Pageable.unpaged())
			.stream()
			.filter(owner -> lastName.equals(owner.getLastName()))
			.map(Owner::getId)
			.findFirst()
			.orElse(null);
	}

	protected void assertNoOwnerWithLastName(String lastName) {
		assertThat(this.owners.findByLastNameStartingWith(lastName, Pageable.unpaged())
			.stream()
			.noneMatch(owner -> lastName.equals(owner.getLastName()))).as("no owner with reviewed invalid data exists")
			.isTrue();
	}

	protected String visibleText(String html) {
		if (html == null) {
			return "";
		}
		return Jsoup.parse(html).text();
	}

	private void attachHttpEvidence(String name, String method, String path, ResponseEntity<String> response) {
		String location = response.getHeaders().getFirst(HttpHeaders.LOCATION);
		String body = response.getBody() == null ? "" : response.getBody();
		String visibleText = visibleText(body);
		String excerpt = visibleText.length() > 900 ? visibleText.substring(0, 900) + "..." : visibleText;
		String evidence = String.join(System.lineSeparator(),
				Arrays.asList(method + " " + path, "Status: " + response.getStatusCode(),
						"Location: " + (location == null ? "" : location), "Visible text excerpt:", excerpt));
		Allure.addAttachment(name, "text/plain", evidence, ".txt");
	}

}
