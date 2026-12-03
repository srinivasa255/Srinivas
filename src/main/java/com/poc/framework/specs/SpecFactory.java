package com.poc.framework.specs;

import com.poc.framework.config.ConfigManager;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

public final class SpecFactory {
    private SpecFactory() {}

    public static RequestSpecification getRequestSpec() {
        return getRequestSpec(ConfigManager.get("base.url"));
    }

    public static RequestSpecification getRequestSpec(String baseUri) {
        return new RequestSpecBuilder()
                .setBaseUri(baseUri)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .log(LogDetail.METHOD)
                .log(LogDetail.URI)
                .build();
    }

    public static RequestSpecification getAuthenticatedSpec(String token) {
        return new RequestSpecBuilder()
                .addRequestSpecification(getRequestSpec())
                .addCookie("token", token)
                .build();
    }

    public static RequestSpecification getBearerAuthSpec(String baseUri, String bearerToken) {
        return new RequestSpecBuilder()
                .addRequestSpecification(getRequestSpec(baseUri))
                .addHeader("Authorization", "Bearer " + bearerToken)
                .build();
    }

    public static ResponseSpecification getOkResponseSpec() {
        return new ResponseSpecBuilder()
                .expectContentType(ContentType.JSON)
                .log(LogDetail.STATUS)
                .build();
    }
}
