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

package org.springframework.samples.petclinic.e2e.owners.update;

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
@Story("Owner Update")
class OwnerUpdateE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("A clinic user can update an existing owner's contact details and see the updated details on that owner's profile.")
	void updateExistingOwnerWithValidContactDetailsAndSeeUpdatedProfile() {
		Allure.description(
				"A clinic user can update an existing owner's contact details and see the updated details on that owner's profile.");
		String targetPrefix = uniqueLastNamePrefix("update");
		String otherPrefix = uniqueLastNamePrefix("stable");
		rememberCleanupPrefix(targetPrefix);
		rememberCleanupPrefix(otherPrefix);

		try {
			// Given
			OwnerDraft targetOwner = Allure.step(
					"Given two different test-owned owners exist, and one owner has new valid contact details ready to submit",
					() -> ownerDraft(targetPrefix, "Original"));
			OwnerDraft otherOwner = ownerDraft(otherPrefix, "Other");
			CreatedOwner targetCreatedOwner = Allure.step("Given the target owner has been created through HTTP",
					() -> createOwnerThroughHttp(targetOwner));
			CreatedOwner otherCreatedOwner = Allure.step("Given the contrasting owner has been created through HTTP",
					() -> createOwnerThroughHttp(otherOwner));
			OwnerDraft updatedOwner = ownerDraft(targetPrefix, "Updated");

			// When
			HttpResponse updateResponse = Allure.step(
					"When the user submits the valid update for the first owner's profile",
					() -> submitOwnerUpdate(targetCreatedOwner, updatedOwner));

			// Then
			Allure.step(
					"Then the system redirects back to the first owner's profile, shows the updated details there, and leaves the second owner's details unchanged",
					() -> {
						attachHttpEvidence("Valid owner update response", updateResponse);
						assertThat(updateResponse.statusCode()).isBetween(300, 399);

						HttpResponse updatedProfileResponse = openOwnerProfile(targetCreatedOwner);
						HttpResponse otherProfileResponse = openOwnerProfile(otherCreatedOwner);
						attachHttpEvidence("Updated owner profile response", updatedProfileResponse);
						attachHttpEvidence("Contrasting owner profile after update response", otherProfileResponse);

						assertThat(updatedProfileResponse.statusCode()).isEqualTo(200);
						assertThat(otherProfileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(updatedProfileResponse.asString(), updatedOwner);
						assertOwnerPageDoesNotShow(updatedProfileResponse.asString(), targetOwner);
						assertOwnerPageShows(otherProfileResponse.asString(), otherOwner);
						assertOwnerPageDoesNotShow(otherProfileResponse.asString(), updatedOwner);
					});
		}
		finally {
			Allure.step("Cleanup owners created for valid owner update", () -> {
				cleanupOwnersByLastNamePrefix(targetPrefix);
				cleanupOwnersByLastNamePrefix(otherPrefix);
			});
		}
	}

	@Test
	@DisplayName("A client cannot update a different owner by sending a different owner id in an update request.")
	void clientSuppliedOwnerIdDoesNotUpdateDifferentOwner() {
		Allure.description(
				"A client cannot update a different owner by sending a different owner id in an update request.");
		String firstOwnerPrefix = uniqueLastNamePrefix("idupdate");
		String secondOwnerPrefix = uniqueLastNamePrefix("idstable");
		rememberCleanupPrefix(firstOwnerPrefix);
		rememberCleanupPrefix(secondOwnerPrefix);

		try {
			// Given
			OwnerDraft firstOwner = Allure.step(
					"Given two different test-owned owners exist, and the update request targets the first owner's profile while also sending the second owner's id",
					() -> ownerDraft(firstOwnerPrefix, "First"));
			OwnerDraft secondOwner = ownerDraft(secondOwnerPrefix, "Second");
			CreatedOwner firstCreatedOwner = Allure.step("Given the first owner has been created through HTTP",
					() -> createOwnerThroughHttp(firstOwner));
			CreatedOwner secondCreatedOwner = Allure.step("Given the second owner has been created through HTTP",
					() -> createOwnerThroughHttp(secondOwner));
			OwnerDraft updatedFirstOwner = ownerDraft(firstOwnerPrefix, "Changed");

			// When
			HttpResponse updateResponse = Allure.step(
					"When the user submits valid contact changes to the first owner's update endpoint",
					() -> submitOwnerUpdate(firstCreatedOwner, updatedFirstOwner, secondCreatedOwner.id()));

			// Then
			Allure.step("Then the first owner reflects the submitted changes, and the second owner remains unchanged",
					() -> {
						attachHttpEvidence("Owner update response with client-supplied id", updateResponse);
						assertThat(updateResponse.statusCode()).isBetween(300, 399);

						HttpResponse firstProfileResponse = openOwnerProfile(firstCreatedOwner);
						HttpResponse secondProfileResponse = openOwnerProfile(secondCreatedOwner);
						attachHttpEvidence("First owner profile after client-supplied id update", firstProfileResponse);
						attachHttpEvidence("Second owner profile after client-supplied id update",
								secondProfileResponse);

						assertThat(firstProfileResponse.statusCode()).isEqualTo(200);
						assertThat(secondProfileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(firstProfileResponse.asString(), updatedFirstOwner);
						assertOwnerPageDoesNotShow(firstProfileResponse.asString(), secondOwner);
						assertOwnerPageShows(secondProfileResponse.asString(), secondOwner);
						assertOwnerPageDoesNotShow(secondProfileResponse.asString(), updatedFirstOwner);
					});
		}
		finally {
			Allure.step("Cleanup owners created for client-supplied update id behavior", () -> {
				cleanupOwnersByLastNamePrefix(firstOwnerPrefix);
				cleanupOwnersByLastNamePrefix(secondOwnerPrefix);
			});
		}
	}

}
