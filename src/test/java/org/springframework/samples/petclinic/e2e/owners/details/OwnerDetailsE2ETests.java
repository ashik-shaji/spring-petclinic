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

package org.springframework.samples.petclinic.e2e.owners.details;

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
@Story("Owner Details")
class OwnerDetailsE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("Opening an owner profile by id shows the requested owner's contact details and does not show another owner's details.")
	void openOwnerProfileByIdShowsRequestedOwnerOnly() {
		Allure.description(
				"Opening an owner profile by id shows the requested owner's contact details and does not show another owner's details.");
		String requestedPrefix = uniqueLastNamePrefix("detail");
		String otherPrefix = uniqueLastNamePrefix("other");
		rememberCleanupPrefix(requestedPrefix);
		rememberCleanupPrefix(otherPrefix);

		try {
			// Given
			OwnerDraft requestedOwner = Allure.step(
					"Given two different test-owned owners have been created and their profile locations are known",
					() -> ownerDraft(requestedPrefix, "Requested"));
			OwnerDraft otherOwner = ownerDraft(otherPrefix, "Other");
			CreatedOwner requestedCreatedOwner = Allure.step("Given the requested owner has been created through HTTP",
					() -> createOwnerThroughHttp(requestedOwner));
			Allure.step("Given the contrasting owner has been created through HTTP",
					() -> createOwnerThroughHttp(otherOwner));

			// When
			HttpResponse profileResponse = Allure.step("When the user opens the first owner's profile location",
					() -> openOwnerProfile(requestedCreatedOwner));

			// Then
			Allure.step(
					"Then the profile shows the first owner's name, address, city, and telephone number, and it does not show the second owner's unique contact details",
					() -> {
						attachHttpEvidence("Requested owner profile response", profileResponse);
						assertThat(profileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(profileResponse.asString(), requestedOwner);
						assertOwnerPageDoesNotShow(profileResponse.asString(), otherOwner);
					});
		}
		finally {
			Allure.step("Cleanup owners created for owner details", () -> {
				cleanupOwnersByLastNamePrefix(requestedPrefix);
				cleanupOwnersByLastNamePrefix(otherPrefix);
			});
		}
	}

}
