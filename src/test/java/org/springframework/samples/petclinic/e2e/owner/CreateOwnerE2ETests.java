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

import java.net.http.HttpResponse;
import java.util.Map;

import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;

@Epic("Backend API E2E")
@Feature("Owner")
class CreateOwnerE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Create Owner")
	@DisplayName("A clinic user can create a new owner with valid contact details and then view the saved owner profile.")
	@Description("A clinic user can create a new owner with valid contact details and then view the saved owner profile.")
	void userCanCreateNewOwnerWithValidContactDetailsAndViewSavedProfile() throws Exception {
		OwnerForm owner = uniqueOwner("Create", "Owner");

		// Given
		io.qameta.allure.Allure.step(
				"Given the clinic application is running and the user has unique owner contact details that do not already exist in the test data",
				() -> assertThat(owner.telephone()).hasSize(10));

		// When
		int ownerId = io.qameta.allure.Allure.step(
				"When the user submits a new owner with first name, last name, address, city, and a 10-digit telephone number",
				() -> createOwnerThroughPublicWorkflow(owner));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application redirects to that owner's profile and the profile shows the submitted owner name, address, city, and telephone number",
				() -> {
					HttpResponse<String> profile = getHtml(ownerProfilePath(ownerId));
					attachHttpResponse("GET " + ownerProfilePath(ownerId), profile);
					assertThat(profile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(profile.body(), owner);
				});
	}

	@Test
	@Story("Create Owner")
	@DisplayName("The application keeps a new owner from being created when required contact fields are missing.")
	@Description("The application keeps a new owner from being created when required contact fields are missing.")
	void applicationRejectsNewOwnerWhenRequiredContactFieldsAreMissing() throws Exception {
		OwnerForm incompleteOwner = uniqueOwner("Create", "Missing").withAddress("").withTelephone("");

		// Given
		io.qameta.allure.Allure.step("Given the clinic application is running",
				() -> assertThat(incompleteOwner.lastName()).isNotBlank());

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits a new owner without one or more required fields such as first name, last name, address, city, or telephone",
				() -> submitNewOwnerForm(incompleteOwner));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application keeps the user on the owner form, shows validation feedback, and does not create a retrievable owner profile for that incomplete submission",
				() -> {
					attachHttpResponse("POST /owners/new with missing fields", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body().toLowerCase()).contains("must not be blank");

					HttpResponse<String> search = searchOwnersByLastName(incompleteOwner.lastName(), 1);
					attachHttpResponse("GET /owners unmatched invalid create last name", search);
					assertThat(search.statusCode()).isEqualTo(OK.value());
					assertNotFoundFeedback(search.body());
				});
	}

	@Test
	@Story("Create Owner")
	@DisplayName("The application rejects a new owner when the telephone number is not exactly 10 digits.")
	@Description("The application rejects a new owner when the telephone number is not exactly 10 digits.")
	void applicationRejectsNewOwnerWhenTelephoneIsNotExactlyTenDigits() throws Exception {
		OwnerForm invalidTelephoneOwner = uniqueOwner("Create", "BadPhone").withTelephone("12345");

		// Given
		io.qameta.allure.Allure.step(
				"Given the clinic application is running and the user has otherwise valid new owner details",
				() -> assertThat(invalidTelephoneOwner.address()).isNotBlank());

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits the owner with a telephone value that is not exactly 10 digits",
				() -> submitNewOwnerForm(invalidTelephoneOwner));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application keeps the user on the owner form, shows telephone validation feedback, and does not create a retrievable owner profile for that invalid telephone number",
				() -> {
					attachHttpResponse("POST /owners/new with invalid telephone", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body()).contains("Telephone must be a 10-digit number");

					HttpResponse<String> search = searchOwnersByLastName(invalidTelephoneOwner.lastName(), 1);
					attachHttpResponse("GET /owners unmatched invalid telephone last name", search);
					assertThat(search.statusCode()).isEqualTo(OK.value());
					assertNotFoundFeedback(search.body());
				});
	}

	@Test
	@Story("Create Owner")
	@DisplayName("The application creates a new owner under its own assigned identity even if the create request includes an owner id.")
	@Description("The application creates a new owner under its own assigned identity even if the create request includes an owner id.")
	void applicationCreatesNewOwnerUnderItsOwnIdentityWhenCreateRequestIncludesOwnerId() throws Exception {
		OwnerForm existingOwner = uniqueOwner("Create", "Existing");
		OwnerForm newOwner = uniqueOwner("Create", "Separate");

		// Given
		int existingOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application is running and an existing owner already has a known profile",
				() -> createOwnerThroughPublicWorkflow(existingOwner));

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits a new valid owner and includes an owner id value that belongs to the existing owner",
				() -> submitNewOwnerForm(newOwner, Map.of("id", String.valueOf(existingOwnerId))));
		attachHttpResponse("POST /owners/new with conflicting id", response);
		assertThat(response.statusCode()).isBetween(300, 399);
		int newOwnerId = ownerIdFromRedirect(response);
		trackOwnerForCleanup(newOwnerId);

		// Then
		io.qameta.allure.Allure.step(
				"Then the application creates a separate new owner profile and the existing owner's profile remains unchanged",
				() -> {
					assertThat(newOwnerId).isNotEqualTo(existingOwnerId);

					HttpResponse<String> existingProfile = getHtml(ownerProfilePath(existingOwnerId));
					attachHttpResponse("GET existing owner profile after create with id", existingProfile);
					assertThat(existingProfile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(existingProfile.body(), existingOwner);
					assertPageDoesNotShowOwner(existingProfile.body(), newOwner);

					HttpResponse<String> newProfile = getHtml(ownerProfilePath(newOwnerId));
					attachHttpResponse("GET new owner profile after create with id", newProfile);
					assertThat(newProfile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(newProfile.body(), newOwner);
					assertPageDoesNotShowOwner(newProfile.body(), existingOwner);
				});
	}

}
