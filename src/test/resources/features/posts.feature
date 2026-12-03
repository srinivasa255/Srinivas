@api @posts
Feature: Posts API response validation
  Scenario: List posts and validate collection payload
    Given the DummyJSON API is configured
    When I list the first 10 posts
    Then the response status is 200
    And the response header "Content-Type" contains "application/json"
    And the response contains JSON fields "posts,total,skip,limit"
    And all returned post IDs are positive

  Scenario: Create a simulated post
    Given the DummyJSON API is configured
    When I create a simulated post
    Then the response status is 201
    And the response JSON field "title" equals "Cucumber API automation POC"
    And the response JSON field "id" is greater than 0

  Scenario Outline: Update selected fields on a simulated post
    Given the DummyJSON API is configured
    When I update post <postId> with field "<field>" set to "<value>"
    Then the response status is 200
    And the response JSON field "<field>" equals "<value>"

    Examples:
      | postId | field  | value                           |
      | 1      | title  | Updated title from scenario     |
      | 1      | body   | Updated body from scenario      |
      | 1      | userId | 7                               |

  Scenario: Delete a simulated post
    Given the DummyJSON API is configured
    When I delete post 1
    Then the response status is 200
    And the delete response is marked deleted
