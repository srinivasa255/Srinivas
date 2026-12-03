package com.poc.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poc.framework.client.RestClient;
import com.poc.framework.config.ConfigManager;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.specs.SpecFactory;
import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;

public class DataDrivenProductSearchTest {

    @DataProvider(name = "productSearchCases")
    public Object[][] productSearchCases() throws IOException {
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("data/product-search-cases.json")) {
            if (input == null) {
                throw new IOException("Missing test data resource: data/product-search-cases.json");
            }
            JsonNode cases = new ObjectMapper().readTree(input);
            Object[][] rows = new Object[cases.size()][2];
            for (int index = 0; index < cases.size(); index++) {
                rows[index][0] = cases.get(index).get("query").asText();
                rows[index][1] = cases.get(index).get("minimumResults").asInt();
            }
            return rows;
        }
    }

    @Test(groups = "regression", dataProvider = "productSearchCases",
            description = "Run product search with JSON-backed TestNG data")
    public void searchProductsFromJsonTestData(String query, int minimumResults) {
        Response response = RestClient.getWithQuery(
                SpecFactory.getRequestSpec(ConfigManager.get("target.app.base.url")),
                Routes.APP_PRODUCT_SEARCH,
                Map.of("q", query)
        );

        assertThat(response.statusCode(), is(200));
        assertThat(response.jsonPath().getInt("total"), greaterThanOrEqualTo(minimumResults));
    }
}
