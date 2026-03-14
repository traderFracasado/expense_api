Feature: Claim Approval Workflow
  As a system
  I want to manage expense claims
  So that employees can submit claims and approvers can approve them

  Scenario: Employee submits a claim and approver approves it
    Given employee "john.smith" submits an expense claim for "MEALS" with amount "50"
    Then employee "john.smith" can see the claim in "PENDING" status
    And employee "jane.doe" cannot see the claim
    When the approver "mike.approver" approves the claim
    Then the claim should be approved in the audit log

  Scenario: Approver cannot approve a previously rejected claim
    Given employee "john.smith" submits an expense claim for "MEALS" with amount "50"
    Then employee "john.smith" can see the claim in "PENDING" status
    When the approver "mike.approver" rejects the claim
    Then the claim should be rejected in the audit log
    When the approver "mike.approver" approves the claim
    Then the claim should be rejected in the audit log