package com.expense.automation.steps;

import com.expense.automation.model.claimsAuditDto;
import com.expense.automation.model.claimsDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.logging.Logger;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class ClaimApprovalStepDefinitions {

        private String employeeToken;
        private String approverToken;
        private String claimId;
        private Response lastResponse;
        ObjectMapper mapper = new ObjectMapper();
        private static final Logger logger = Logger.getLogger(ClaimApprovalStepDefinitions.class.getName());

        private static final Map<String, String> employeeCredentials = Map.of(
                        "john.smith", "Password123!",
                        "jane.doe", "Password456!",
                        "mike.approver", "ApproverPass1!");

        @Before
        public void setup() {
                RestAssured.baseURI = "http://localhost";
                RestAssured.port = 8080;
                mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        }

        /*
         * private String authenticateUser(String username) {
         * String password = employeeCredentials.get(username);
         * assertNotNull(password, "User '" + username +
         * "' not found in credentials map");
         * 
         * String loginPayload = "{\"username\": \"" + username + "\", \"password\": \""
         * + password + "\"}";
         * 
         * Response loginResponse = given()
         * .contentType("application/json")
         * .body(loginPayload)
         * .post("/api/auth/login");
         * 
         * assertEquals(200, loginResponse.getStatusCode(),
         * "Login failed for user: " + username + ". Response: " +
         * loginResponse.asString());
         * 
         * String token = loginResponse.path("token");
         * assertNotNull(token, "Token should not be null for user: " + username);
         * return token;
         * }
         */
        private String authenticateUser(String username) {
                String password = employeeCredentials.get(username);
                assertNotNull(password, "User '" + username +
                                "' not found in credentials map");

                String loginPayload = "{\"username\": \"" + username + "\", \"password\": \""
                                + password + "\"}";

                Response loginResponse = given()
                                .contentType("application/json")
                                .body(loginPayload)
                                .post("/api/auth/login");

                assertEquals(200, loginResponse.getStatusCode(),
                                "Login failed for user: " + username + ". Response: " +
                                                loginResponse.asString());

                String token = loginResponse.path("token");
                assertNotNull(token, "Token should not be null for user: " + username);
                return token;
        }

        @Given("employee {string} submits an expense claim for {string} with amount {string}")
        public void employee_submits_an_expense_claim_for_with_amount(String username, String category,
                        String amount) {
                this.employeeToken = authenticateUser(username);
                String claimPayload = String.format("""
                                {
                                    "description": "Test claim",
                                    "amount": %s,
                                    "category": "%s",
                                    "expenseDate": "2026-03-13"
                                }
                                """, amount, category);

                lastResponse = given()
                                .contentType("application/json")
                                .header("Authorization", "Bearer " + employeeToken)
                                .body(claimPayload)
                                .post("/api/claims");

                assertEquals(201, lastResponse.getStatusCode(),
                                "Claim submission failed. Response: " + lastResponse.asString());

                this.claimId = lastResponse.path("id");
                assertNotNull(claimId, "Claim ID should not be null");
        }

        @Then("employee {string} can see the claim in {string} status")
        public void employee_can_see_the_claim(String username, String expectedStatus) {
                String token = authenticateUser(username);
                Response getResponse = given()
                                .contentType("application/json")
                                .header("Authorization", "Bearer " + token)
                                .get("/api/claims");

                assertEquals(200, getResponse.getStatusCode(),
                                "Employee should be able to view the claim. Response: " + getResponse.asString());

                lastResponse = getResponse;


                try {
                        claimsDto[] claimsDtos = mapper.readValue(getResponse.body().prettyPrint(), claimsDto[].class);

                        for (claimsDto claim : claimsDtos) {
                                if (claimId.equals(claim.getId())) {
                                        assertEquals(expectedStatus, claim.getStatus());
                                        return;
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }

                assertTrue(false, "Employee cannot see own claim");
        }

        @Then("employee {string} cannot see the claim")
        public void employee_cannot_see_the_claim(String username) {
                String token = authenticateUser(username);
                lastResponse = given()
                                .contentType("application/json")
                                .header("Authorization", "Bearer " + token)
                                .get("/api/claims");

                assertEquals(200, lastResponse.getStatusCode());

                try {
                        claimsDto[] claimsDtos = mapper.readValue(lastResponse.body().prettyPrint(), claimsDto[].class);

                        for (claimsDto claim : claimsDtos) {
                                if (claimId.equals(claim.getId())) {
                                        assertTrue(false, "Employee 2 can see the claim submitted by Employee 1");
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }

                logger.info("Employee 2 cannot see the claim submitted by Employee 1");
        }

        @When("the approver {string} approves the claim")
        public void the_approver_approves_the_claim(String approverUsername) {
                this.approverToken = authenticateUser(approverUsername);

                lastResponse = given()
                                .contentType("application/json")
                                .header("Authorization", "Bearer " + approverToken)
                                .get("/api/claims/pending");

                try {
                        claimsDto[] claimsDtos = mapper.readValue(lastResponse.body().prettyPrint(), claimsDto[].class);

                        for (claimsDto claim : claimsDtos) {
                                if (claimId.equals(claim.getId())) {
                                        lastResponse = given()
                                                .contentType("application/json")
                                                .header("Authorization", "Bearer " + approverToken)
                                                .put("/api/claims/"+claimId+"/approve");
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }
        }

        @When("the approver {string} rejects the claim")
        public void the_approver_rejects_the_claim(String approverUsername) {
                String rejectionPayload = """
                                {
                                    "comments": "Rejected by approver"
                                }
                                """;

                this.approverToken = authenticateUser(approverUsername);

                lastResponse = given()
                        .contentType("application/json")
                        .header("Authorization", "Bearer " + approverToken)
                        .get("/api/claims/pending");

                try {
                        claimsDto[] claimsDtos = mapper.readValue(lastResponse.body().prettyPrint(), claimsDto[].class);

                        for (claimsDto claim : claimsDtos) {
                                if (claimId.equals(claim.getId())) {
                                        lastResponse = given()
                                                .contentType("application/json")
                                                .header("Authorization", "Bearer " + approverToken)
                                                .body(rejectionPayload)
                                                .put("/api/claims/"+claimId+"/reject");
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }
        }

        @Then("the claim should be approved in the audit log")
        public void the_claim_should_be_approved_in_the_audit_log() {
                Response getResponse = given()
                                .contentType("application/json")
                                .header("Authorization", "Bearer " + approverToken)
                                .get("/api/claims/"+claimId+"/audit");

                assertEquals(200, getResponse.getStatusCode(),
                                "Failed to retrieve claim. Response: " + getResponse.asString());

                try {
                        claimsAuditDto[] claimsAuditDtos = mapper.readValue(getResponse.body().prettyPrint(), claimsAuditDto[].class);

                        assertEquals(2, claimsAuditDtos.length, "There should be 2 audit log entries for the claim");

                        for (int i =0;i<claimsAuditDtos.length;i++) {
                                if (claimsAuditDtos[i].getAction().equals("APPROVED")) {
                                        logger.info("Claim is in APPROVED status in the audit log");
                                        return;
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }

                assertTrue(false, "Claim is not APPROVED status in the audit log");
        }

        @Then("the claim should be rejected in the audit log")
        public void the_claim_should_be_rejected_in_the_audit_log() {
                Response getResponse = given()
                        .contentType("application/json")
                        .header("Authorization", "Bearer " + approverToken)
                        .get("/api/claims/"+claimId+"/audit");

                assertEquals(200, getResponse.getStatusCode(),
                        "Failed to retrieve claim. Response: " + getResponse.asString());

                try {
                        claimsAuditDto[] claimsAuditDtos = mapper.readValue(getResponse.body().prettyPrint(), claimsAuditDto[].class);

                        assertEquals(2, claimsAuditDtos.length, "There should be 2 audit log entries for the claim");

                        for (int i =0;i<claimsAuditDtos.length;i++) {
                                if (claimsAuditDtos[i].getAction().equals("REJECTED")) {
                                        logger.info("Claim is in REJECTED status in the audit log");
                                        return;
                                }
                        }

                } catch (JsonProcessingException e) {
                        logger.warning("Invalid JSON format: " + e.getMessage());
                }

                assertTrue(false, "Claim is not REJECTED status in the audit log");
        }
}
