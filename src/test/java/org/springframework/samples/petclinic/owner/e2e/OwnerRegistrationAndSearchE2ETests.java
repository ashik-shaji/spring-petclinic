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

package org.springframework.samples.petclinic.owner.e2e;

import java.net.URI;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Backend API E2E coverage for owner registration and search workflows.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@DisabledInNativeImage
@DisabledInAotMode
@Tag("backend-e2e")
@Epic("Backend API E2E")
@Feature("Owners")
class OwnerRegistrationAndSearchE2ETests extends OwnerE2ESupport {

	@Test
	@Story("Owner Form Access")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open the new owner form and see all owner fields needed to register an owner.")
	void clinicUserCanOpenTheNewOwnerFormAndSeeAllOwnerFieldsNeededToRegisterAnOwner() {
		// Given
		String newOwnerPath = "/owners/new";

		// When
		ResponseEntity<String> response = getHtml(newOwnerPath);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"add-owner-form\"", "name=\"firstName\"", "name=\"lastName\"",
				"name=\"address\"", "name=\"city\"", "name=\"telephone\"", "Add Owner");
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("A clinic user can create an owner with valid details and then view the saved owner details page.")
	void clinicUserCanCreateAnOwnerWithValidDetailsAndThenViewTheSavedOwnerDetailsPage() {
		// Given
		OwnerForm owner = uniqueOwner("Create");

		// When
		ResponseEntity<String> creation = postOwnerForm("/owners/new", formData(owner));

		// Then
		assertThat(creation.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		redirectedOwnerDetailsPath(creation);
		ResponseEntity<String> details = getHtml(locationPathWithParameters(creation));
		assertThat(details.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(details);
		assertThat(html).contains("New Owner Created");
		assertOwnerDetails(html, owner);
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("The backend keeps an owner from being created when required owner fields are missing.")
	void backendKeepsOwnerFromBeingCreatedWhenRequiredOwnerFieldsAreMissing() {
		// Given
		OwnerForm owner = uniqueOwner("Missing");
		MultiValueMap<String, String> form = formData(owner);
		form.set("address", "");
		form.set("telephone", "");

		// When
		ResponseEntity<String> response = postOwnerForm("/owners/new", form);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"add-owner-form\"").containsAnyOf("is required", "must not be blank");
		assertOwnerSearchReportsNoMatches(owner.lastName());
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("The backend rejects a new owner when the telephone number is not exactly 10 digits.")
	void backendRejectsNewOwnerWhenTelephoneNumberIsNotExactlyTenDigits() {
		// Given
		OwnerForm owner = uniqueOwner("BadPhone");
		MultiValueMap<String, String> form = formData(owner);
		form.set("telephone", "ABC123");

		// When
		ResponseEntity<String> response = postOwnerForm("/owners/new", form);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"add-owner-form\"", "Telephone must be a 10-digit number");
		assertOwnerSearchReportsNoMatches(owner.lastName());
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.NORMAL)
	@DisplayName("The backend rejects a new owner when first name or last name exceeds the supported owner name length.")
	void backendRejectsNewOwnerWhenFirstNameOrLastNameExceedsTheSupportedOwnerNameLength() {
		// Given
		OwnerForm owner = uniqueOwner("LongName");
		OwnerForm ownerWithOverlongFirstName = new OwnerForm("ABCDEFGHIJKLMNOPQRSTUVWXYZABCDE", owner.lastName(),
				owner.address(), owner.city(), owner.telephone());

		// When
		ResponseEntity<String> response = postOwnerForm("/owners/new", formData(ownerWithOverlongFirstName));

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"add-owner-form\"").containsAnyOf("size must be between", "length");
		assertOwnerSearchReportsNoMatches(owner.lastName());
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("The backend assigns the owner identifier during creation even if the form submission includes an owner id value.")
	void backendAssignsOwnerIdentifierDuringCreationEvenIfFormSubmissionIncludesOwnerIdValue() {
		// Given
		OwnerForm owner = uniqueOwner("CreateId");
		MultiValueMap<String, String> form = formData(owner);
		form.add("id", "1");

		// When
		ResponseEntity<String> creation = postOwnerForm("/owners/new", form);

		// Then
		assertThat(creation.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		String detailsPath = redirectedOwnerDetailsPath(creation);
		assertThat(detailsPath).isNotEqualTo("/owners/1");

		String createdOwnerDetails = requireBody(getHtml(detailsPath));
		assertOwnerDetails(createdOwnerDetails, owner);

		String seededOwnerDetails = requireBody(getHtml("/owners/1"));
		assertSeededGeorgeFranklinDetails(seededOwnerDetails);
		assertThat(seededOwnerDetails).doesNotContain(owner.firstName(), owner.lastName());
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open the owner search form and see the controls for searching and adding owners.")
	void clinicUserCanOpenOwnerSearchFormAndSeeControlsForSearchingAndAddingOwners() {
		// Given
		String findOwnersPath = "/owners/find";

		// When
		ResponseEntity<String> response = getHtml(findOwnersPath);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"search-owner-form\"", "name=\"lastName\"", "Find Owner", "Add Owner",
				"/owners/new");
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can request owners without a last name filter and receive a paginated owners list.")
	void clinicUserCanRequestOwnersWithoutLastNameFilterAndReceivePaginatedOwnersList() {
		// Given
		URI allOwnersSearch = ownersSearch("");

		// When
		ResponseEntity<String> response = getHtml(allOwnersSearch);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"owners\"", "George Franklin", "Betty Davis", "pages", "fa-step-forward");
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.NORMAL)
	@DisplayName("A clinic user searching with the beginning of an owner last name receives owners whose last names start with that value.")
	void clinicUserSearchingWithBeginningOfOwnerLastNameReceivesOwnersWhoseLastNamesStartWithThatValue() {
		// Given
		URI davisPrefixSearch = ownersSearch("Da");

		// When
		ResponseEntity<String> response = getHtml(davisPrefixSearch);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"owners\"", "Betty Davis", "Harold Davis");
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("The backend tells the user when no owners match the searched last name.")
	void backendTellsUserWhenNoOwnersMatchTheSearchedLastName() {
		// Given
		String missingLastName = uniqueLastName("NoMatch");

		// When
		ResponseEntity<String> response = getHtml(ownersSearch(missingLastName));

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("Find Owners").containsAnyOf("has not been found", "not found");
		assertThat(html).doesNotContain("id=\"owners\"");
	}

}
