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
class OwnerUpdateValidationE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("The system rejects invalid owner updates and preserves the owner's previous valid contact details.")
	void rejectInvalidOwnerUpdateAndPreservePreviousContactDetails() {
		Allure.description(
				"The system rejects invalid owner updates and preserves the owner's previous valid contact details.");
		String lastNamePrefix = uniqueLastNamePrefix("badupdate");
		rememberCleanupPrefix(lastNamePrefix);

		try {
			// Given
			OwnerDraft originalOwner = Allure.step(
					"Given a test-owned owner exists with valid contact details, and an update request has blank required fields or a telephone number that is not ten digits",
					() -> ownerDraft(lastNamePrefix, "Original"));
			CreatedOwner createdOwner = Allure.step("Given the owner has been created through HTTP",
					() -> createOwnerThroughHttp(originalOwner));
			OwnerDraft invalidUpdate = new OwnerDraft("E2EInvalid", originalOwner.lastName(), "", "Madison", "555");

			// When
			HttpResponse updateResponse = Allure.step("When the user submits the invalid update for that owner",
					() -> submitOwnerUpdate(createdOwner, invalidUpdate));

			// Then
			Allure.step(
					"Then the system returns the owner form with validation feedback, and reopening the owner profile shows the original valid contact details",
					() -> {
						attachHttpEvidence("Invalid owner update response", updateResponse);
						assertThat(updateResponse.statusCode()).isEqualTo(200);
						assertThat(updateResponse.asString()).contains("Owner", "must not be blank",
								"Telephone must be a 10-digit number");

						HttpResponse profileResponse = openOwnerProfile(createdOwner);
						attachHttpEvidence("Owner profile after rejected update response", profileResponse);

						assertThat(profileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(profileResponse.asString(), originalOwner);
						assertOwnerPageDoesNotShow(profileResponse.asString(), invalidUpdate);
					});
		}
		finally {
			Allure.step("Cleanup owner created for invalid owner update",
					() -> cleanupOwnersByLastNamePrefix(lastNamePrefix));
		}
	}

}
