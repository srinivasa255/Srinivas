package com.poc.framework.client;

import com.poc.framework.specs.SpecFactory;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

public final class RestClient {
    private RestClient() {}

    public static Response get(String endpoint, Map<String, Object> pathParams) {
        return get(SpecFactory.getRequestSpec(), endpoint, pathParams);
    }

    public static Response get(RequestSpecification spec, String endpoint, Map<String, Object> pathParams) {
        var req = given().spec(spec);
        if (pathParams != null && !pathParams.isEmpty()) {
            req.pathParams(pathParams);
        }
        return req.when().get(endpoint).then().log().ifError().extract().response();
    }

    public static Response getWithQuery(RequestSpecification spec, String endpoint, Map<String, Object> queryParams) {
        var req = given().spec(spec);
        if (queryParams != null && !queryParams.isEmpty()) {
            req.queryParams(queryParams);
        }
        return req.when().get(endpoint).then().log().ifError().extract().response();
    }

    public static Response post(String endpoint, Object body) {
        return post(SpecFactory.getRequestSpec(), endpoint, body);
    }

    public static Response post(RequestSpecification spec, String endpoint, Object body) {
        return given()
                .spec(spec)
                .body(body)
                .when()
                .post(endpoint)
                .then()
                .log().ifError()
                .extract()
                .response();
    }

    public static Response put(String endpoint, Map<String, Object> pathParams, Object body, String token) {
        return given()
                .spec(SpecFactory.getAuthenticatedSpec(token))
                .pathParams(pathParams)
                .body(body)
                .when()
                .put(endpoint)
                .then()
                .log().ifError()
                .extract()
                .response();
    }

    public static Response put(RequestSpecification spec, String endpoint,
                               Map<String, Object> pathParams, Object body) {
        return given()
                .spec(spec)
                .pathParams(pathParams)
                .body(body)
                .when()
                .put(endpoint)
                .then()
                .log().ifError()
                .extract()
                .response();
    }

    public static Response delete(RequestSpecification spec, String endpoint,
                                  Map<String, Object> pathParams) {
        return given()
                .spec(spec)
                .pathParams(pathParams)
                .when()
                .delete(endpoint)
                .then()
                .log().ifError()
                .extract()
                .response();
    }

    public static Response delete(String endpoint, Map<String, Object> pathParams, String token) {
        return given()
                .spec(SpecFactory.getAuthenticatedSpec(token))
                .pathParams(pathParams)
                .when()
                .delete(endpoint)
                .then()
                .log().ifError()
                .extract()
                .response();
    }
}
