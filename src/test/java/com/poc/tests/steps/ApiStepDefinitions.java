package com.poc.tests.steps;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.models.AuthRequest;
import com.poc.framework.specs.SpecFactory;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;

public class ApiStepDefinitions {
    private RequestSpecification appSpec;
    private Response response;
    private String accessToken;

    @Given("the DummyJSON API is configured")
    public void configureApi() {
        appSpec = SpecFactory.getRequestSpec(ConfigManager.get("target.app.base.url"));
    }

    @When("I sign in with the demo account")
    public void signInWithDemoAccount() {
        AuthRequest credentials = new AuthRequest(
                ConfigManager.get("target.app.username"),
                ConfigManager.get("target.app.password")
        );
        response = RestClient.post(appSpec, Routes.APP_LOGIN, credentials);
        accessToken = response.jsonPath().getString("accessToken");
    }

    @When("I request the authenticated profile")
    public void requestAuthenticatedProfile() {
        RequestSpecification authenticatedSpec = SpecFactory.getBearerAuthSpec(
                ConfigManager.get("target.app.base.url"), accessToken);
        response = RestClient.get(authenticatedSpec, Routes.APP_ME, Map.of());
    }

    @When("I request the profile without a token")
    public void requestProfileWithoutToken() {
        response = RestClient.get(appSpec, Routes.APP_ME, Map.of());
    }

    @When("I sign in with invalid credentials")
    public void signInWithInvalidCredentials() {
        response = RestClient.post(appSpec, Routes.APP_LOGIN,
                new AuthRequest("invalid-user", "invalid-password"));
    }

    @When("I search products for {string}")
    public void searchProducts(String query) {
        response = RestClient.getWithQuery(
                appSpec, Routes.APP_PRODUCT_SEARCH, Map.of("q", query, "limit", 10));
    }

    @When("I list the first {int} posts")
    public void listPosts(int limit) {
        response = RestClient.getWithQuery(appSpec, Routes.APP_POSTS, Map.of("limit", limit));
    }

    @When("I create a simulated post")
    public void createSimulatedPost() {
        response = RestClient.post(appSpec, Routes.APP_POST_CREATE, Map.of(
                "title", "Cucumber API automation POC",
                "body", "A post created by a Cucumber scenario.",
                "userId", 5
        ));
    }

    @When("I update post {int}")
    public void updatePost(int postId) {
        response = RestClient.put(appSpec, Routes.APP_POST_BY_ID,
                Map.of("id", postId), Map.of("title", "Updated by Cucumber"));
    }

    @When("I update post {int} with field {string} set to {string}")
    public void updatePostField(int postId, String field, String value) {
        Object typedValue = field.equals("userId") ? Integer.parseInt(value) : value;
        response = RestClient.put(appSpec, Routes.APP_POST_BY_ID,
                Map.of("id", postId), Map.of(field, typedValue));
    }

    @When("I delete post {int}")
    public void deletePost(int postId) {
        response = RestClient.delete(appSpec, Routes.APP_POST_BY_ID, Map.of("id", postId));
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expectedStatus) {
        assertThat(response.statusCode(), is(expectedStatus));
    }

    @Then("the response JSON field {string} equals {string}")
    public void responseJsonFieldEquals(String field, String expected) {
        assertThat(response.jsonPath().getString(field), equalTo(expected));
    }

    @Then("the response header {string} contains {string}")
    public void responseHeaderContains(String header, String expected) {
        assertThat(response.getHeader(header), org.hamcrest.Matchers.containsString(expected));
    }

    @Then("the response JSON field {string} is greater than {int}")
    public void responseJsonFieldIsGreaterThan(String field, int minimum) {
        assertThat(response.jsonPath().getInt(field), greaterThan(minimum));
    }

    @And("the response contains JSON fields {string}")
    public void responseContainsJsonFields(String commaSeparatedFields) {
        Map<String, Object> body = response.jsonPath().getMap("$");
        Set<String> actualFields = new HashSet<>(body.keySet());
        String[] expectedFields = commaSeparatedFields.split(",");
        assertThat(actualFields, hasItems(expectedFields));
    }

    @And("the product titles are unique and non-empty")
    public void productTitlesAreUniqueAndNonEmpty() {
        List<String> titles = response.jsonPath().getList("products.title", String.class);
        Set<String> uniqueTitles = new HashSet<>(titles);
        assertThat(titles, hasSize(greaterThan(0)));
        assertThat(uniqueTitles, hasSize(titles.size()));
        assertThat(titles, everyItem(not(blankOrNullString())));
    }

    @And("all returned post IDs are positive")
    public void allPostIdsArePositive() {
        List<Integer> postIds = response.jsonPath().getList("posts.id", Integer.class);
        assertThat(postIds, hasSize(greaterThan(0)));
        assertThat(postIds.stream().allMatch(id -> id != null && id > 0), is(true));
    }

    @And("the delete response is marked deleted")
    public void deleteResponseIsMarkedDeleted() {
        assertThat(response.jsonPath().getBoolean("isDeleted"), is(true));
    }
}
