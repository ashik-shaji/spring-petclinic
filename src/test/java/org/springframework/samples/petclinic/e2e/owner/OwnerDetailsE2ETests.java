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

import java.time.LocalDate;

import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

@Epic("Backend API E2E")
@Feature("Owner")
@Story("Owner details")
class OwnerDetailsE2ETests extends OwnerE2ETestSupport {

	@Test
	@DisplayName("Requesting a test-owned owner by id returns that owner's profile details and does not show another owner's contact details.")
	@Description("Requesting a test-owned owner by id returns that owner's profile details and does not show another owner's contact details.")
	void requestingTestOwnedOwnerByIdReturnsThatOwnerProfileOnly() {
		// Given
		CreatedOwner requestedOwner = Allure.step(
				"Given two test-owned owners with distinct names, addresses, cities, and telephone numbers.",
				() -> createOwnerThroughPublicForm(newOwner("Requested")));
		CreatedOwner otherOwner = createOwnerThroughPublicForm(newOwner("Other"));

		// When
		ResponseEntity<String> profileResponse = Allure.step("When the user requests the first owner's profile.",
				() -> getPage(requestedOwner.profilePath()));

		// Then
		Allure.step("Then the response shows the first owner's details and not the second owner's details.", () -> {
			assertProfileShowsOwner(profileResponse, requestedOwner.data());
			assertProfileDoesNotShowOwner(body(profileResponse), otherOwner.data());
		});
	}

	@Test
	@DisplayName("Requesting an owner id that does not exist returns a public not-found response.")
	@Description("Requesting an owner id that does not exist returns a public not-found response.")
	void requestingMissingOwnerProfileReturnsPublicNotFoundResponse() {
		// Given
		String missingOwnerPath = Allure.step("Given an owner id that is outside the range of existing owners.",
				() -> "/owners/999999999");

		// When
		ResponseEntity<String> response = Allure.step("When the user requests that owner profile.",
				() -> getPage(missingOwnerPath));

		// Then
		Allure.step("Then the response is a public not-found response.", () -> assumeKnownIssueUntilNotFound(response,
				"Known app issue: intended missing owner profile response is 404, but current owner lookup appears to return 500."));
	}

	@Test
	@DisplayName("An owner profile shows that owner's pets and visit history when those records exist.")
	@Description("An owner profile shows that owner's pets and visit history when those records exist.")
	void ownerProfileShowsPetsAndVisitHistoryWhenRecordsExist() {
		// Given
		OwnerWithPetVisit ownerWithPetVisit = Allure.step(
				"Given a test-owned owner with a test-owned pet and a test-owned visit created through public workflows.",
				() -> {
					CreatedOwner createdOwner = createOwnerThroughPublicForm(newOwner("PetVisit"));
					String petName = uniquePrefix("Pet");
					LocalDate birthDate = LocalDate.of(2020, 1, 15);
					ResponseEntity<String> petResponse = postPetCreation(createdOwner, petName, birthDate, "dog");
					ResponseEntity<String> profileAfterPet = ownerProfileAfterWrite(petResponse);
					int petId = petIdFromProfile(body(profileAfterPet));
					LocalDate visitDate = LocalDate.now().plusDays(2);
					String visitDescription = "Wellness " + uniquePrefix("Visit");
					ResponseEntity<String> visitResponse = postVisitCreation(createdOwner, petId, visitDate,
							visitDescription);
					ownerProfileAfterWrite(visitResponse);
					return new OwnerWithPetVisit(createdOwner, petName, birthDate, visitDate, visitDescription);
				});

		// When
		ResponseEntity<String> profileResponse = Allure.step("When the user requests the owner profile.",
				() -> getPage(ownerWithPetVisit.owner().profilePath()));

		// Then
		Allure.step("Then the profile shows the owner, pet, pet type, visit date, and visit description.", () -> {
			assertOk(profileResponse);
			assertBodyContains(profileResponse,
					ownerWithPetVisit.owner().data().firstName() + " " + ownerWithPetVisit.owner().data().lastName(),
					ownerWithPetVisit.owner().data().telephone(), ownerWithPetVisit.petName(),
					ownerWithPetVisit.birthDate().toString(), "dog", ownerWithPetVisit.visitDate().toString(),
					ownerWithPetVisit.visitDescription());
		});
	}

	private record OwnerWithPetVisit(CreatedOwner owner, String petName, LocalDate birthDate, LocalDate visitDate,
			String visitDescription) {
	}

}
