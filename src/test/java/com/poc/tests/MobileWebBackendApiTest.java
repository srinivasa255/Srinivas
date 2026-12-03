package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.models.AuthRequest;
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

/**
 * Live POC suite simulating a Website / Mobile App backend API (DummyJSON).
 * Demonstrates JWT Bearer login, authenticated user profile fetch, and catalog search.
 */
@Epic("Website & Mobile App Backend POC")
@Feature("Bearer Auth & Catalog APIs")
public class MobileWebBackendApiTest {
    private String appBaseUrl;
    private RequestSpecification appAuthSpec;

    @BeforeClass(alwaysRun = true)
    public void loginAndBuildBearerSpec() {
        appBaseUrl = ConfigManager.get("target.app.base.url");
        AuthRequest loginPayload = new AuthRequest(
                ConfigManager.get("target.app.username"),
                ConfigManager.get("target.app.password")
        );

        Response loginResp = RestClient.post(
                SpecFactory.getRequestSpec(appBaseUrl),
                Routes.APP_LOGIN,
                loginPayload
        );
        Assert.assertEquals(loginResp.statusCode(), 200, "App login should return 200");

        String accessToken = loginResp.jsonPath().getString("accessToken");
        Assert.assertNotNull(accessToken, "Access token should not be null");
        appAuthSpec = SpecFactory.getBearerAuthSpec(appBaseUrl, accessToken);
    }

    @Test(priority = 1, groups = {"smoke", "regression"}, description = "Fetch authenticated user profile via Bearer token")
    @Story("Authenticated User Profile")
    @Description("Calls GET /auth/me with Authorization: Bearer <token> and validates username.")
    public void testGetAuthenticatedUserProfile() {
        Response response = RestClient.get(appAuthSpec, Routes.APP_ME, Map.of());
        Assert.assertEquals(response.statusCode(), 200);
        Assert.assertEquals(
                response.jsonPath().getString("username"),
                ConfigManager.get("target.app.username")
        );
    }

    @Test(priority = 2, groups = {"smoke", "regression"}, description = "Search products catalog via query parameter")
    @Story("Catalog Search")
    @Description("Calls GET /products/search?q=phone and verifies non-empty results.")
    public void testSearchCatalogProducts() {
        Response response = RestClient.getWithQuery(
                SpecFactory.getRequestSpec(appBaseUrl),
                Routes.APP_PRODUCT_SEARCH,
                Map.of("q", "phone")
        );
        Assert.assertEquals(response.statusCode(), 200);
        int total = response.jsonPath().getInt("total");
        Assert.assertTrue(total > 0, "Product search should return at least one item");
    }
}
