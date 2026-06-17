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
@DisplayName("Owners validation and update backend API E2E")
class OwnerValidationAndUpdateE2ETests extends OwnerBackendE2ETestSupport {

	@Test
	@DisplayName("A newly created owner can be found by last-name search after registration completes.")
	void newlyCreatedOwnerCanBeFoundByLastNameSearch() throws Exception {
		// Given
		HttpClient client = httpClient();
		CreatedOwner createdOwner = createOwnerThroughPublicForm(client, uniqueOwner("Find"));

		// When
		HttpResponse<String> searchResponse = get(client, ownerSearchPath(createdOwner.data().lastName()));

		// Then
		assertRedirectTo(searchResponse, "/owners/" + createdOwner.id());
		HttpResponse<String> detailsResponse = get(client, redirectUri(searchResponse));
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), createdOwner.data());
	}

	@Test
	@DisplayName("A clinic user cannot create an owner when required contact fields are missing.")
	void clinicUserCannotCreateOwnerWhenRequiredContactFieldsAreMissing() throws Exception {
		// Given
		HttpClient client = httpClient();
		OwnerData owner = uniqueOwner("Missing").withAddress("").withCity("").withTelephone("");

		// When
		HttpResponse<String> creationResponse = postOwner(client, "/owners/new", owner);

		// Then
		assertThat(creationResponse.statusCode()).isEqualTo(200);
		assertThat(creationResponse.headers().firstValue("Location")).isEmpty();
		assertThat(creationResponse.body()).contains("Add Owner", "must not be blank");
		assertOwnerIsNotReachableByUniqueLastName(client, owner.lastName());
	}

	@Test
	@DisplayName("A clinic user cannot create an owner unless the telephone value contains exactly ten digits.")
	void clinicUserCannotCreateOwnerUnlessTelephoneContainsExactlyTenDigits() throws Exception {
		// Given
		HttpClient client = httpClient();
		OwnerData owner = uniqueOwner("Phone").withTelephone("not-digits");

		// When
		HttpResponse<String> creationResponse = postOwner(client, "/owners/new", owner);

		// Then
		assertThat(creationResponse.statusCode()).isEqualTo(200);
		assertThat(creationResponse.headers().firstValue("Location")).isEmpty();
		assertThat(creationResponse.body()).contains("Add Owner", "Telephone must be a 10-digit number");
		assertOwnerIsNotReachableByUniqueLastName(client, owner.lastName());
	}

	@Test
	@DisplayName("A clinic user cannot choose or overwrite an owner id while creating a new owner.")
	void clinicUserCannotChooseOrOverwriteOwnerIdWhileCreatingOwner() throws Exception {
		// Given
		HttpClient client = httpClient();
		OwnerData owner = uniqueOwner("Id");

		// When
		HttpResponse<String> creationResponse = postOwner(client, "/owners/new", owner, "id", "1");

		// Then
		assertRedirectToOwnerDetails(creationResponse);
		int createdOwnerId = trackCreatedOwnerFrom(creationResponse);
		assertThat(createdOwnerId).isNotEqualTo(1);

		HttpResponse<String> existingOwnerResponse = get(client, "/owners/1");
		assertThat(existingOwnerResponse.statusCode()).isEqualTo(200);
		assertThat(existingOwnerResponse.body()).contains("George Franklin", "110 W. Liberty St.", "6085551023");

		HttpResponse<String> createdOwnerResponse = get(client, redirectUri(creationResponse));
		assertThat(createdOwnerResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(createdOwnerResponse.body(), owner);
	}

	@Test
	@DisplayName("A clinic user can open an existing owner's edit page and see the owner's current contact details prefilled.")
	void clinicUserCanOpenExistingOwnerEditPageWithCurrentDetailsPrefilled() throws Exception {
		// Given
		HttpClient client = httpClient();

		// When
		HttpResponse<String> response = get(client, "/owners/1/edit");

		// Then
		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Update Owner", "value=\"George\"", "value=\"Franklin\"",
				"value=\"110 W. Liberty St.\"", "value=\"Madison\"", "value=\"6085551023\"");
	}

	@Test
	@DisplayName("A clinic user can update an existing owner's contact details and immediately see the changed values on the owner profile.")
	void clinicUserCanUpdateExistingOwnerContactDetails() throws Exception {
		// Given
		HttpClient client = httpClient();
		CreatedOwner createdOwner = createOwnerThroughPublicForm(client, uniqueOwner("Update"));
		OwnerData changedOwner = createdOwner.data()
			.withFirstName("Updated")
			.withLastName("Owner" + uniqueSuffix())
			.withAddress("22 Updated Street")
			.withCity("Middleton")
			.withTelephone(uniqueTelephone());

		// When
		HttpResponse<String> updateResponse = postOwner(client, "/owners/" + createdOwner.id() + "/edit",
				changedOwner);

		// Then
		assertRedirectTo(updateResponse, "/owners/" + createdOwner.id());
		HttpResponse<String> detailsResponse = get(client, redirectUri(updateResponse));
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), changedOwner);
		assertThat(detailsResponse.body()).contains("Owner Values Updated");
	}

	@Test
	@DisplayName("A clinic user cannot save an owner update that removes required contact details.")
	void clinicUserCannotSaveOwnerUpdateThatRemovesRequiredContactDetails() throws Exception {
		// Given
		HttpClient client = httpClient();
		CreatedOwner createdOwner = createOwnerThroughPublicForm(client, uniqueOwner("Blank"));
		OwnerData invalidOwner = createdOwner.data().withAddress("").withCity("").withTelephone("");

		// When
		HttpResponse<String> updateResponse = postOwner(client, "/owners/" + createdOwner.id() + "/edit",
				invalidOwner);

		// Then
		assertThat(updateResponse.statusCode()).isEqualTo(200);
		assertThat(updateResponse.headers().firstValue("Location")).isEmpty();
		assertThat(updateResponse.body()).contains("Update Owner", "must not be blank");

		HttpResponse<String> detailsResponse = get(client, "/owners/" + createdOwner.id());
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), createdOwner.data());
	}

	@Test
	@DisplayName("A clinic user cannot save an owner update with a telephone value that is not exactly ten digits.")
	void clinicUserCannotSaveOwnerUpdateWithInvalidTelephone() throws Exception {
		// Given
		HttpClient client = httpClient();
		CreatedOwner createdOwner = createOwnerThroughPublicForm(client, uniqueOwner("BadPhone"));
		OwnerData invalidOwner = createdOwner.data().withTelephone("12345");

		// When
		HttpResponse<String> updateResponse = postOwner(client, "/owners/" + createdOwner.id() + "/edit",
				invalidOwner);

		// Then
		assertThat(updateResponse.statusCode()).isEqualTo(200);
		assertThat(updateResponse.headers().firstValue("Location")).isEmpty();
		assertThat(updateResponse.body()).contains("Update Owner", "Telephone must be a 10-digit number");

		HttpResponse<String> detailsResponse = get(client, "/owners/" + createdOwner.id());
		assertThat(detailsResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(detailsResponse.body(), createdOwner.data());
	}

	@Test
	@DisplayName("A clinic user cannot move an update to a different owner by submitting a different owner id in the form body.")
	void clinicUserCannotMoveUpdateToDifferentOwnerBySubmittingDifferentBodyId() throws Exception {
		// Given
		HttpClient client = httpClient();
		CreatedOwner firstOwner = createOwnerThroughPublicForm(client, uniqueOwner("First"));
		CreatedOwner secondOwner = createOwnerThroughPublicForm(client, uniqueOwner("Second"));
		OwnerData changedFirstOwner = firstOwner.data()
			.withFirstName("Scoped")
			.withLastName("Owner" + uniqueSuffix())
			.withAddress("77 Scoped Street")
			.withCity("Fitchburg")
			.withTelephone(uniqueTelephone());

		// When
		HttpResponse<String> updateResponse = postOwner(client, "/owners/" + firstOwner.id() + "/edit",
				changedFirstOwner, "id", String.valueOf(secondOwner.id()));

		// Then
		assertRedirectTo(updateResponse, "/owners/" + firstOwner.id());

		HttpResponse<String> firstOwnerResponse = get(client, "/owners/" + firstOwner.id());
		assertThat(firstOwnerResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(firstOwnerResponse.body(), changedFirstOwner);

		HttpResponse<String> secondOwnerResponse = get(client, "/owners/" + secondOwner.id());
		assertThat(secondOwnerResponse.statusCode()).isEqualTo(200);
		assertOwnerDetails(secondOwnerResponse.body(), secondOwner.data());
		assertThat(secondOwnerResponse.body()).doesNotContain(changedFirstOwner.firstName(),
				changedFirstOwner.address(), changedFirstOwner.telephone());
	}

	@Test
	@DisplayName("A clinic user requesting the edit page for a missing owner receives the application's standard error response instead of an editable owner form.")
	void clinicUserRequestingEditPageForMissingOwnerReceivesErrorResponse() throws Exception {
		// Given
		HttpClient client = httpClient();
		int missingOwnerId = 999999;

		// When
		HttpResponse<String> response = get(client, "/owners/" + missingOwnerId + "/edit");

		// Then
		assertThat(response.statusCode()).isGreaterThanOrEqualTo(500);
		assertThat(response.body()).doesNotContain("Update Owner", "name=\"firstName\"", "name=\"telephone\"");
	}

}
