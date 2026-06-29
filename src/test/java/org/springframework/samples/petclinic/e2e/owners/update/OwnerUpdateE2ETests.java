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

package org.springframework.samples.petclinic.e2e.owners.update;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.samples.petclinic.owner.Owner;

@Epic("Backend API E2E")
@Feature("Owners")
class OwnerUpdateE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open an existing owner's edit form with current details")
	@Description("A clinic user can open an existing owner's edit form and see the current owner details ready to update.")
	void userCanOpenExistingOwnerEditFormWithCurrentDetails() {
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		Allure.step("Given the clinic has George Franklin with known contact details.", () -> {
		});
		Allure.step("When the user requests George Franklin's edit form.",
				() -> response.set(getPage("/owners/1/edit")));
		Allure.step("Then the edit form shows George's current owner details.", () -> {
			assertSuccessfulPage(response.get());
			assertPageTextContains(response.get(), "Owner", "First Name", "Last Name", "Address", "City", "Telephone",
					"Update Owner");
			assertFormContainsValues(response.get(), "George", "Franklin", "110 W. Liberty St.", "Madison",
					"6085551023");
		});
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("Submitting valid edits updates the selected owner profile")
	@Description("Submitting valid edits for an owner updates that owner and shows the revised details on the owner profile.")
	void submittingValidEditsUpdatesTheSelectedOwnerProfile() {
		String token = uniqueToken();
		String digits = uniqueDigits();
		AtomicReference<Owner> owner = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> updateResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> profileResponse = new AtomicReference<>();
		String revisedFirstName = "Revised";
		String revisedLastName = "Update" + token;
		String revisedAddress = "22 Revision Lane";
		String revisedCity = "Verona";
		String revisedTelephone = "555222" + digits.substring(0, 4);

		try {
			Allure.step("Given the clinic has an owner created for the test with known original contact details.",
					() -> owner.set(createOwner("Original", "Owner" + token, "1 Original Road", "Madison",
							"555111" + digits.substring(0, 4))));
			Allure.step("When the user submits valid changed owner details.", () -> updateResponse
				.set(postForm("/owners/" + owner.get().getId() + "/edit",
						ownerForm(revisedFirstName, revisedLastName, revisedAddress, revisedCity, revisedTelephone))));
			Allure.step("Then the application takes the user to that owner's profile.",
					() -> profileResponse.set(finalPageFrom(updateResponse.get())));
			Allure.step("Then the profile shows the revised details and not the original contact details.", () -> {
				assertSuccessfulPage(profileResponse.get());
				assertPageTextContains(profileResponse.get(), "Owner Values Updated",
						revisedFirstName + " " + revisedLastName, revisedAddress, revisedCity, revisedTelephone);
				assertPageTextDoesNotContain(profileResponse.get(), "Original Owner" + token, "1 Original Road");
			});
		}
		finally {
			Allure.step("Cleanup the owner updated for this behavior.",
					() -> cleanupOwner(owner.get() == null ? null : owner.get().getId()));
		}
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Submitting an owner update without required details leaves the profile unchanged")
	@Description("Submitting an owner update with missing required details keeps the user on the edit form and leaves the owner's existing profile details unchanged.")
	void submittingOwnerUpdateWithoutRequiredDetailsLeavesProfileUnchanged() {
		String token = uniqueToken();
		String digits = uniqueDigits();
		AtomicReference<Owner> owner = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> invalidResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> profileResponse = new AtomicReference<>();

		try {
			Allure.step("Given the clinic has an owner created for the test with known valid contact details.",
					() -> owner.set(createOwner("Stable", "Required" + token, "55 Stable Street", "Madison",
							"555333" + digits.substring(0, 4))));
			Allure.step("When the user submits an update that omits required owner details.",
					() -> invalidResponse.set(postForm("/owners/" + owner.get().getId() + "/edit",
							ownerForm("Stable", "Required" + token, "", "Madison", ""))));
			Allure.step("Then the response keeps the user on the edit form and shows validation feedback.", () -> {
				assertSuccessfulPage(invalidResponse.get());
				assertPageTextContains(invalidResponse.get(), "Owner", "Address", "Telephone");
				assertThat(visibleText(invalidResponse.get().getBody())).containsAnyOf("must not be blank",
						"is required", "Telephone must be a 10-digit number");
			});
			Allure.step("Then the owner profile still shows the original valid details.", () -> {
				profileResponse.set(getPage("/owners/" + owner.get().getId()));
				assertSuccessfulPage(profileResponse.get());
				assertPageTextContains(profileResponse.get(), "Stable Required" + token, "55 Stable Street", "Madison",
						"555333" + digits.substring(0, 4));
			});
		}
		finally {
			Allure.step("Cleanup the owner used for the failed required-field update.",
					() -> cleanupOwner(owner.get() == null ? null : owner.get().getId()));
		}
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Submitting an owner update with an invalid telephone leaves the old telephone unchanged")
	@Description("Submitting an owner update with a non-10-digit telephone number keeps the user on the edit form and leaves the previous telephone number unchanged.")
	void submittingOwnerUpdateWithInvalidTelephoneLeavesOldTelephoneUnchanged() {
		String token = uniqueToken();
		String digits = uniqueDigits();
		AtomicReference<Owner> owner = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> invalidResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> profileResponse = new AtomicReference<>();
		String previousTelephone = "555444" + digits.substring(0, 4);

		try {
			Allure.step("Given the clinic has an owner created for the test with a valid telephone number.", () -> owner
				.set(createOwner("Phone", "Keep" + token, "66 Phone Street", "Madison", previousTelephone)));
			Allure.step("When the user submits an update with a telephone value that is not exactly 10 digits.",
					() -> invalidResponse.set(postForm("/owners/" + owner.get().getId() + "/edit",
							ownerForm("Phone", "Keep" + token, "66 Phone Street", "Madison", "BAD"))));
			Allure.step("Then the form explains the telephone rule.", () -> {
				assertSuccessfulPage(invalidResponse.get());
				assertPageTextContains(invalidResponse.get(), "Owner", "Telephone must be a 10-digit number");
			});
			Allure.step("Then the owner profile still shows the previous valid telephone number.", () -> {
				profileResponse.set(getPage("/owners/" + owner.get().getId()));
				assertSuccessfulPage(profileResponse.get());
				assertPageTextContains(profileResponse.get(), "Phone Keep" + token, previousTelephone);
				assertPageTextDoesNotContain(profileResponse.get(), "BAD");
			});
		}
		finally {
			Allure.step("Cleanup the owner used for the invalid telephone update.",
					() -> cleanupOwner(owner.get() == null ? null : owner.get().getId()));
		}
	}

	@Test
	@Story("Owner Update")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Updating one owner changes only that selected owner")
	@Description("Updating one owner changes that owner only and does not change another owner's visible details.")
	void updatingOneOwnerChangesOnlyThatSelectedOwner() {
		String token = uniqueToken();
		String digits = uniqueDigits();
		AtomicReference<Owner> firstOwner = new AtomicReference<>();
		AtomicReference<Owner> secondOwner = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> updateResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> firstProfile = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> secondProfile = new AtomicReference<>();
		String changedTelephone = "555666" + digits.substring(0, 4);

		try {
			Allure.step("Given the clinic has two owners created for the test with different visible details.", () -> {
				firstOwner.set(createOwner("First", "Selected" + token, "10 First Street", "Madison",
						"555555" + digits.substring(0, 4)));
				secondOwner.set(createOwner("Second", "Untouched" + token, "20 Second Street", "Middleton",
						"555777" + digits.substring(0, 4)));
			});
			Allure.step("When the user submits valid changed details for the first owner.",
					() -> updateResponse.set(postForm("/owners/" + firstOwner.get().getId() + "/edit",
							ownerForm("First", "Changed" + token, "10 Changed Street", "Madison", changedTelephone))));
			Allure.step("Then the first owner's profile shows the revised details.", () -> {
				firstProfile.set(finalPageFrom(updateResponse.get()));
				assertSuccessfulPage(firstProfile.get());
				assertPageTextContains(firstProfile.get(), "First Changed" + token, "10 Changed Street",
						changedTelephone);
			});
			Allure.step("Then the second owner's profile still shows its original details.", () -> {
				secondProfile.set(getPage("/owners/" + secondOwner.get().getId()));
				assertSuccessfulPage(secondProfile.get());
				assertPageTextContains(secondProfile.get(), "Second Untouched" + token, "20 Second Street", "Middleton",
						"555777" + digits.substring(0, 4));
				assertPageTextDoesNotContain(secondProfile.get(), "First Changed" + token, changedTelephone);
			});
		}
		finally {
			Allure.step("Cleanup both owners used for the selected-owner update behavior.", () -> {
				cleanupOwner(firstOwner.get() == null ? null : firstOwner.get().getId());
				cleanupOwner(secondOwner.get() == null ? null : secondOwner.get().getId());
			});
		}
	}

}
