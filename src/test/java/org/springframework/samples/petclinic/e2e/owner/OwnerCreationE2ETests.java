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

import java.util.ArrayList;
import java.util.List;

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

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Backend API E2E")
@Feature("Owner")
@Story("Owner creation")
class OwnerCreationE2ETests extends OwnerE2ETestSupport {

	@Test
	@DisplayName("A clinic user can open the owner creation form and see the information needed to register a new owner.")
	@Description("A clinic user can open the owner creation form and see the information needed to register a new owner.")
	void clinicUserCanOpenOwnerCreationFormAndSeeRegistrationInformation() {
		// Given
		Allure.step("Given the PetClinic backend is running with the default test database.", () -> {
		});

		// When
		ResponseEntity<String> response = Allure.step("When the user requests the owner creation page.",
				() -> getPage("/owners/new"));

		// Then
		Allure.step("Then the response is successful and shows the owner registration fields and Add Owner action.",
				() -> {
					assertOk(response);
					assertBodyContains(response, "Owner", "First Name", "Last Name", "Address", "City", "Telephone",
							"Add Owner");
				});
	}

	@Test
	@DisplayName("A clinic user can create a new owner and then retrieve the owner profile with the submitted contact details.")
	@Description("A clinic user can create a new owner and then retrieve the owner profile with the submitted contact details.")
	void clinicUserCanCreateOwnerAndRetrieveSubmittedContactDetails() {
		// Given
		OwnerData owner = Allure.step(
				"Given unique test-owned owner details with first name, last name, address, city, and telephone.",
				() -> newOwner("Create"));

		// When
		ResponseEntity<String> createResponse = Allure.step(
				"When the user submits the new owner request and follows the resulting owner profile redirect.",
				() -> postOwnerCreation(owner));

		// Then
		Allure.step("Then the owner profile shows the submitted contact details and creation confirmation.", () -> {
			CreatedOwner createdOwner = createdOwnerFromCreationResponse(owner, createResponse);
			assertProfileShowsOwner(createdOwner.profileBody(), owner);
			assertBodyContains(createdOwner.profileBody(), "New Owner Created");
		});
	}

	@Test
	@DisplayName("The system assigns a new owner identity during creation and does not let a submitted owner id overwrite another owner.")
	@Description("The system assigns a new owner identity during creation and does not let a submitted owner id overwrite another owner.")
	void systemAssignsNewOwnerIdentityAndDoesNotOverwriteAnotherOwner() {
		// Given
		CreatedOwner existingOwner = Allure.step(
				"Given one existing test-owned owner and a second set of unique new-owner contact details.",
				() -> createOwnerThroughPublicForm(newOwner("Existing")));
		OwnerData newOwner = newOwner("Separate");
		MultiValueMap<String, String> submittedIdentity = new LinkedMultiValueMap<>();
		submittedIdentity.add("id", Integer.toString(existingOwner.id()));

		// When
		ResponseEntity<String> createResponse = Allure.step(
				"When the user submits the new owner request with an extra owner id value that points to the existing owner.",
				() -> postOwnerCreation(newOwner, submittedIdentity));

		// Then
		Allure.step("Then a separate new owner profile is created and the existing owner remains unchanged.", () -> {
			CreatedOwner createdOwner = createdOwnerFromCreationResponse(newOwner, createResponse);
			assertThat(createdOwner.id()).isNotEqualTo(existingOwner.id());
			ResponseEntity<String> existingProfile = getPage(existingOwner.profilePath());
			assertProfileShowsOwner(createdOwner.profileBody(), newOwner);
			assertProfileShowsOwner(existingProfile, existingOwner.data());
			assertProfileDoesNotShowOwner(body(existingProfile), newOwner);
		});
	}

