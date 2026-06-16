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
 * Backend API E2E coverage for owner lookup, details, and update workflows.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@DisabledInNativeImage
@DisabledInAotMode
@Tag("backend-e2e")
@Epic("Backend API E2E")
@Feature("Owners")
class OwnerLookupAndUpdateE2ETests extends OwnerE2ESupport {

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("A clinic user searching by a last name with exactly one matching owner is taken directly to that owner's details page.")
	void clinicUserSearchingByUniqueLastNameIsTakenDirectlyToOwnerDetailsPage() {
		// Given
		URI franklinSearch = ownersSearch("Franklin");

		// When
		ResponseEntity<String> search = getHtml(franklinSearch);

		// Then
		assertThat(search.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		assertThat(locationPath(search)).isEqualTo("/owners/1");
		String html = requireBody(getHtml("/owners/1"));
		assertSeededGeorgeFranklinDetails(html);
		assertThat(html).contains("Pets and Visits", "Leo");
	}

	@Test
	@Story("Owner Search")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user searching by a last name with multiple matching owners receives a list of those owners.")
	void clinicUserSearchingBySharedLastNameReceivesListOfThoseOwners() {
		// Given
		URI davisSearch = ownersSearch("Davis");

		// When
		ResponseEntity<String> response = getHtml(davisSearch);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"owners\"", "Betty Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749",
				"Harold Davis", "563 Friendly St.", "Windsor", "6085553198");
	}

	@Test
	@Story("Owner Details")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("A clinic user can view an existing owner's contact information and associated pets from the owner details page.")
	void clinicUserCanViewExistingOwnerContactInformationAndAssociatedPetsFromOwnerDetailsPage() {
		// Given
		String ownerDetailsPath = "/owners/1";

		// When
		ResponseEntity<String> response = getHtml(ownerDetailsPath);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertSeededGeorgeFranklinDetails(html);
		assertThat(html).contains("Edit Owner", "Add New Pet", "Pets and Visits", "Leo");
	}

	@Test
	@Story("Owner Details")
	@Severity(SeverityLevel.NORMAL)
	@DisplayName("The backend does not display an owner details page for an owner id that does not exist.")
	void backendDoesNotDisplayOwnerDetailsPageForOwnerIdThatDoesNotExist() {
		// Given
		String missingOwnerPath = "/owners/999999";

		// When
		ResponseEntity<String> response = getHtml(missingOwnerPath);

		// Then
		assertThat(response.getStatusCode().is5xxServerError()).isTrue();
		String html = requireBody(response);
		assertThat(html).doesNotContain("Owner Information", "Edit Owner", "Add New Pet");
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open an existing owner for editing and see the current owner details pre-filled in the form.")
	void clinicUserCanOpenExistingOwnerForEditingAndSeeCurrentOwnerDetailsPreFilledInTheForm() {
		// Given
		String editOwnerPath = "/owners/1/edit";

		// When
		ResponseEntity<String> response = getHtml(editOwnerPath);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String html = requireBody(response);
		assertThat(html).contains("id=\"add-owner-form\"", "Update Owner", "value=\"George\"", "value=\"Franklin\"",
				"value=\"110 W. Liberty St.\"", "value=\"Madison\"", "value=\"6085551023\"");
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("A clinic user can update an owner's contact details and then view the changed values on the owner details page.")
	void clinicUserCanUpdateOwnerContactDetailsAndThenViewChangedValuesOnOwnerDetailsPage() {
		// Given
		CreatedOwner existingOwner = createOwnerThroughPublicForm("Update");
		OwnerForm changedOwner = new OwnerForm(existingOwner.owner().firstName(), existingOwner.owner().lastName(),
				"456 Updated Avenue", "Milwaukee", "6085557777");

		// When
		ResponseEntity<String> update = postOwnerForm(existingOwner.path() + "/edit", formData(changedOwner));

		// Then
		assertThat(update.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		assertThat(locationPath(update)).isEqualTo(existingOwner.path());
		String html = requireBody(getHtml(locationPathWithParameters(update)));
		assertThat(html).contains("Owner Values Updated");
		assertOwnerDetails(html, changedOwner);
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("The backend keeps an owner unchanged when an edit submission has invalid owner details.")
	void backendKeepsOwnerUnchangedWhenEditSubmissionHasInvalidOwnerDetails() {
		// Given
		CreatedOwner existingOwner = createOwnerThroughPublicForm("InvalidUpdate");
		MultiValueMap<String, String> invalidUpdate = formData(existingOwner.owner());
		invalidUpdate.set("telephone", "invalid");

		// When
		ResponseEntity<String> response = postOwnerForm(existingOwner.path() + "/edit", invalidUpdate);

		// Then
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		String formHtml = requireBody(response);
		assertThat(formHtml).contains("id=\"add-owner-form\"", "Telephone must be a 10-digit number");
		String detailsHtml = requireBody(getHtml(existingOwner.path()));
		assertOwnerDetails(detailsHtml, existingOwner.owner());
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("The backend updates only the owner identified by the edit URL even if the form body includes a different owner id value.")
	void backendUpdatesOnlyOwnerIdentifiedByEditUrlEvenIfFormBodyIncludesDifferentOwnerIdValue() {
		// Given
		CreatedOwner existingOwner = createOwnerThroughPublicForm("UpdateId");
		OwnerForm changedOwner = new OwnerForm(existingOwner.owner().firstName(), existingOwner.owner().lastName(),
				"789 Submitted Id Road", "Middleton", "6085558888");
		MultiValueMap<String, String> form = formData(changedOwner);
		form.add("id", "1");

		// When
		ResponseEntity<String> update = postOwnerForm(existingOwner.path() + "/edit", form);

		// Then
		assertThat(update.getStatusCode()).isEqualTo(HttpStatus.FOUND);
		String updatedOwnerHtml = requireBody(getHtml(existingOwner.path()));
		assertOwnerDetails(updatedOwnerHtml, changedOwner);

		String seededOwnerHtml = requireBody(getHtml("/owners/1"));
		assertSeededGeorgeFranklinDetails(seededOwnerHtml);
		assertThat(seededOwnerHtml).doesNotContain(changedOwner.address(), changedOwner.city(),
				changedOwner.telephone());
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.NORMAL)
	@DisplayName("The backend does not display an edit form for an owner id that does not exist.")
	void backendDoesNotDisplayEditFormForOwnerIdThatDoesNotExist() {
		// Given
		String missingOwnerEditPath = "/owners/999999/edit";

		// When
		ResponseEntity<String> response = getHtml(missingOwnerEditPath);

		// Then
		assertThat(response.getStatusCode().is5xxServerError()).isTrue();
		String html = requireBody(response);
		assertThat(html).doesNotContain("id=\"add-owner-form\"", "Update Owner");
	}

}
