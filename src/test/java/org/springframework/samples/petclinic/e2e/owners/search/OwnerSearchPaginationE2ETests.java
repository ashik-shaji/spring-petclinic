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

import java.util.ArrayList;
import java.util.List;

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
class OwnerSearchPaginationE2ETests extends OwnerE2ESupport {

	@Test
	@DisplayName("A broad owner search returns paginated owner results so users can move between result pages without losing owner records.")
	void broadOwnerSearchReturnsPaginatedOwnerResultsAcrossPages() {
		Allure.description(
				"A broad owner search returns paginated owner results so users can move between result pages without losing owner records.");
		String sharedPrefix = uniqueLastNamePrefix("pages");
		rememberCleanupPrefix(sharedPrefix);

		try {
			// Given
			List<OwnerDraft> owners = Allure
				.step("Given more than five test-owned owners that share a unique searchable last-name prefix", () -> {
					List<OwnerDraft> createdOwners = new ArrayList<>();
					for (int i = 0; i < 6; i++) {
						OwnerDraft owner = ownerDraft(sharedPrefix, "Page" + i);
						createdOwners.add(owner);
						createOwnerThroughHttp(owner);
					}
					return createdOwners;
				});

			// When
			HttpResponse firstPageResponse = Allure.step(
					"When the user searches by that prefix and requests the first result page",
					() -> searchOwners(sharedPrefix, 1));
			HttpResponse secondPageResponse = Allure.step(
					"When the user searches by that prefix and requests the second result page",
					() -> searchOwners(sharedPrefix, 2));

			// Then
			Allure.step(
					"Then the system returns page-specific owner lists where at least one matching owner appears on each page and page navigation indicates multiple pages are available",
					() -> {
						attachHttpEvidence("Paginated owner search first page response", firstPageResponse);
						attachHttpEvidence("Paginated owner search second page response", secondPageResponse);
						assertThat(firstPageResponse.statusCode()).isEqualTo(200);
						assertThat(secondPageResponse.statusCode()).isEqualTo(200);

						String firstPageBody = firstPageResponse.asString();
						String secondPageBody = secondPageResponse.asString();
						String combinedPages = firstPageBody + secondPageBody;

						assertThat(firstPageBody).contains("pages");
						assertThat(owners.stream().anyMatch((owner) -> firstPageBody.contains(owner.fullName())))
							.as("at least one test-owned owner is visible on the first page")
							.isTrue();
						assertThat(owners.stream().anyMatch((owner) -> secondPageBody.contains(owner.fullName())))
							.as("at least one test-owned owner is visible on the second page")
							.isTrue();
						owners.forEach((owner) -> assertOwnerPageShows(combinedPages, owner));
					});
		}
		finally {
			Allure.step("Cleanup owners created for paginated search",
					() -> cleanupOwnersByLastNamePrefix(sharedPrefix));
		}
	}

}
