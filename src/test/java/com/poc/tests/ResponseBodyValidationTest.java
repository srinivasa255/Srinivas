package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.specs.SpecFactory;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Epic("REST Assured Advanced API POC")
@Feature("Response Body, Collections, Streams and Hamcrest")
public class ResponseBodyValidationTest {
    private RequestSpecification appSpec;

    @BeforeClass(alwaysRun = true)
    public void createRequestSpecification() {
        appSpec = SpecFactory.getRequestSpec(ConfigManager.get("target.app.base.url"));
    }

    @Test(groups = {"smoke", "regression"}, description = "Validate the OpenAPI-linked product response contract")
    @Description("Validates GET /products against the schema referenced by the OpenAPI contract, then demonstrates Java collections, lambdas and streams.")
    public void validatesProductResponseWithCollectionsStreamsAndHamcrest() {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("limit", 10);
        queryParams.put("select", "id,title,price");

        Response response = RestClient.getWithQuery(
                SpecFactory.getRequestSpec(ConfigManager.get("target.app.base.url")),
                Routes.APP_PRODUCTS,
                queryParams
        );

        assertThat(response.statusCode(), is(200));
        assertThat(response.contentType(), containsString("application/json"));
        response.then().assertThat()
                .body(matchesJsonSchemaInClasspath("schemas/products-schema.json"));

        List<Integer> productIds = response.jsonPath().getList("products.id", Integer.class);
        List<String> productTitles = response.jsonPath().getList("products.title", String.class);
        List<Float> productPrices = response.jsonPath().getList("products.price", Float.class);

        assertThat(productIds, allOf(not(hasSize(0)), hasSize(10)));
        assertThat(productTitles, hasSize(productIds.size()));
        assertThat(productPrices, hasSize(productIds.size()));
        assertThat(productTitles, everyItem(not(blankOrNullString())));
        assertThat(productPrices, everyItem(greaterThan(0.0f)));

        Set<Integer> uniqueProductIds = new HashSet<>(productIds);
        assertThat(uniqueProductIds, hasSize(productIds.size()));

        Set<Integer> sortedProductIds = new TreeSet<>(productIds);
        assertThat(sortedProductIds, hasSize(productIds.size()));

        Deque<Integer> productIdQueue = new ArrayDeque<>(productIds);
        assertThat(productIdQueue.removeFirst(), is(productIds.get(0)));

        Map<Integer, String> titlesByProductId = IntStream.range(0, productIds.size())
                .boxed()
                .collect(Collectors.toMap(
                        productIds::get,
                        productTitles::get,
                        (firstTitle, duplicateTitle) -> firstTitle,
                        LinkedHashMap::new
                ));
        assertThat(new ArrayList<>(titlesByProductId.keySet()), contains(productIds.toArray(Integer[]::new)));

        List<String> normalizedTitles = productTitles.stream()
                .filter(title -> title != null && !title.isBlank())
                .map(String::trim)
                .toList();
        assertThat(normalizedTitles, hasSize(productTitles.size()));
        assertThat(normalizedTitles.stream().allMatch(title -> title.length() > 2), is(true));

        Set<String> distinctTitles = productTitles.stream()
                .map(String::toLowerCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertThat(distinctTitles, hasSize(productTitles.size()));
    }
}
