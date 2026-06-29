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

package org.springframework.samples.petclinic.e2e.owners.creation;

import io.qameta.allure.Allure;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.samples.petclinic.e2e.owners.OwnerE2ESupport;
import org.springframework.samples.petclinic.e2e.owners.OwnerE2ESupport.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Backend API E2E")
@Feature("Owners")
@Story("Owner Creation")
class OwnerCreationE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("A clinic user can create a new owner with valid contact details and open that owner's profile from the creation result.")
	void createNewOwnerWithValidContactDetailsAndOpenProfile() {
		Allure.description(
				"A clinic user can create a new owner with valid contact details and open that owner's profile from the creation result.");
		String lastNamePrefix = uniqueLastNamePrefix("creation");
		rememberCleanupPrefix(lastNamePrefix);

		try {
			// Given
			OwnerDraft owner = Allure.step(
					"Given a unique owner name, address, city, and 10-digit telephone number that do not already belong to another owner",
					() -> ownerDraft(lastNamePrefix, "Valid"));

			// When
			HttpResponse creationResponse = Allure.step(
					"When the user submits the new owner details through the public owner creation HTTP endpoint",
					() -> submitNewOwner(owner));

			// Then
			Allure.step(
					"Then the system redirects to the newly created owner profile, and that profile shows the submitted owner name, address, city, and telephone number",
					() -> {
						attachHttpEvidence("Owner creation response", creationResponse);
						assertThat(creationResponse.statusCode()).isBetween(300, 399);

						CreatedOwner createdOwner = createdOwnerFromResponse(owner, creationResponse);
						HttpResponse profileResponse = openOwnerProfile(createdOwner);
						attachHttpEvidence("Created owner profile response", profileResponse);

						assertThat(profileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(profileResponse.asString(), owner);
					});
		}
		finally {
			Allure.step("Cleanup the created owner test data", () -> cleanupOwnersByLastNamePrefix(lastNamePrefix));
		}
	}

	@Test
	@DisplayName("A client cannot choose or overwrite an owner record by sending an owner id in a new-owner request.")
	void clientSuppliedOwnerIdDoesNotOverwriteExistingOwnerDuringCreation() {
		Allure.description(
				"A client cannot choose or overwrite an owner record by sending an owner id in a new-owner request.");
		String lastNamePrefix = uniqueLastNamePrefix("createid");
		rememberCleanupPrefix(lastNamePrefix);

		try {
			// Given
			OwnerDraft existingOwner = Allure.step(
					"Given one existing test-owned owner and a separate valid new-owner request that also includes the existing owner's id",
					() -> ownerDraft(lastNamePrefix, "Existing"));
			CreatedOwner existingCreatedOwner = Allure.step("Given the existing owner has been created through HTTP",
					() -> createOwnerThroughHttp(existingOwner));
			OwnerDraft newOwner = ownerDraft(lastNamePrefix, "New");

			// When
			HttpResponse creationResponse = Allure.step(
					"When the user submits the new-owner request through the public owner creation HTTP endpoint",
					() -> submitNewOwner(newOwner, existingCreatedOwner.id()));

			// Then
			Allure.step(
					"Then the system creates a different owner profile for the submitted details, and the existing owner remains unchanged",
					() -> {
						attachHttpEvidence("Owner creation response with client-supplied id", creationResponse);
						assertThat(creationResponse.statusCode()).isBetween(300, 399);

						CreatedOwner newlyCreatedOwner = createdOwnerFromResponse(newOwner, creationResponse);
						assertThat(newlyCreatedOwner.id()).isNotEqualTo(existingCreatedOwner.id());

						HttpResponse newProfileResponse = openOwnerProfile(newlyCreatedOwner);
						HttpResponse existingProfileResponse = openOwnerProfile(existingCreatedOwner);
						attachHttpEvidence("New owner profile response", newProfileResponse);
						attachHttpEvidence("Existing owner profile response", existingProfileResponse);

						assertThat(newProfileResponse.statusCode()).isEqualTo(200);
						assertThat(existingProfileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(newProfileResponse.asString(), newOwner);
						assertOwnerPageShows(existingProfileResponse.asString(), existingOwner);
						assertOwnerPageDoesNotShow(existingProfileResponse.asString(), newOwner);
					});
		}
		finally {
			Allure.step("Cleanup both owner records created for this test",
					() -> cleanupOwnersByLastNamePrefix(lastNamePrefix));
		}
	}

}
