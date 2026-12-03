package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.models.AuthRequest;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;

public class BaseTest {
    protected String authToken;

    @BeforeClass(alwaysRun = true)
    public void authenticate() {
        AuthRequest creds = new AuthRequest(
                ConfigManager.get("auth.username"),
                ConfigManager.get("auth.password")
        );
        Response response = RestClient.post(Routes.AUTH, creds);
        Assert.assertEquals(response.statusCode(), 200, "Auth request failed");
        authToken = response.jsonPath().getString("token");
        Assert.assertNotNull(authToken, "Auth token should not be null");
    }
}
