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

import java.net.http.HttpClient;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@Tag("e2e")
@SpringBootTest(webEnvironment = RANDOM_PORT,
		properties = { "spring.docker.compose.lifecycle-management=NONE", "management.endpoints.access.default=none",
				"spring.jmx.enabled=false" })
@DisplayName("Owners search and create backend API E2E")
class OwnerSearchAndCreateE2ETests extends OwnerBackendE2ETestSupport {

	@Test
	@DisplayName("A clinic user can open the owner search page and see the last-name search form with a path to add a new owner.")
	void clinicUserCanOpenOwnerSearchPage() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners/find");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Find Owners", "name=\"lastName\"", "Find Owner", "Add Owner",
				"href=\"/owners/new\"");
	}

	@Test
	@DisplayName("A clinic user searching for an exact last name with one owner match is taken directly to that owner's details page.")
	void clinicUserSearchingExactLastNameWithOneOwnerMatchIsTakenToOwnerDetails() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> searchResponse = get(client, ownerSearchPath("Franklin"));

		// Then
		assertRedirectTo(searchResponse, "/owners/1");
		HttpResponse<String> detailsResponse = get(client, redirectUri(searchResponse));
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertThat(detailsResponse.body()).contains("Owner Information", "George Franklin", "110 W. Liberty St.",
				"Madison", "6085551023");
	}

	@Test
	@DisplayName("A clinic user searching by a shared last-name prefix sees a list of every matching owner on the current results page.")
	void clinicUserSearchingBySharedLastNamePrefixSeesMatchingOwners() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, ownerSearchPath("Dav"));

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Owners", "Betty Davis", "638 Cardinal Ave.", "Sun Prairie",
				"6085551749", "Harold Davis", "563 Friendly St.", "Windsor", "6085553198", "href=\"/owners/2\"",
				"href=\"/owners/4\"");
	}

	@Test
	@DisplayName("A clinic user can submit an empty owner search and receive the first page of all owners.")
	void clinicUserCanSubmitEmptyOwnerSearchAndReceiveFirstPageOfOwners() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners?lastName=");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Owners", "George Franklin", "Betty Davis", "Eduardo Rodriquez",
				"Harold Davis", "Peter McTavish", "href=\"/owners?page=2\"", "pages");
		assertThat(response.body()).doesNotContain("Jean Coleman");
	}

	@Test
	@DisplayName("A clinic user can request the next page of broad owner search results and see owners that are not on the first page.")
	void clinicUserCanRequestSecondPageOfBroadOwnerSearchResults() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners?page=2");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Jean Coleman", "Jeff Black", "Maria Escobito", "David Schroeder",
				"Carlos Estaban");
		assertThat(response.body()).doesNotContain("George Franklin");
	}

	@Test
	@DisplayName("A clinic user can view an existing owner's profile with contact details and the owner's pets and visits.")
	void clinicUserCanViewExistingOwnerProfileWithPetsAndVisits() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners/6");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Owner Information", "Jean Coleman", "105 N. Lake St.", "Monona",
				"6085552654", "Samantha", "Max", "rabies shot", "spayed", "neutered");
	}

	@Test
	@DisplayName("A clinic user requesting a missing owner does not receive an owner profile and receives the application's standard error response.")
	void clinicUserRequestingMissingOwnerReceivesErrorResponse() throws Exception {
		// Given
		HttpClient client = httpClient();
		int missingOwnerId = 999999;

		// When
		HttpResponse<String> response = get(client, "/owners/" + missingOwnerId);

		// Then
		assertThat(response.statusCode()).isGreaterThanOrEqualTo(500);
		assertThat(response.body()).doesNotContain("Owner Information", "Edit Owner", "Add New Pet");
	}

	@Test
	@DisplayName("A clinic user can open the new owner page and see the fields required to register an owner.")
	void clinicUserCanOpenNewOwnerPage() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners/new");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Add Owner", "name=\"firstName\"", "name=\"lastName\"",
				"name=\"address\"", "name=\"city\"", "name=\"telephone\"");
	}

	@Test
	@DisplayName("A clinic user can create a new owner with valid contact details and then view that owner from the generated details page.")
	void clinicUserCanCreateNewOwnerWithValidContactDetails() throws Exception {
		// Given
		HttpClient client = httpClient();
		OwnerData owner = uniqueOwner("Create");

		// When
		HttpResponse<String> creationResponse = postOwner(client, "/owners/new", owner);

		// Then
		assertRedirectToOwnerDetails(creationResponse);
		int ownerId = trackCreatedOwnerFrom(creationResponse);
		HttpResponse<String> detailsResponse = get(client, redirectUri(creationResponse));
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), owner);
		assertThat(detailsResponse.body()).contains("New Owner Created");
		assertThat(ownerId).isPositive();
	}

}
