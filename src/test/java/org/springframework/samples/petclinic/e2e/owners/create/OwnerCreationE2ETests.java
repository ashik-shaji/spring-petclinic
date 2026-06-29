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

package org.springframework.samples.petclinic.e2e.owners.create;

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

@Epic("Backend API E2E")
@Feature("Owners")
class OwnerCreationE2ETests extends OwnerE2ETestSupport {

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("A clinic user can open the new owner form")
	@Description("A clinic user can open the new owner form and see the owner fields required to register a new owner.")
	void userCanOpenTheNewOwnerForm() {
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		Allure.step("Given the PetClinic application is running.", () -> {
		});
		Allure.step("When the user requests the new owner form.", () -> response.set(getPage("/owners/new")));
		Allure.step("Then the page shows owner fields and an add-owner action.", () -> {
			assertSuccessfulPage(response.get());
			assertPageTextContains(response.get(), "Owner", "First Name", "Last Name", "Address", "City", "Telephone",
					"Add Owner");
		});
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.BLOCKER)
	@DisplayName("Submitting valid owner details creates the owner and opens the new owner profile")
	@Description("Submitting valid owner details creates the owner and shows the new owner profile with the submitted contact details.")
	void submittingValidOwnerDetailsCreatesTheOwnerAndOpensTheNewOwnerProfile() {
		String token = uniqueToken();
		String digits = uniqueDigits();
		String firstName = "Eve";
		String lastName = "Create" + token;
		String address = "77 Test Harbor";
		String city = "Madison";
		String telephone = "555123" + digits.substring(0, 4);
		AtomicReference<ResponseEntity<String>> createResponse = new AtomicReference<>();
		AtomicReference<ResponseEntity<String>> profileResponse = new AtomicReference<>();
		AtomicReference<Integer> ownerId = new AtomicReference<>();

		try {
			Allure.step("Given the user has unique valid owner details with a 10-digit telephone number.", () -> {
			});
			Allure.step("When the user submits the new owner form with those details.", () -> createResponse
				.set(postForm("/owners/new", ownerForm(firstName, lastName, address, city, telephone))));
			Allure.step("Then the application takes the user to the newly created owner profile.", () -> {
				if (createResponse.get().getStatusCode().is3xxRedirection()) {
					ownerId.set(ownerIdFromRedirect(createResponse.get()));
				}
				else {
					ownerId.set(ownerIdByLastName(lastName));
				}
				profileResponse.set(finalPageFrom(createResponse.get()));
			});
			Allure.step("Then the profile shows a success message and the submitted contact details.", () -> {
				assertSuccessfulPage(profileResponse.get());
				assertPageTextContains(profileResponse.get(), "New Owner Created", firstName + " " + lastName, address,
						city, telephone);
			});
		}
		finally {
			Allure.step("Cleanup the owner created for this behavior.", () -> cleanupOwner(ownerId.get()));
		}
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Submitting a new owner without required details keeps the user on the form")
	@Description("Submitting a new owner without required details keeps the user on the owner form and shows validation feedback for the missing details.")
	void submittingNewOwnerWithoutRequiredDetailsKeepsTheUserOnTheForm() {
		String token = uniqueToken();
		String lastName = "Missing" + token;
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		try {
			Allure.step("Given the user is on the new owner form.", () -> {
				getPage("/owners/new");
			});
			Allure.step("When the user submits the form without required owner details.",
					() -> response.set(postForm("/owners/new", ownerForm("Missing", lastName, "", "Madison", ""))));
			Allure.step("Then the response keeps the user on the form and shows validation feedback.", () -> {
				assertSuccessfulPage(response.get());
				assertPageTextContains(response.get(), "Owner", "Address", "Telephone");
				assertThat(visibleText(response.get().getBody())).containsAnyOf("must not be blank", "is required",
						"Telephone must be a 10-digit number");
				assertNoOwnerWithLastName(lastName);
			});
		}
		finally {
			Allure.step("Cleanup any owner accidentally created for the invalid submission.",
					() -> cleanupOwnersByLastName(lastName));
		}
	}

	@Test
	@Story("Owner Creation")
	@Severity(SeverityLevel.CRITICAL)
	@DisplayName("Submitting a new owner with an invalid telephone keeps the user on the form")
	@Description("Submitting a new owner with a non-10-digit telephone number keeps the user on the owner form and explains the telephone rule.")
	void submittingNewOwnerWithInvalidTelephoneKeepsTheUserOnTheForm() {
		String token = uniqueToken();
		String lastName = "Badphone" + token;
		AtomicReference<ResponseEntity<String>> response = new AtomicReference<>();

		try {
			Allure.step("Given the user has otherwise valid new owner details but an invalid telephone value.", () -> {
			});
			Allure.step("When the user submits the new owner form.", () -> response
				.set(postForm("/owners/new", ownerForm("Bad", lastName, "10 Test Road", "Madison", "12AB"))));
			Allure.step("Then the form explains the telephone rule and the owner is not created.", () -> {
				assertSuccessfulPage(response.get());
				assertPageTextContains(response.get(), "Owner", "Telephone must be a 10-digit number");
				assertNoOwnerWithLastName(lastName);
			});
		}
		finally {
			Allure.step("Cleanup any owner accidentally created for the invalid telephone submission.",
					() -> cleanupOwnersByLastName(lastName));
		}
	}

}