	@Test
	@DisplayName("The system keeps an owner from being created when required owner contact fields are blank.")
	@Description("The system keeps an owner from being created when required owner contact fields are blank.")
	void systemKeepsOwnerFromBeingCreatedWhenRequiredFieldsAreBlank() {
		// Given
		OwnerData invalidOwner = Allure.step(
				"Given a unique owner last name reserved for this test and a request with required fields blank.",
				() -> {
					OwnerData owner = newOwner("Blank");
					return new OwnerData(owner.firstName(), owner.lastName(), "", "", "");
				});

		// When
		ResponseEntity<String> createResponse = Allure.step(
				"When the user submits the incomplete owner creation request.", () -> postOwnerCreation(invalidOwner));

		// Then
		Allure.step("Then the owner form shows validation guidance and the reserved owner cannot be found.", () -> {
			assertOk(createResponse);
			assertBodyContains(createResponse, "must not be blank");
			ResponseEntity<String> searchResponse = getPage(searchPath(invalidOwner.lastName()));
			assertOk(searchResponse);
			assertBodyContains(searchResponse, "has not been found");
		});
	}

	@Test
	@DisplayName("The system rejects owner creation when the telephone number is not exactly ten digits.")
	@Description("The system rejects owner creation when the telephone number is not exactly ten digits.")
	void systemRejectsOwnerCreationWhenTelephoneIsNotExactlyTenDigits() {
		List<RejectedOwnerAttempt> attempts = new ArrayList<>();

		// Given
		List<OwnerData> invalidOwners = Allure
			.step("Given unique owner details with telephone values that are too short, too long, and non-numeric.",
					() -> List.of(ownerWithTelephone("ShortPhone", "12345"),
							ownerWithTelephone("LongPhone", "12345678901"),
							ownerWithTelephone("Letters", "12ABCDE890")));

		// When
		Allure.step("When the user submits each invalid new owner request.", () -> {
			for (OwnerData owner : invalidOwners) {
				attempts.add(new RejectedOwnerAttempt(owner, postOwnerCreation(owner)));
			}
		});

		// Then
		Allure.step("Then each response stays on the owner form and no owner profile is created for those details.",
				() -> {
					for (RejectedOwnerAttempt attempt : attempts) {
						assertOk(attempt.response());
						assertBodyContains(attempt.response(), "Telephone must be a 10-digit number");
						ResponseEntity<String> searchResponse = getPage(searchPath(attempt.owner().lastName()));
						assertOk(searchResponse);
						assertBodyContains(searchResponse, "has not been found");
					}
				});
	}

	@Test
	@DisplayName("The system rejects owner creation when first or last name exceeds the supported owner name length.")
	@Description("The system rejects owner creation when first or last name exceeds the supported owner name length.")
	void systemRejectsOwnerCreationWhenNameExceedsSupportedLength() {
		// Given
		OwnerData invalidOwner = Allure
			.step("Given a new owner request whose first name is longer than the supported display length.", () -> {
				OwnerData owner = newOwner("LongName");
				return new OwnerData("A".repeat(31), owner.lastName(), owner.address(), owner.city(),
						owner.telephone());
			});

		// When
		ResponseEntity<String> createResponse = Allure.step("When the user submits the new owner request.",
				() -> postOwnerCreation(invalidOwner));

		// Then
		Allure.step("Then the owner form shows validation guidance and no owner profile is created for those details.",
				() -> {
					assertOk(createResponse);
					assertBodyContains(createResponse, "size must be between");
					ResponseEntity<String> searchResponse = getPage(searchPath(invalidOwner.lastName()));
					assertOk(searchResponse);
					assertBodyContains(searchResponse, "has not been found");
				});
	}

	private OwnerData ownerWithTelephone(String label, String telephone) {
		OwnerData owner = newOwner(label);
		return new OwnerData(owner.firstName(), owner.lastName(), owner.address(), owner.city(), telephone);
	}

	private record RejectedOwnerAttempt(OwnerData owner, ResponseEntity<String> response) {
	}

}
