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

class OwnerUpdateE2eTests extends OwnerE2eTestSupport {

	@Test
	void editOwnerFormShowsCurrentOwnerDetailsPrefilled() throws Exception {
		// Behavior: A clinic user can open an existing owner's edit form and see the
		// current owner details prefilled.

		// Arrange
		String editGeorgeFranklin = "/owners/1/edit";

		// Act
		HttpResponse<String> response = get(editGeorgeFranklin);

		// Assert
		assertSuccessfulHtml(response);
		assertContainsAll(response.body(), "Owner", "name=\"firstName\"", "value=\"George\"", "name=\"lastName\"",
				"value=\"Franklin\"", "name=\"address\"", "value=\"110 W. Liberty St.\"", "name=\"city\"",
				"value=\"Madison\"", "name=\"telephone\"", "value=\"6085551023\"", "Update Owner");
	}

	@Test
	void validOwnerChangesUpdateOwnerAndRedirectToUpdatedProfile() throws Exception {
		// Behavior: Submitting valid changes for an existing owner updates that owner
		// and redirects back to the updated profile.

		// Arrange
		int ownerId = createOwnerAndReturnId(uniqueOwner("Update"));
		OwnerForm replacementDetails = new OwnerForm("Updated", "Owner" + ownerId, "84 Updated Avenue", "Monona",
				"6085557788");

		// Act
		HttpResponse<String> redirect = postOwnerForm("/owners/" + ownerId + "/edit", replacementDetails);
		HttpResponse<String> updatedDetails = followRedirect(redirect);

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).isEqualTo("/owners/" + ownerId);
		assertSuccessfulHtml(updatedDetails);
		assertContainsAll(updatedDetails.body(), "Owner Values Updated",
				replacementDetails.firstName() + " " + replacementDetails.lastName(), replacementDetails.address(),
				replacementDetails.city(), replacementDetails.telephone());
	}

	@Test
	void missingRequiredFieldsOnUpdateShowValidationFeedbackAndPreserveSavedDetails() throws Exception {
		// Behavior: Submitting an owner update with missing required fields keeps the
		// user on the edit form and preserves the previously saved owner details.

		// Arrange
		OwnerForm savedOwner = uniqueOwner("UpdateMissing");
		int ownerId = createOwnerAndReturnId(savedOwner);
		OwnerForm incompleteUpdate = savedOwner.withAddress("").withTelephone("");

		// Act
		HttpResponse<String> rejectedUpdate = postOwnerForm("/owners/" + ownerId + "/edit", incompleteUpdate);
		HttpResponse<String> savedDetails = get("/owners/" + ownerId);

		// Assert
		assertSuccessfulHtml(rejectedUpdate);
		assertContainsAll(rejectedUpdate.body(), "Owner", "name=\"address\"", "name=\"telephone\"",
				"must not be blank");
		assertThat(rejectedUpdate.body()).doesNotContain("Owner Values Updated");
		assertSuccessfulHtml(savedDetails);
		assertContainsAll(savedDetails.body(), savedOwner.firstName() + " " + savedOwner.lastName(),
				savedOwner.address(), savedOwner.city(), savedOwner.telephone());
	}

	@Test
	void invalidTelephoneOnUpdateShowsValidationFeedbackAndLeavesSavedTelephoneUnchanged() throws Exception {
		// Behavior: Submitting an owner update with a telephone number that is not
		// exactly 10 digits shows validation feedback and leaves the saved telephone
		// unchanged.

		// Arrange
		OwnerForm savedOwner = uniqueOwner("UpdatePhone");
		int ownerId = createOwnerAndReturnId(savedOwner);
		OwnerForm invalidTelephoneUpdate = savedOwner.withTelephone("not-a-phone");

		// Act
		HttpResponse<String> rejectedUpdate = postOwnerForm("/owners/" + ownerId + "/edit", invalidTelephoneUpdate);
		HttpResponse<String> savedDetails = get("/owners/" + ownerId);

		// Assert
		assertSuccessfulHtml(rejectedUpdate);
		assertContainsAll(rejectedUpdate.body(), "Telephone must be a 10-digit number", "name=\"telephone\"");
		assertThat(rejectedUpdate.body()).doesNotContain("Owner Values Updated");
		assertSuccessfulHtml(savedDetails);
		assertContainsAll(savedDetails.body(), savedOwner.firstName() + " " + savedOwner.lastName(),
				savedOwner.telephone());
		assertThat(savedDetails.body()).doesNotContain("not-a-phone");
	}

	@Test
	void submittedDifferentOwnerIdOnUpdateCannotUpdateAnotherOwner() throws Exception {
		// Behavior: Submitting a different owner id in the update request cannot update
		// a different owner than the one named in the URL.

		// Arrange
		OwnerForm firstOwner = uniqueOwner("First");
		OwnerForm secondOwner = uniqueOwner("Second");
		int firstOwnerId = createOwnerAndReturnId(firstOwner);
		int secondOwnerId = createOwnerAndReturnId(secondOwner);
		OwnerForm firstOwnerReplacement = new OwnerForm("Changed", "First" + firstOwnerId, "99 First Updated Road",
				"Middleton", "6085558899");
		Map<String, String> updateFields = new LinkedHashMap<>(firstOwnerReplacement.asFormFields());
		updateFields.put("id", String.valueOf(secondOwnerId));

		// Act
		HttpResponse<String> redirect = postForm("/owners/" + firstOwnerId + "/edit", updateFields);
		HttpResponse<String> firstOwnerDetails = followRedirect(redirect);
		HttpResponse<String> secondOwnerDetails = get("/owners/" + secondOwnerId);

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).isEqualTo("/owners/" + firstOwnerId);
		assertSuccessfulHtml(firstOwnerDetails);
		assertContainsAll(firstOwnerDetails.body(),
				firstOwnerReplacement.firstName() + " " + firstOwnerReplacement.lastName(),
				firstOwnerReplacement.address(), firstOwnerReplacement.city(), firstOwnerReplacement.telephone());
		assertSuccessfulHtml(secondOwnerDetails);
		assertContainsAll(secondOwnerDetails.body(), secondOwner.firstName() + " " + secondOwner.lastName(),
				secondOwner.address(), secondOwner.city(), secondOwner.telephone());
		assertThat(secondOwnerDetails.body()).doesNotContain(firstOwnerReplacement.lastName(),
				firstOwnerReplacement.telephone());
	}

	@Test
	void unexpectedNestedPetFieldsOnOwnerUpdateDoNotChangePetInformation() throws Exception {
		// Behavior: Unexpected nested pet fields in an owner update request should not
		// change the owner's pet information.

		// Arrange
		OwnerForm jeanColemanUpdate = new OwnerForm("Jean", "Coleman", "105 N. Lake St. Updated", "Monona",
				"6085552654");
		Map<String, String> updateFields = new LinkedHashMap<>(jeanColemanUpdate.asFormFields());
		updateFields.put("pets[0].name", "RenamedByOwnerE2E");

		// Act
		HttpResponse<String> redirect = postForm("/owners/6/edit", updateFields);
		HttpResponse<String> updatedDetails = followRedirect(redirect);

		// Assert
		assertRedirect(redirect);
		assertThat(redirectLocation(redirect)).isEqualTo("/owners/6");
		assertSuccessfulHtml(updatedDetails);
		assertContainsAll(updatedDetails.body(), "Jean Coleman", "105 N. Lake St. Updated", "Samantha", "Max");
		assertThat(updatedDetails.body()).doesNotContain("RenamedByOwnerE2E");
	}

	@Test
	void missingOwnerEditFormReturnsErrorPageWithoutEditableOwnerForm() throws Exception {
		// Behavior: Opening the edit form for a non-existent owner returns an error
		// response instead of rendering a blank editable owner.

		// Arrange
		String missingOwnerEditForm = "/owners/999999/edit";

		// Act
		HttpResponse<String> response = get(missingOwnerEditForm);

		// Assert
		assertThat(response.statusCode()).isBetween(400, 599);
		assertContainsAll(response.body(), "Something happened");
		assertThat(response.body()).doesNotContain("name=\"firstName\"", "Update Owner");
	}

	private int createOwnerAndReturnId(OwnerForm owner) throws Exception {
		HttpResponse<String> redirect = postOwnerForm("/owners/new", owner);
		assertRedirect(redirect);
		int ownerId = ownerIdFromRedirect(redirect);
		assertSuccessfulHtml(followRedirect(redirect));
		return ownerId;
	}

}
