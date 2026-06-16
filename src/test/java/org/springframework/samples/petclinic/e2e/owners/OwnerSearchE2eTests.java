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

class OwnerSearchE2eTests extends OwnerE2eTestSupport {

	@Test
	void ownerSearchPageShowsBlankLookupFormAndAddOwnerAction() throws Exception {
		// Behavior: A clinic user can open the owner search page and see a blank owner
		// lookup form with an option to add a new owner.

		// Arrange
		String searchPage = "/owners/find";

		// Act
		HttpResponse<String> response = get(searchPage);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Find Owners", "name=\"lastName\"", "Find Owner", "Add Owner",
				"href=\"/owners/new\"");
	}

	@Test
	void ownerSearchWithoutLastNameValueReturnsPagedOwnerList() throws Exception {
		// Behavior: Searching owners without a last-name value returns a paged owner
		// list instead of treating the missing search value as invalid.

		// Arrange
		String broadSearch = "/owners?page=1";

		// Act
		HttpResponse<String> response = get(broadSearch);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Owners", "George Franklin", "Betty Davis", "Peter McTavish", "pages",
				"title=\"Next\"");
	}

	@Test
	void ownerSearchWithSingleLastNameMatchRedirectsToOwnerDetails() throws Exception {
		// Behavior: Searching for a last name that matches exactly one owner redirects
		// the client to that owner's detail page.

		// Arrange
		String singleMatchSearch = "/owners?lastName=Franklin";

		// Act
		HttpResponse<String> redirect = get(singleMatchSearch);
		HttpResponse<String> details = followRedirect(redirect);

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).isEqualTo("/owners/1");
		assertSuccessfulHtml(details);
		assertContainsAll(details.body(), "Owner Information", "George Franklin", "110 W. Liberty St.", "Madison",
				"6085551023");
	}

	@Test
	void ownerSearchWithLastNamePrefixReturnsAllMatchingOwners() throws Exception {
		// Behavior: Searching for a last-name prefix that matches multiple owners
		// returns a results list containing each matching owner.

		// Arrange
		String multipleMatchSearch = "/owners?lastName=Da";

		// Act
		HttpResponse<String> response = get(multipleMatchSearch);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Owners", "Betty Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749",
				"Harold Davis", "563 Friendly St.", "Windsor", "6085553198");
	}

}
