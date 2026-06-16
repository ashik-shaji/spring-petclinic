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

package org.springframework.samples.petclinic.e2e.owners;

import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OwnerDetailsE2eTests extends OwnerE2eTestSupport {

	@Test
	void existingOwnerProfileShowsContactPetsAndVisits() throws Exception {
		// Behavior: Opening an existing owner profile displays that owner's contact
		// details and associated pets and visits.

		// Arrange
		String jeanColemanProfile = "/owners/6";

		// Act
		HttpResponse<String> response = get(jeanColemanProfile);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Owner Information", "Jean Coleman", "105 N. Lake St.", "Monona",
				"6085552654", "Samantha", "Max", "rabies shot", "neutered");
	}

	@Test
	void missingOwnerProfileReturnsErrorPageWithoutExistingOwnerData() throws Exception {
		// Behavior: Opening a non-existent owner profile returns an error response
		// instead of displaying another owner's data.

		// Arrange
		String missingOwnerProfile = "/owners/999999";

		// Act
		HttpResponse<String> response = get(missingOwnerProfile);

		// Assert
		assertThat(response.statusCode()).isBetween(400, 599);
		assertContainsAll(response.body(), "Something happened");
		assertThat(response.body()).doesNotContain("George Franklin", "Betty Davis", "6085551023");
	}

}
