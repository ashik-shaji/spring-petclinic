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
import java.util.ArrayList;
import java.util.List;

import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;

@Epic("Backend API E2E")
@Feature("Owner")
class SearchOwnersE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Search Owners")
	@DisplayName("A clinic user can open the owner search page and see the owner search action.")
	@Description("A clinic user can open the owner search page and see the owner search action.")
	void clinicUserCanOpenOwnerSearchPageAndSeeSearchAction() throws Exception {
		// Given
		io.qameta.allure.Allure.step("Given the clinic application is running", () -> {
		});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step("When the user requests the owner search page",
				() -> getHtml("/owners/find"));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns a successful response with the Find Owners page and the Add Owner action available",
				() -> {
					attachHttpResponse("GET /owners/find", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body()).contains("Find Owners", "Add Owner");
				});
	}

	@Test
	@Story("Search Owners")
	@DisplayName("Searching by a last-name prefix shows owners whose last names start with that prefix and excludes owners with other last names.")
	@Description("Searching by a last-name prefix shows owners whose last names start with that prefix and excludes owners with other last names.")
	void searchingByLastNamePrefixShowsMatchingOwnersOnly() throws Exception {
		String sharedPrefix = uniqueLastNamePrefix("Srch");
		OwnerForm firstMatch = uniqueOwnerWithLastName(sharedPrefix + "Alpha");
		OwnerForm secondMatch = uniqueOwnerWithLastName(sharedPrefix + "Beta");
		OwnerForm nonMatch = uniqueOwnerWithLastName(uniqueLastNamePrefix("Other"));

		// Given
		io.qameta.allure.Allure.step(
				"Given the clinic application has two test-owned owners with the same unique last-name prefix and one test-owned owner with a different last-name prefix",
				() -> {
					createOwnerThroughPublicWorkflow(firstMatch);
					createOwnerThroughPublicWorkflow(secondMatch);
					createOwnerThroughPublicWorkflow(nonMatch);
				});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure
			.step("When the user searches owners by the shared prefix", () -> searchOwnersByLastName(sharedPrefix, 1));

		// Then
		io.qameta.allure.Allure.step(
				"Then the owner results page shows both matching owners and does not show the owner with the different prefix",
				() -> {
					attachHttpResponse("GET /owners by shared last-name prefix", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body()).contains(firstMatch.firstName(), firstMatch.lastName(),
							firstMatch.telephone(), secondMatch.firstName(), secondMatch.lastName(),
							secondMatch.telephone());
					assertPageDoesNotShowOwner(response.body(), nonMatch);
				});
	}

	@Test
	@Story("Search Owners")
	@DisplayName("Searching for a last name that matches exactly one owner opens that owner's profile.")
	@Description("Searching for a last name that matches exactly one owner opens that owner's profile.")
	void searchingByUniqueLastNameRedirectsToMatchingOwnerProfile() throws Exception {
		OwnerForm matchingOwner = uniqueOwner("Exact", "Unique");
		OwnerForm otherOwner = uniqueOwner("Exact", "Other");

		// Given
		int matchingOwnerId = io.qameta.allure.Allure.step(
				"Given the clinic application has one test-owned owner with a unique last name and another test-owned owner with a different last name",
				() -> {
					int createdMatchingOwnerId = createOwnerThroughPublicWorkflow(matchingOwner);
					createOwnerThroughPublicWorkflow(otherOwner);
					return createdMatchingOwnerId;
				});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user searches owners by the unique last name",
				() -> searchOwnersByLastName(matchingOwner.lastName(), 1));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application redirects to the matching owner's profile and the profile shows that owner's contact details, not the other owner's details",
				() -> {
					attachHttpResponse("GET /owners by exact unique last name", response);
					assertRedirectsToOwnerProfile(response, matchingOwnerId);

					HttpResponse<String> profile = followRedirect(response);
					attachHttpResponse("GET redirected owner profile", profile);
					assertThat(profile.statusCode()).isEqualTo(OK.value());
					assertPageShowsOwner(profile.body(), matchingOwner);
					assertPageDoesNotShowOwner(profile.body(), otherOwner);
				});
	}

	@Test
	@Story("Search Owners")
	@DisplayName("Searching without a last name shows an owner list instead of rejecting the request.")
	@Description("Searching without a last name shows an owner list instead of rejecting the request.")
	void searchingWithoutLastNameShowsOwnerList() throws Exception {
		OwnerForm firstOwner = uniqueOwner("Broad", "ListA");
		OwnerForm secondOwner = uniqueOwner("Broad", "ListB");

		// Given
		int pageWithCreatedOwners = io.qameta.allure.Allure
			.step("Given the clinic application has at least two owners available, including test-owned owners", () -> {
				createOwnerThroughPublicWorkflow(firstOwner);
				createOwnerThroughPublicWorkflow(secondOwner);
				return lastOwnerListPage();
			});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user searches owners without entering a last name",
				() -> searchOwnersWithoutLastName(pageWithCreatedOwners));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns an owners list and the list includes available owner names and contact details",
				() -> {
					attachHttpResponse("GET /owners without last name", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertThat(response.body()).contains("Owners");
					assertThat(response.body()).contains(firstOwner.telephone()).contains(secondOwner.telephone());
				});
	}

	@Test
	@Story("Search Owners")
	@DisplayName("Searching for an owner last name with no matches shows not-found feedback instead of an empty owner list.")
	@Description("Searching for an owner last name with no matches shows not-found feedback instead of an empty owner list.")
	void searchingForUnmatchedLastNameShowsNotFoundFeedback() throws Exception {
		String unmatchedPrefix = uniqueLastNamePrefix("Absent");

		// Given
		io.qameta.allure.Allure.step(
				"Given the clinic application is running and no owner has the unique last-name prefix reserved for the test",
				() -> {
					HttpResponse<String> control = searchOwnersByLastName(unmatchedPrefix, 1);
					attachHttpResponse("GET /owners control search for unmatched prefix", control);
					assertThat(control.statusCode()).isEqualTo(OK.value());
					assertNotFoundFeedback(control.body());
				});

		// When
		HttpResponse<String> response = io.qameta.allure.Allure.step(
				"When the user searches owners by that unmatched last-name prefix",
				() -> searchOwnersByLastName(unmatchedPrefix, 1));

		// Then
		io.qameta.allure.Allure.step(
				"Then the application returns the owner search page with not-found feedback for the last-name search",
				() -> {
					attachHttpResponse("GET /owners unmatched last-name prefix", response);
					assertThat(response.statusCode()).isEqualTo(OK.value());
					assertNotFoundFeedback(response.body());
				});
	}

	@Test
	@Story("Search Owners")
	@DisplayName("The owner list lets a user move through pages when a search returns more owners than fit on one page.")
	@Description("The owner list lets a user move through pages when a search returns more owners than fit on one page.")
	void ownerListLetsUserMoveThroughPagesForLargeSearchResults() throws Exception {
		String sharedPrefix = uniqueLastNamePrefix("Page");
		List<OwnerForm> owners = new ArrayList<>();
		for (int index = 0; index < 7; index++) {
			owners.add(uniqueOwnerWithLastName(sharedPrefix + index));
		}

		// Given
		io.qameta.allure.Allure.step(
				"Given the clinic application has more than one page of test-owned owners that share the same searchable last-name prefix",
				() -> {
					for (OwnerForm owner : owners) {
						createOwnerThroughPublicWorkflow(owner);
					}
				});

		// When
		HttpResponse<String> firstPage = io.qameta.allure.Allure.step(
				"When the user searches by that prefix and then requests the next page of results",
				() -> searchOwnersByLastName(sharedPrefix, 1));
		HttpResponse<String> nextPage = searchOwnersByLastName(sharedPrefix, 2);

		// Then
		io.qameta.allure.Allure.step(
				"Then the first page and next page each return successful owner lists with different matching owners from the same search result set",
				() -> {
					attachHttpResponse("GET /owners paged prefix page 1", firstPage);
					attachHttpResponse("GET /owners paged prefix page 2", nextPage);
					assertThat(firstPage.statusCode()).isEqualTo(OK.value());
					assertThat(nextPage.statusCode()).isEqualTo(OK.value());
					assertThat(firstPage.body()).contains(sharedPrefix);
					assertThat(nextPage.body()).contains(sharedPrefix);
					assertThat(firstPage.body()).isNotEqualTo(nextPage.body());
				});
	}

}
