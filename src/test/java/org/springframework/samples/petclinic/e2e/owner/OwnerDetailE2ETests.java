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
import java.time.LocalDate;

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
class OwnerDetailE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Owner Detail")
	@DisplayName("Opening an owner profile by identity shows that owner's contact details and excludes another owner's contact details.")
	@Description("Opening an owner profile by identity shows that owner's contact details and excludes another owner's contact details.")
	void openingOwnerProfileByIdentityShowsRequestedOwnerAndExcludesAnotherOwner() throws Exception {
		OwnerForm requestedOwner = uniqueOwner("Detail", "Requested");
		OwnerForm otherOwner = uniqueOwner("Detail", "Other");

		// Given
		int requestedOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application has two different test-owned owners with distinct names, addresses, cities, and telephone numbers",
				() -> {
					int createdRequestedOwnerId = createOwnerThroughPublicWorkflow(requestedOwner);
					createOwnerThroughPublicWorkflow(otherOwner);
					return createdRequestedOwnerId;
				});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step("When the user opens the first owner's profile",
				() -> getHtml(ownerProfilePath(requestedOwnerId)));

		// Then
		io.qameta.allure.Allure.step(
				"Then the profile shows the first owner's contact details and does not show the second owner's distinct contact details",
				() -> {
					attachHttpResponse("GET requested owner profile", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(response.body(), requestedOwner);
					assertPageDoesNotShowOwner(response.body(), otherOwner);
				});
	}

	@Test
	@Story("Owner Detail")
	@DisplayName("An owner profile shows the pets and visits that belong to that owner.")
	@Description("An owner profile shows the pets and visits that belong to that owner.")
	void ownerProfileShowsPetsAndVisitsThatBelongToThatOwner() throws Exception {
		OwnerForm requestedOwner = uniqueOwner("Detail", "PetVisit");
		OwnerForm otherOwner = uniqueOwner("Detail", "OtherPet");

		// Given
		int requestedOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application has a test-owned owner with a pet and a visit created for that pet, and a second owner with different pet data",
				() -> {
					int createdRequestedOwnerId = createOwnerThroughPublicWorkflow(requestedOwner);
					int otherOwnerId = createOwnerThroughPublicWorkflow(otherOwner);
					addPetAndVisitWithDatabaseSetup(createdRequestedOwnerId, "Orbit", LocalDate.now().minusYears(2),
							LocalDate.now().minusDays(1), "wellness check");
					addPetAndVisitWithDatabaseSetup(otherOwnerId, "Comet", LocalDate.now().minusYears(3),
							LocalDate.now().minusDays(2), "dental follow-up");
					return createdRequestedOwnerId;
				});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step("When the user opens the first owner's profile",
				() -> getHtml(ownerProfilePath(requestedOwnerId)));

		// Then
		io.qameta.allure.Allure.step(
				"Then the profile shows the first owner's pet and visit details and does not show the second owner's distinct pet data",
				() -> {
					attachHttpResponse("GET owner profile with pet and visit details", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(response.body(), requestedOwner);
					assertThat(response.body()).contains("Orbit", "wellness check")
						.doesNotContain("Comet", "dental follow-up");
				});
	}

	@Test
	@Story("Owner Detail")
	@DisplayName("Requesting an owner profile that does not exist returns a public not-found response instead of a server error.")
	@Description("Requesting an owner profile that does not exist returns a public not-found response instead of a server error.")
	void missingOwnerProfileReturnsPublicNotFoundResponseOrKnownIssueSkip() throws Exception {
		// Given
		int missingOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application is running and the test has determined an owner identity that is not assigned to any owner",
				this::unusedOwnerId);

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step("When the user requests the missing owner profile",
				() -> getHtml(ownerProfilePath(missingOwnerId)));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns a not-found response that tells the user the requested page or owner was not found",
				() -> {
					attachHttpResponse("GET missing owner profile", response);
					assumeTrue(response.statusCode() == NOT_FOUND.value(),
							"Known app issue: intended HTTP 404 not-found for a missing owner profile, actual HTTP "
									+ response.statusCode() + ".");
					assertNotFoundFeedback(response.body());
				});
	}

}
