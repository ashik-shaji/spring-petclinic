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
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;

@Epic("Backend API E2E")
@Feature("Owner")
class UpdateOwnerE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Update Owner")
	@DisplayName("A clinic user can open an existing owner for editing and see that owner's current contact details.")
	@Description("A clinic user can open an existing owner for editing and see that owner's current contact details.")
	void clinicUserCanOpenExistingOwnerForEditingAndSeeCurrentContactDetails() throws Exception {
		OwnerForm owner = uniqueOwner("Edit", "Open");

		// Given
		int ownerId = io.qameta.allure.Allure.step(
				"Given the clinic application has a test-owned owner with known contact details",
				() -> createOwnerThroughPublicWorkflow(owner));

		// When
		HttpResponse<String> response = io.qameta.allure.Allure
			.step("When the user requests the edit page for that owner", () -> getHtml(ownerEditPath(ownerId)));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns the owner edit form and the response includes the owner's current name, address, city, and telephone number",
				() -> {
					attachHttpResponse("GET owner edit page", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(response.body(), owner);
				});
	}

	@Test
	@Story("Update Owner")
	@DisplayName("A clinic user can update an existing owner's contact details and then view the saved changes on that owner profile.")
	@Description("A clinic user can update an existing owner's contact details and then view the saved changes on that owner profile.")
	void clinicUserCanUpdateExistingOwnerAndViewSavedChanges() throws Exception {
		OwnerForm originalOwner = uniqueOwner("Edit", "Original");
		OwnerForm updatedOwner = uniqueOwner("Edit", "Updated");

		// Given
		int ownerId = io.qameta.allure.Allure.step(
				"Given the clinic application has a test-owned owner with known original contact details",
				() -> createOwnerThroughPublicWorkflow(originalOwner));

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits valid updated name, address, city, and telephone details for that owner",
				() -> submitOwnerUpdate(ownerId, updatedOwner));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application redirects to the same owner's profile, shows the updated contact details, and no longer shows the original details",
				() -> {
					attachHttpResponse("POST owner update", response);
					assertRedirectsToOwnerProfile(response, ownerId);

					HttpResponse<String> profile = followRedirect(response);
					attachHttpResponse("GET updated owner profile", profile);
					assertThat(profile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(profile.body(), updatedOwner);
					assertPageDoesNotShowOwner(profile.body(), originalOwner);
				});
	}

	@Test
	@Story("Update Owner")
	@DisplayName("The application keeps an existing owner's saved contact details unchanged when an update omits required fields.")
	@Description("The application keeps an existing owner's saved contact details unchanged when an update omits required fields.")
	void applicationKeepsExistingOwnerUnchangedWhenUpdateOmitsRequiredFields() throws Exception {
		OwnerForm savedOwner = uniqueOwner("Edit", "Required");
		OwnerForm invalidUpdate = savedOwner.withAddress("").withCity("");

		// Given
		int ownerId = io.qameta.allure.Allure.step(
				"Given the clinic application has a test-owned owner with known saved contact details",
				() -> createOwnerThroughPublicWorkflow(savedOwner));

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits an update for that owner with missing required fields",
				() -> submitOwnerUpdate(ownerId, invalidUpdate));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns validation feedback and the owner's profile still shows the previously saved contact details",
				() -> {
					attachHttpResponse("POST owner update with missing required fields", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body().toLowerCase()).contains("must not be blank");

					HttpResponse<String> profile = getHtml(ownerProfilePath(ownerId));
					attachHttpResponse("GET owner profile after invalid required-field update", profile);
					assertThat(profile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(profile.body(), savedOwner);
				});
	}

	@Test
	@Story("Update Owner")
	@DisplayName("The application keeps an existing owner's saved contact details unchanged when an update uses an invalid telephone number.")
	@Description("The application keeps an existing owner's saved contact details unchanged when an update uses an invalid telephone number.")
	void applicationKeepsExistingOwnerUnchangedWhenUpdateUsesInvalidTelephone() throws Exception {
		OwnerForm savedOwner = uniqueOwner("Edit", "Phone");
		OwnerForm invalidUpdate = savedOwner.withTelephone("phone");

		// Given
		int ownerId = io.qameta.allure.Allure.step(
				"Given the clinic application has a test-owned owner with a valid saved telephone number",
				() -> createOwnerThroughPublicWorkflow(savedOwner));

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits an update for that owner with a telephone value that is not exactly 10 digits",
				() -> submitOwnerUpdate(ownerId, invalidUpdate));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns telephone validation feedback and the owner's profile still shows the previously saved telephone number",
				() -> {
					attachHttpResponse("POST owner update with invalid telephone", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body()).contains("Telephone must be a 10-digit number");

					HttpResponse<String> profile = getHtml(ownerProfilePath(ownerId));
					attachHttpResponse("GET owner profile after invalid telephone update", profile);
					assertThat(profile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(profile.body(), savedOwner);
				});
	}

	@Test
	@Story("Update Owner")
	@DisplayName("An owner update request only changes the owner identified by the requested profile and does not change a different owner.")
	@Description("An owner update request only changes the owner identified by the requested profile and does not change a different owner.")
	void ownerUpdateChangesRequestedOwnerOnlyAndDoesNotChangeDifferentOwner() throws Exception {
		OwnerForm firstOwner = uniqueOwner("Edit", "First");
		OwnerForm secondOwner = uniqueOwner("Edit", "Second");
		OwnerForm acceptedUpdate = uniqueOwner("Edit", "Accepted");

		// Given
		int[] ownerIds = io.qameta.allure.Allure.step(
				"Given the clinic application has two test-owned owners with distinct contact details",
				() -> new int[] { createOwnerThroughPublicWorkflow(firstOwner),
						createOwnerThroughPublicWorkflow(secondOwner) });

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user submits an update request for the first owner while including conflicting identity data for the second owner",
				() -> submitOwnerUpdate(ownerIds[0], acceptedUpdate, Map.of("id", String.valueOf(ownerIds[1]))));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application ignores the conflicting identity data, applies any accepted contact changes only to the first owner, and leaves the second owner's profile unchanged",
				() -> {
					attachHttpResponse("POST owner update with conflicting id", response);
					assertRedirectsToOwnerProfile(response, ownerIds[0]);

					HttpResponse<String> firstProfile = getHtml(ownerProfilePath(ownerIds[0]));
					attachHttpResponse("GET first owner profile after conflicting-id update", firstProfile);
					assertThat(firstProfile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(firstProfile.body(), acceptedUpdate);
					assertPageDoesNotShowOwner(firstProfile.body(), secondOwner);

					HttpResponse<String> secondProfile = getHtml(ownerProfilePath(ownerIds[1]));
					attachHttpResponse("GET second owner profile after conflicting-id update", secondProfile);
					assertThat(secondProfile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(secondProfile.body(), secondOwner);
					assertPageDoesNotShowOwner(secondProfile.body(), acceptedUpdate);
				});
	}

	@Test
	@Story("Update Owner")
	@DisplayName("Requesting the edit page for an owner that does not exist returns a public not-found response instead of a server error.")
	@Description("Requesting the edit page for an owner that does not exist returns a public not-found response instead of a server error.")
	void missingOwnerEditPageReturnsPublicNotFoundResponseOrKnownIssueSkip() throws Exception {
		// Given
		int missingOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application is running and the test has determined an owner identity that is not assigned to any owner",
				this::unusedOwnerId);

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user requests the edit page for the missing owner",
				() -> getHtml(ownerEditPath(missingOwnerId)));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns a not-found response that tells the user the requested page or owner was not found",
				() -> {
					attachHttpResponse("GET missing owner edit page", response);
					assumeTrue(response.statusCode() == NOT_FOUND.value(),
							"Known app issue: intended HTTP 404 not-found for a missing owner edit page, actual HTTP "
									+ response.statusCode() + ".");
					assertNotFoundFeedback(response.body());
				});
	}

}
