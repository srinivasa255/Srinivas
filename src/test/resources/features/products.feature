@api @products
Feature: Product catalog response validation
  Scenario: Search products and validate response collection
    Given the DummyJSON API is configured
    When I search products for "phone"
    Then the response status is 200
    And the response JSON field "total" is greater than 0
    And the response contains JSON fields "products,total,skip,limit"
    And the product titles are unique and non-empty
