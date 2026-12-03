package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.specs.SpecFactory;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

@Epic("Website & Mobile App Backend POC")
@Feature("Posts API CRUD Examples")
public class PostsApiTest {
    private RequestSpecification appSpec;

    @BeforeClass(alwaysRun = true)
    public void createRequestSpecification() {
        appSpec = SpecFactory.getRequestSpec(ConfigManager.get("target.app.base.url"));
    }

    @Test(groups = {"smoke", "regression"}, description = "List posts and validate the collection response")
    @Story("List Posts")
    @Description("Calls GET /posts and checks the collection contains sample posts.")
    public void testListPosts() {
        Response response = RestClient.get(appSpec, Routes.APP_POSTS, Map.of());

        Assert.assertEquals(response.statusCode(), 200, response.asString());
        Assert.assertTrue(response.jsonPath().getInt("total") > 0,
                "Posts endpoint should return a non-empty dataset");
        Assert.assertNotNull(response.jsonPath().getString("posts[0].title"));
    }

    @Test(groups = "regression", description = "Create a simulated post and verify the response")
    @Story("Create Post")
    @Description("Calls POST /posts/add; DummyJSON simulates writes and does not persist them.")
    public void testCreatePost() {
        Map<String, Object> payload = Map.of(
                "title", "API automation POC",
                "body", "A sample post created by the REST Assured test suite.",
                "userId", 5
        );

        Response response = RestClient.post(appSpec, Routes.APP_POST_CREATE, payload);

        Assert.assertEquals(response.statusCode(), 201, response.asString());
        Assert.assertTrue(response.jsonPath().getInt("id") > 0);
        Assert.assertEquals(response.jsonPath().getString("title"), payload.get("title"));
    }

    @Test(groups = "regression", description = "Update a simulated post and verify the response")
    @Story("Update Post")
    @Description("Calls PUT /posts/1; the sample API returns an updated representation without persistence.")
    public void testUpdatePost() {
        Map<String, Object> payload = Map.of("title", "Updated API automation POC");

        Response response = RestClient.put(
                appSpec, Routes.APP_POST_BY_ID, Map.of("id", 1), payload);

        Assert.assertEquals(response.statusCode(), 200, response.asString());
        Assert.assertEquals(response.jsonPath().getInt("id"), 1);
        Assert.assertEquals(response.jsonPath().getString("title"), payload.get("title"));
    }

    @Test(groups = "regression", description = "Delete a simulated post and verify the response")
    @Story("Delete Post")
    @Description("Calls DELETE /posts/1; the sample API returns isDeleted instead of removing persisted data.")
    public void testDeletePost() {
        Response response = RestClient.delete(
                appSpec, Routes.APP_POST_BY_ID, Map.of("id", 1));

        Assert.assertEquals(response.statusCode(), 200, response.asString());
        Assert.assertTrue(response.jsonPath().getBoolean("isDeleted"),
                "Delete response should indicate the simulated deletion");
    }
}
