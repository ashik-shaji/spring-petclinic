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
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OwnerCreationE2eTests extends OwnerE2eTestSupport {

	@Test
	void addOwnerFormShowsRequiredOwnerContactFields() throws Exception {
		// Behavior: A clinic user can open the add-owner form and see the required
		// owner contact fields.

		// Arrange
		String addOwnerForm = "/owners/new";

		// Act
		HttpResponse<String> response = get(addOwnerForm);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Owner", "name=\"firstName\"", "name=\"lastName\"", "name=\"address\"",
				"name=\"city\"", "name=\"telephone\"", "Add Owner");
	}

	@Test
	void validOwnerContactDetailsCreateOwnerAndRedirectToNewProfile() throws Exception {
		// Behavior: Submitting valid owner contact details creates a new owner and
		// redirects to a profile page showing the submitted details.

		// Arrange
		OwnerForm newOwner = uniqueOwner("Create");

		// Act
		HttpResponse<String> redirect = postOwnerForm("/owners/new", newOwner);
		HttpResponse<String> details = followRedirect(redirect);

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).startsWith("/owners/");
		assertSuccessfulHtml(details);
		assertContainsAll(details.body(), "New Owner Created", newOwner.firstName() + " " + newOwner.lastName(),
				newOwner.address(), newOwner.city(), newOwner.telephone());
	}

	@Test
	void missingRequiredContactFieldsKeepUserOnFormAndDoNotCreateOwner() throws Exception {
		// Behavior: Submitting a new owner without required contact fields keeps the
		// user on the form and does not create a searchable owner.

		// Arrange
		OwnerForm incompleteOwner = uniqueOwner("Missing").withAddress("").withCity("").withTelephone("");

		// Act
		HttpResponse<String> rejectedCreate = postOwnerForm("/owners/new", incompleteOwner);
		HttpResponse<String> searchForRejectedOwner = get("/owners?lastName=" + incompleteOwner.lastName());

		// Assert
		assertSuccessfulHtml(rejectedCreate);
		assertContainsAll(rejectedCreate.body(), "Owner", "name=\"address\"", "name=\"city\"", "name=\"telephone\"",
				"must not be blank");
		assertThat(rejectedCreate.body()).doesNotContain("New Owner Created");
		assertSuccessfulHtml(searchForRejectedOwner);
		assertContainsAll(searchForRejectedOwner.body(), "Find Owners", "has not been found");
	}

	@Test
	void invalidTelephoneOnCreateShowsValidationFeedbackAndDoesNotCreateOwner() throws Exception {
		// Behavior: Submitting a new owner with a telephone number that is not exactly
		// 10 digits shows validation feedback and does not create the owner.

		// Arrange
		OwnerForm invalidTelephoneOwner = uniqueOwner("Phone").withTelephone("12345");

		// Act
		HttpResponse<String> rejectedCreate = postOwnerForm("/owners/new", invalidTelephoneOwner);
		HttpResponse<String> searchForRejectedOwner = get("/owners?lastName=" + invalidTelephoneOwner.lastName());

		// Assert
		assertSuccessfulHtml(rejectedCreate);
		assertContainsAll(rejectedCreate.body(), "Telephone must be a 10-digit number", "name=\"telephone\"");
		assertThat(rejectedCreate.body()).doesNotContain("New Owner Created");
		assertSuccessfulHtml(searchForRejectedOwner);
		assertContainsAll(searchForRejectedOwner.body(), "Find Owners", "has not been found");
	}

	@Test
	void tooLongOwnerNameOnCreateShowsValidationFeedbackAndDoesNotCreateOwner() throws Exception {
		// Behavior: Submitting a new owner with a first or last name longer than the
		// allowed length shows validation feedback and does not create the owner.

		// Arrange
		OwnerForm tooLongNameOwner = uniqueOwner("Long").withFirstName("OwnerNameLongerThanThirtyCharacters");

		// Act
		HttpResponse<String> rejectedCreate = postOwnerForm("/owners/new", tooLongNameOwner);
		HttpResponse<String> searchForRejectedOwner = get("/owners?lastName=" + tooLongNameOwner.lastName());

		// Assert
		assertSuccessfulHtml(rejectedCreate);
		assertContainsAll(rejectedCreate.body(), "name=\"firstName\"", "size must be between 0 and 30");
		assertThat(rejectedCreate.body()).doesNotContain("New Owner Created");
		assertSuccessfulHtml(searchForRejectedOwner);
		assertContainsAll(searchForRejectedOwner.body(), "Find Owners", "has not been found");
	}

	@Test
	void submittedOwnerIdOnCreateCannotOverwriteExistingOwner() throws Exception {
		// Behavior: Submitting an owner id in the create-owner request cannot overwrite
		// an existing owner.

		// Arrange
		OwnerForm newOwner = uniqueOwner("IgnoreId");
		Map<String, String> formFields = new LinkedHashMap<>(newOwner.asFormFields());
		formFields.put("id", "1");

		// Act
		HttpResponse<String> redirect = postForm("/owners/new", formFields);
		HttpResponse<String> newOwnerDetails = followRedirect(redirect);
		HttpResponse<String> originalOwnerDetails = get("/owners/1");

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).startsWith("/owners/").isNotEqualTo("/owners/1");
		assertSuccessfulHtml(newOwnerDetails);
		assertContainsAll(newOwnerDetails.body(), newOwner.firstName() + " " + newOwner.lastName(), newOwner.address(),
				newOwner.city(), newOwner.telephone());
		assertSuccessfulHtml(originalOwnerDetails);
		assertContainsAll(originalOwnerDetails.body(), "George Franklin", "110 W. Liberty St.", "Madison",
				"6085551023");
		assertThat(originalOwnerDetails.body()).doesNotContain(newOwner.lastName(), newOwner.telephone());
	}

}
