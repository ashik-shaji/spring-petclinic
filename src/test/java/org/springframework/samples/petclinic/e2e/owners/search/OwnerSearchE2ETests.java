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

package org.springframework.samples.petclinic.e2e.owners.search;

import java.util.concurrent.atomic.AtomicReference;

import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.ResponseEntity;
import org.springframework.samples.petclinic.e2e.owners.OwnerE2ETestSupport;

@Epic("Backend API E2E")
@Feature("Owners")
class OwnerSearchE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open the owner search page and start searching or adding owners")
	@Description("A clinic user can open the owner search page and see the controls needed to search existing owners or start adding a new owner.")
	void userCanOpenTheOwnerSearchPageAndStartSearchingOrAddingOwners() {
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		Allure.step("Given the PetClinic application is running with the standard clinic data loaded.", () -> {
		});
		Allure.step("When the user requests the owner search page.", () -> response.set(getPage("/owners/find")));
		Allure.step(
				"Then the response is successful and the page shows the owner search experience with search and add options.",
				() -> {
					assertSuccessfulPage(response.get());
					assertPageTextContains(response.get(), "Find Owners", "Last Name", "Find Owner", "Add Owner");
				});
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A broad owner search returns a paginated list with visible owner contact details")
	@Description("A broad owner search returns a paginated owner list that includes multiple clinic owners and their visible contact details.")
	void broadOwnerSearchReturnsPaginatedListWithVisibleOwnerContactDetails() {
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		Allure.step("Given the standard clinic data contains more than one owner.", () -> {
		});
		Allure.step("When the user searches owners without entering a last name.",
				() -> response.set(getPage("/owners?page=1&lastName=")));
		Allure.step(
				"Then the owner list shows multiple owners with names, contact details, and associated pets when present.",
				() -> {
					assertSuccessfulPage(response.get());
					assertPageTextContains(response.get(), "Owners", "George Franklin", "110 W. Liberty St.", "Madison",
							"6085551023", "Betty Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749", "Leo",
							"Basil");
				});
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Searching by a last-name prefix shows only owners matching that prefix")
	@Description("Searching by a last-name prefix shows only owners whose last names match that prefix.")
	void searchingByLastNamePrefixShowsOnlyMatchingOwners() {
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		Allure.step(
				"Given the clinic has owners whose last names start with Davis and another owner with a different last name.",
				() -> {
				});
		Allure.step("When the user searches owners by the Davis last-name prefix.",
				() -> response.set(getPage("/owners?page=1&lastName=Dav")));
		Allure.step("Then the owner list includes matching owners and excludes a non-matching owner identity.", () -> {
			assertSuccessfulPage(response.get());
			assertPageTextContains(response.get(), "Betty Davis", "Harold Davis", "6085551749", "6085553198");
			assertPageTextDoesNotContain(response.get(), "George Franklin", "6085551023");
		});
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Searching for a unique owner last name opens that owner's profile")
	@Description("Searching for a last name that matches exactly one owner takes the user to that owner's profile.")
	void searchingForUniqueOwnerLastNameOpensThatOwnersProfile() {
		AtomicReference<ResponseEntity<String>> searchResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> profileResponse = new AtomicReference<>();

		Allure.step("Given the clinic has exactly one owner named Franklin and other owners with different last names.",
				() -> {
				});
		Allure.step("When the user searches for Franklin.",
				() -> searchResponse.set(getPage("/owners?page=1&lastName=Franklin")));
		Allure.step("Then the search response takes the user to the matching owner profile.",
				() -> profileResponse.set(finalPageFrom(searchResponse.get())));
		Allure.step("Then the requested owner's name and contact details are visible.", () -> {
			assertSuccessfulPage(profileResponse.get());
			assertPageTextContains(profileResponse.get(), "Owner Information", "George Franklin", "110 W. Liberty St.",
					"Madison", "6085551023");
			assertPageTextDoesNotContain(profileResponse.get(), "Betty Davis", "6085551749");
		});
	}

}
