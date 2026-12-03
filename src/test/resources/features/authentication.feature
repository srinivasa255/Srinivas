@api @auth
Feature: Authentication and authorization
  Scenario: Login and fetch the authenticated profile
    Given the DummyJSON API is configured
    When I sign in with the demo account
    Then the response status is 200
    And the response JSON field "username" equals "emilys"
    And the response contains JSON fields "accessToken,refreshToken,id"
    When I request the authenticated profile
    Then the response status is 200
    And the response JSON field "username" equals "emilys"
    And the response contains JSON fields "id,email,firstName,lastName"

  Scenario: Reject an unauthenticated profile request
    Given the DummyJSON API is configured
    When I request the profile without a token
    Then the response status is 401

  Scenario: Reject invalid login credentials
    Given the DummyJSON API is configured
    When I sign in with invalid credentials
    Then the response status is 400
