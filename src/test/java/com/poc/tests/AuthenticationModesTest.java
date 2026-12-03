package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.models.AuthRequest;
import com.poc.framework.specs.SpecFactory;
import com.poc.tests.models.UserProfile;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

public class AuthenticationModesTest {

    @Test(groups = "regression", description = "Exercise HTTP Basic authentication against the httpbin echo API")
    public void basicAuthentication() {
        Response response = RestClient.get(
                SpecFactory.getBasicAuthSpec("https://httpbin.org", "user", "passwd"),
                "/basic-auth/user/passwd",
                Map.of()
        );

        assertThat(response.statusCode(), is(200));
        assertThat(response.jsonPath().getBoolean("authenticated"), is(true));
        assertThat(response.jsonPath().getString("user"), equalTo("user"));
    }

    @Test(groups = "regression", description = "Use an issued bearer access token with REST Assured OAuth2 support")
    public void oauth2BearerAccessToken() {
        String baseUrl = ConfigManager.get("target.app.base.url");
        Response loginResponse = RestClient.post(
                SpecFactory.getRequestSpec(baseUrl),
                Routes.APP_LOGIN,
                new AuthRequest(
                        ConfigManager.get("target.app.username"),
                        ConfigManager.get("target.app.password")
                )
        );
        assertThat(loginResponse.statusCode(), is(200));

        String accessToken = loginResponse.jsonPath().getString("accessToken");
        Response profileResponse = RestClient.get(
                SpecFactory.getOAuth2Spec(baseUrl, accessToken),
                Routes.APP_ME,
                Map.of()
        );

        assertThat(profileResponse.statusCode(), is(200));
        UserProfile profile = profileResponse.as(UserProfile.class);
        assertThat(profile.getUsername(), equalTo(ConfigManager.get("target.app.username")));
    }
}
