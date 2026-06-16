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
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.aot.DisabledInAotMode;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@DisabledInNativeImage
@DisabledInAotMode
abstract class OwnerE2eTestSupport {

	private static final Pattern OWNER_ID_PATTERN = Pattern.compile("/owners/(\\d+)");

	@LocalServerPort
	private int port;

	private HttpClient http;

	@BeforeEach
	void setUpHttpClient() {
		this.http = HttpClient.newBuilder()
			.cookieHandler(new CookieManager())
			.followRedirects(HttpClient.Redirect.NEVER)
			.connectTimeout(Duration.ofSeconds(10))
			.build();
	}

	protected HttpResponse<String> get(String path) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(uri(path))
			.GET()
			.header("Accept", "text/html")
			.timeout(Duration.ofSeconds(10))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	protected HttpResponse<String> postForm(String path, Map<String, String> fields)
			throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(uri(path))
			.timeout(Duration.ofSeconds(10))
			.header("Accept", "text/html")
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(HttpRequest.BodyPublishers.ofString(formBody(fields)))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	protected HttpResponse<String> postOwnerForm(String path, OwnerForm owner)
			throws IOException, InterruptedException {
		return postForm(path, owner.asFormFields());
	}

	protected HttpResponse<String> followRedirect(HttpResponse<String> response)
			throws IOException, InterruptedException {
		String location = response.headers()
			.firstValue("Location")
			.orElseThrow(() -> new AssertionError("Redirect response did not include a Location header"));
		return get(location);
	}

	protected OwnerForm uniqueOwner(String behaviorName) {
		String suffix = uniqueSuffix();
		return new OwnerForm("E2E" + behaviorName, "Owner" + suffix, "42 Test Street", "Madison", "608555" + suffix);
	}

	protected int ownerIdFromRedirect(HttpResponse<String> response) {
		String location = redirectLocation(response);
		Matcher matcher = OWNER_ID_PATTERN.matcher(location);
		assertThat(matcher.find()).as("redirect location should contain an owner id").isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	protected String redirectLocation(HttpResponse<String> response) {
		String location = response.headers()
			.firstValue("Location")
			.orElseThrow(() -> new AssertionError("Redirect response did not include a Location header"));
		String path = URI.create(location).getPath();
		if (path == null || path.isBlank()) {
			return location;
		}
		int pathParameterStart = path.indexOf(';');
		return pathParameterStart == -1 ? path : path.substring(0, pathParameterStart);
	}

	protected void assertSuccessfulHtml(HttpResponse<String> response) {
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Content-Type").orElse("")).contains("text/html");
	}

	protected void assertRedirect(HttpResponse<String> response) {
		assertThat(response.statusCode()).isBetween(300, 399);
		assertThat(response.headers().firstValue("Location")).isPresent();
	}

	protected void assertContainsAll(String html, String... expectedText) {
		assertThat(html).contains(expectedText);
	}

	private URI uri(String path) {
		URI candidate = URI.create(path);
		if (candidate.isAbsolute()) {
			return candidate;
		}
		String normalized = path.startsWith("/") ? path : "/" + path;
		return URI.create("http://localhost:" + this.port + normalized);
	}

	private String formBody(Map<String, String> fields) {
		return fields.entrySet()
			.stream()
			.map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
			.collect(Collectors.joining("&"));
	}

	private String encode(String value) {
		return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
	}

	private String uniqueSuffix() {
		String digits = UUID.randomUUID().toString().replaceAll("\\D", "");
		if (digits.length() < 4) {
			digits = digits + "0000";
		}
		return digits.substring(0, 4);
	}

	protected record OwnerForm(String firstName, String lastName, String address, String city, String telephone) {

		Map<String, String> asFormFields() {
			Map<String, String> fields = new LinkedHashMap<>();
			fields.put("firstName", this.firstName);
			fields.put("lastName", this.lastName);
			fields.put("address", this.address);
			fields.put("city", this.city);
			fields.put("telephone", this.telephone);
			return fields;
		}

		OwnerForm withFirstName(String replacement) {
			return new OwnerForm(replacement, this.lastName, this.address, this.city, this.telephone);
		}

		OwnerForm withAddress(String replacement) {
			return new OwnerForm(this.firstName, this.lastName, replacement, this.city, this.telephone);
		}

		OwnerForm withCity(String replacement) {
			return new OwnerForm(this.firstName, this.lastName, this.address, replacement, this.telephone);
		}

		OwnerForm withTelephone(String replacement) {
			return new OwnerForm(this.firstName, this.lastName, this.address, this.city, replacement);
		}

	}

}
