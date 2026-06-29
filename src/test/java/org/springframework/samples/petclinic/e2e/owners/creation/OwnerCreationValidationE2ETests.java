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
class OwnerCreationValidationE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("The system rejects a new owner request with blank required contact fields and does not create a searchable owner.")
	void rejectNewOwnerWithBlankRequiredFieldsWithoutCreatingSearchableOwner() {
		Allure.description(
				"The system rejects a new owner request with blank required contact fields and does not create a searchable owner.");
		String lastNamePrefix = uniqueLastNamePrefix("blank");
		rememberCleanupPrefix(lastNamePrefix);

		try {
			// Given
			OwnerDraft invalidOwner = Allure.step(
					"Given a new owner request where one or more required fields such as first name, last name, address, city, or telephone are blank",
					() -> ownerDraftWithRequiredBlanks(lastNamePrefix));

			// When
			HttpResponse creationResponse = Allure.step(
					"When the user submits the invalid owner details through the public owner creation HTTP endpoint",
					() -> submitNewOwner(invalidOwner));

			// Then
			Allure.step(
					"Then the system returns the owner form with validation feedback, and searching for the submitted owner identity does not open a created owner profile",
					() -> {
						attachHttpEvidence("Blank owner creation response", creationResponse);
						assertThat(creationResponse.statusCode()).isEqualTo(200);
						assertThat(creationResponse.asString()).contains("Owner", "must not be blank");

						HttpResponse searchResponse = searchOwners(invalidOwner.lastName(), 1);
						attachHttpEvidence("Search response after blank owner rejection", searchResponse);

						assertThat(searchResponse.statusCode()).isEqualTo(200);
						assertThat(searchResponse.asString()).contains("has not been found");
					});
		}
		finally {
			Allure.step("Cleanup any owner data accidentally created by the invalid request",
					() -> cleanupOwnersByLastNamePrefix(lastNamePrefix));
		}
	}

	@Test
	@DisplayName("The system rejects a new owner request when the telephone number is not exactly ten digits.")
	void rejectNewOwnerWhenTelephoneIsNotExactlyTenDigits() {
		Allure
			.description("The system rejects a new owner request when the telephone number is not exactly ten digits.");
		String lastNamePrefix = uniqueLastNamePrefix("phone");
		rememberCleanupPrefix(lastNamePrefix);
		String[] invalidTelephones = { "12345", "12345678901", "12345abc90", "123-456-7890" };

		try {
			for (int index = 0; index < invalidTelephones.length; index++) {
				String invalidTelephone = invalidTelephones[index];
				String suffix = "BadPhone" + index;

				// Given
				OwnerDraft invalidOwner = Allure.step(
						"Given a unique new owner request with valid name, address, and city, but telephone value "
								+ invalidTelephone,
						() -> ownerDraftWithTelephone(lastNamePrefix, suffix, invalidTelephone));

				// When
				HttpResponse creationResponse = Allure.step(
						"When the user submits the owner details through the public owner creation HTTP endpoint",
						() -> submitNewOwner(invalidOwner));

				// Then
				Allure.step(
						"Then the system returns validation feedback for the telephone number, and the invalid owner is not retrievable by last-name search",
						() -> {
							attachHttpEvidence("Invalid telephone owner creation response", creationResponse);
							assertThat(creationResponse.statusCode()).isEqualTo(200);
							assertThat(creationResponse.asString()).contains("Telephone must be a 10-digit number");

							HttpResponse searchResponse = searchOwners(invalidOwner.lastName(), 1);
							attachHttpEvidence("Search response after invalid telephone rejection", searchResponse);

							assertThat(searchResponse.statusCode()).isEqualTo(200);
							assertThat(searchResponse.asString()).contains("has not been found");
							assertThat(searchResponse.asString()).doesNotContain(invalidOwner.fullName(),
									invalidOwner.telephone());
						});
			}
		}
		finally {
			Allure.step("Cleanup any owner data accidentally created by invalid telephone requests",
					() -> cleanupOwnersByLastNamePrefix(lastNamePrefix));
		}
	}

}
