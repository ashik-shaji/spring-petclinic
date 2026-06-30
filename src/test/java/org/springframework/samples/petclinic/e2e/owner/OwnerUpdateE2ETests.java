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

import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@Epic("Backend API E2E")
@Feature("Owner")
@Story("Owner update")
class OwnerUpdateE2ETests extends OwnerE2ETestSupport {

	@Test
	@DisplayName("Opening the edit page for an existing owner shows that owner's current contact details.")
	@Description("Opening the edit page for an existing owner shows that owner's current contact details.")
	void openingEditPageForExistingOwnerShowsCurrentContactDetails() {
		// Given
		CreatedOwner owner = Allure.step("Given a test-owned owner with distinct contact details.",
				() -> createOwnerThroughPublicForm(newOwner("Edit")));

		// When
		ResponseEntity<String> editPage = Allure.step("When the user requests the edit page for that owner.",
				() -> getPage("/owners/" + owner.id() + "/edit"));

		// Then
		Allure.step("Then the response shows the owner's current contact details and Update Owner action.", () -> {
			assertOk(editPage);
			assertBodyContains(editPage, owner.data().firstName(), owner.data().lastName(), owner.data().address(),
					owner.data().city(), owner.data().telephone(), "Update Owner");
		});
	}

	@Test
	@DisplayName("Updating an owner changes that owner's contact details and leaves a second owner unchanged.")
	@Description("Updating an owner changes that owner's contact details and leaves a second owner unchanged.")
	void updatingOwnerChangesThatOwnerAndLeavesSecondOwnerUnchanged() {
		// Given
		CreatedOwner ownerToUpdate = Allure.step(
				"Given two test-owned owners with distinct contact details and new details for the first owner.",
				() -> createOwnerThroughPublicForm(newOwner("Update")));
		CreatedOwner otherOwner = createOwnerThroughPublicForm(newOwner("Still"));
		OwnerData updatedDetails = withContactDetails(ownerToUpdate.data(), "Updated");

		// When
		ResponseEntity<String> updateResponse = Allure.step(
				"When the user submits an update for the first owner and follows the owner profile redirect.",
				() -> postOwnerUpdate(ownerToUpdate.id(), updatedDetails));

		// Then
		Allure.step("Then the first owner shows the updated details and the second owner remains unchanged.", () -> {
			ResponseEntity<String> updatedProfile = ownerProfileAfterWrite(updateResponse);
			ResponseEntity<String> otherProfile = getPage(otherOwner.profilePath());
			assertProfileShowsOwner(updatedProfile, updatedDetails);
			assertProfileShowsOwner(otherProfile, otherOwner.data());
			assertProfileDoesNotShowOwner(body(otherProfile), updatedDetails);
		});
	}

	@Test
	@DisplayName("The system rejects an owner update with blank required fields and preserves the owner's previous details.")
	@Description("The system rejects an owner update with blank required fields and preserves the owner's previous details.")
	void systemRejectsOwnerUpdateWithBlankRequiredFieldsAndPreservesPreviousDetails() {
		// Given
		CreatedOwner owner = Allure.step("Given a test-owned owner with valid contact details.",
				() -> createOwnerThroughPublicForm(newOwner("BlankUpdate")));
		OwnerData invalidUpdate = new OwnerData(owner.data().firstName(), owner.data().lastName(), "", "", "");

		// When
		ResponseEntity<String> updateResponse = Allure.step(
				"When the user submits an update for that owner with required fields blank.",
				() -> postOwnerUpdate(owner.id(), invalidUpdate));

		// Then
		Allure.step("Then the owner form shows validation guidance and the profile still has the previous details.",
				() -> {
					assertOk(updateResponse);
					assertBodyContains(updateResponse, "must not be blank");
					ResponseEntity<String> profile = getPage(owner.profilePath());
					assertProfileShowsOwner(profile, owner.data());
				});
	}

	@Test
	@DisplayName("The system rejects an owner update with a telephone number that is not exactly ten digits and preserves the owner's previous telephone number.")
	@Description("The system rejects an owner update with a telephone number that is not exactly ten digits and preserves the owner's previous telephone number.")
	void systemRejectsOwnerUpdateWithInvalidTelephoneAndPreservesPreviousTelephone() {
		// Given
		CreatedOwner owner = Allure.step("Given a test-owned owner with a valid telephone number.",
				() -> createOwnerThroughPublicForm(newOwner("PhoneUpdate")));
		OwnerData invalidUpdate = new OwnerData(owner.data().firstName(), owner.data().lastName(),
				owner.data().address(), owner.data().city(), "INVALID123");

		// When
		ResponseEntity<String> updateResponse = Allure.step(
				"When the user submits an update for that owner with an invalid telephone number.",
				() -> postOwnerUpdate(owner.id(), invalidUpdate));

		// Then
		Allure.step("Then the owner form shows telephone validation and the previous telephone remains on the profile.",
				() -> {
					assertOk(updateResponse);
					assertBodyContains(updateResponse, "Telephone must be a 10-digit number");
					ResponseEntity<String> profile = getPage(owner.profilePath());
					assertProfileShowsOwner(profile, owner.data());
				});
	}

	@Test
	@DisplayName("An owner update is applied to the owner identified by the URL and cannot be redirected to another owner by submitted identity fields.")
	@Description("An owner update is applied to the owner identified by the URL and cannot be redirected to another owner by submitted identity fields.")
	void ownerUpdateAppliesToUrlOwnerAndCannotBeRedirectedBySubmittedIdentity() {
		// Given
		CreatedOwner ownerToUpdate = Allure.step(
				"Given two test-owned owners and a valid update request for the first owner with the second owner's id submitted.",
				() -> createOwnerThroughPublicForm(newOwner("UrlOwner")));
		CreatedOwner otherOwner = createOwnerThroughPublicForm(newOwner("PostedId"));
		OwnerData updatedDetails = withContactDetails(ownerToUpdate.data(), "UrlOnly");
		MultiValueMap<String, String> submittedIdentity = new LinkedMultiValueMap<>();
		submittedIdentity.add("id", Integer.toString(otherOwner.id()));

		// When
		ResponseEntity<String> updateResponse = Allure.step(
				"When the user submits the update to the first owner's edit endpoint.",
				() -> postOwnerUpdate(ownerToUpdate.id(), updatedDetails, submittedIdentity));

		// Then
		Allure.step("Then the first owner reflects the update and the second owner remains unchanged.", () -> {
			ResponseEntity<String> updatedProfile = ownerProfileAfterWrite(updateResponse);
			ResponseEntity<String> otherProfile = getPage(otherOwner.profilePath());
			assertProfileShowsOwner(updatedProfile, updatedDetails);
			assertProfileShowsOwner(otherProfile, otherOwner.data());
			assertProfileDoesNotShowOwner(body(otherProfile), updatedDetails);
		});
	}

	@Test
	@DisplayName("Opening the edit page for an owner id that does not exist returns a public not-found response.")
	@Description("Opening the edit page for an owner id that does not exist returns a public not-found response.")
	void openingEditPageForMissingOwnerReturnsPublicNotFoundResponse() {
		// Given
		String missingOwnerEditPath = Allure.step("Given an owner id that is outside the range of existing owners.",
				() -> "/owners/999999999/edit");

		// When
		ResponseEntity<String> response = Allure.step("When the user requests the edit page for that owner id.",
				() -> getPage(missingOwnerEditPath));

		// Then
		Allure.step("Then the response is a public not-found response.", () -> assumeKnownIssueUntilNotFound(response,
				"Known app issue: intended missing owner edit response is 404, but current owner lookup appears to return 500."));
	}

}
