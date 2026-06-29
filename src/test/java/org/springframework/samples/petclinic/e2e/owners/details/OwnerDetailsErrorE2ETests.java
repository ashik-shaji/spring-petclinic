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
class OwnerDetailsErrorE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("Opening an owner profile for an id that does not exist returns a public not-found response instead of a generic server error.")
	void missingOwnerProfileReturnsPublicNotFoundResponse() {
		Allure.description(
				"Opening an owner profile for an id that does not exist returns a public not-found response instead of a generic server error.");

		// Given
		int missingOwnerId = Allure.step(
				"Given an owner id that is not assigned to any owner in the current test database",
				this::missingOwnerId);

		// When
		HttpResponse profileResponse = Allure.step("When the user opens the owner profile for that missing id",
				() -> openPath("/owners/" + missingOwnerId));

		// Then
		Allure.step(
				"Then the system returns the public not-found response and does not expose a generic internal-server-error contract",
				() -> {
					attachHttpEvidence("Missing owner profile response", profileResponse);
					assertThat(profileResponse.statusCode()).isEqualTo(404);
					assertThat(profileResponse.asString()).containsIgnoringCase("not found");
					assertThat(profileResponse.asString()).doesNotContain("An internal server error occurred");
				});
	}

}
