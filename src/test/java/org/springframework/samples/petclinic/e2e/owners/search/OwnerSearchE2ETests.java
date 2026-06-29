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
@Story("Owner Search")
class OwnerSearchE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("Searching by a last-name prefix that matches exactly one owner opens that owner's profile.")
	void searchByLastNamePrefixWithOneMatchOpensThatOwnerProfile() {
		Allure
			.description("Searching by a last-name prefix that matches exactly one owner opens that owner's profile.");
		String targetPrefix = uniqueLastNamePrefix("single");
		String otherPrefix = uniqueLastNamePrefix("other");
		rememberCleanupPrefix(targetPrefix);
		rememberCleanupPrefix(otherPrefix);

		try {
			// Given
			OwnerDraft targetOwner = Allure.step(
					"Given one test-owned owner with a unique last-name prefix, and a second test-owned owner with a different last-name prefix",
					() -> ownerDraft(targetPrefix, "Target"));
			OwnerDraft otherOwner = ownerDraft(otherPrefix, "Other");
			Allure.step("Given both owners have been created through HTTP", () -> {
				createOwnerThroughHttp(targetOwner);
				createOwnerThroughHttp(otherOwner);
			});

			// When
			HttpResponse searchResponse = Allure.step("When the user searches owners by the unique last-name prefix",
					() -> searchOwners(targetOwner.lastName(), 1));

			// Then
			Allure.step(
					"Then the system redirects to the matching owner's profile, and the profile shows that owner's details without showing the nonmatching owner",
					() -> {
						attachHttpEvidence("Single-match owner search response", searchResponse);
						assertThat(searchResponse.statusCode()).isBetween(300, 399);

						HttpResponse profileResponse = openPath(responseLocationPath(searchResponse));
						attachHttpEvidence("Single-match owner profile response", profileResponse);

						assertThat(profileResponse.statusCode()).isEqualTo(200);
						assertOwnerPageShows(profileResponse.asString(), targetOwner);
						assertOwnerPageDoesNotShow(profileResponse.asString(), otherOwner);
					});
		}
		finally {
			Allure.step("Cleanup owners created for single-match search", () -> {
				cleanupOwnersByLastNamePrefix(targetPrefix);
				cleanupOwnersByLastNamePrefix(otherPrefix);
			});
		}
	}

	@Test
	@DisplayName("Searching by a last-name prefix that matches multiple owners returns an owner list containing the matching owners and excluding nonmatching test-owned owners.")
	void searchByLastNamePrefixWithMultipleMatchesReturnsOnlyMatchingOwners() {
		Allure.description(
				"Searching by a last-name prefix that matches multiple owners returns an owner list containing the matching owners and excluding nonmatching test-owned owners.");
		String sharedPrefix = uniqueLastNamePrefix("multi");
		String otherPrefix = uniqueLastNamePrefix("skip");
		rememberCleanupPrefix(sharedPrefix);
		rememberCleanupPrefix(otherPrefix);

		try {
			// Given
			OwnerDraft firstMatchingOwner = Allure.step(
					"Given at least two test-owned owners share the same unique last-name prefix, and another test-owned owner has a different prefix",
					() -> ownerDraft(sharedPrefix, "Alpha"));
			OwnerDraft secondMatchingOwner = ownerDraft(sharedPrefix, "Beta");
			OwnerDraft nonmatchingOwner = ownerDraft(otherPrefix, "Gamma");
			Allure.step("Given all proof owners have been created through HTTP", () -> {
				createOwnerThroughHttp(firstMatchingOwner);
				createOwnerThroughHttp(secondMatchingOwner);
				createOwnerThroughHttp(nonmatchingOwner);
			});

			// When
			HttpResponse searchResponse = Allure.step("When the user searches owners by the shared last-name prefix",
					() -> searchOwners(sharedPrefix, 1));

			// Then
			Allure.step(
					"Then the system returns an owner list that shows both matching owners and does not show the nonmatching test-owned owner",
					() -> {
						attachHttpEvidence("Multiple-match owner search response", searchResponse);
						assertThat(searchResponse.statusCode()).isEqualTo(200);

						String body = searchResponse.asString();
						assertOwnerPageShows(body, firstMatchingOwner);
						assertOwnerPageShows(body, secondMatchingOwner);
						assertOwnerPageDoesNotShow(body, nonmatchingOwner);
					});
		}
		finally {
			Allure.step("Cleanup owners created for multiple-match search", () -> {
				cleanupOwnersByLastNamePrefix(sharedPrefix);
				cleanupOwnersByLastNamePrefix(otherPrefix);
			});
		}
	}

	@Test
	@DisplayName("Searching for a last-name prefix with no matching owner keeps the user on the find owners page with a not-found validation message.")
	void searchWithNoMatchingOwnerShowsFindOwnersNotFoundMessage() {
		Allure.description(
				"Searching for a last-name prefix with no matching owner keeps the user on the find owners page with a not-found validation message.");
		String unmatchedPrefix = uniqueLastNamePrefix("nomatch");

		// Given
		Allure.step("Given a unique last-name prefix that no owner uses", () -> {
		});

		// When
		HttpResponse searchResponse = Allure.step("When the user searches owners by that prefix",
				() -> searchOwners(unmatchedPrefix, 1));

		// Then
		Allure.step(
				"Then the system returns the find owners page with a visible not-found message instead of opening an owner profile or returning the owner list",
				() -> {
					attachHttpEvidence("No-match owner search response", searchResponse);
					assertThat(searchResponse.statusCode()).isEqualTo(200);
					assertThat(searchResponse.asString()).contains("Find Owners", "has not been found");
					assertThat(searchResponse.asString()).doesNotContain("Owner Information");
				});
	}

}
