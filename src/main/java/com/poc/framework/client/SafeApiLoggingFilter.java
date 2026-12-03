package com.poc.framework.client;

import com.poc.framework.reporting.ApiCallContext;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.net.URI;
import java.util.logging.Logger;

public class SafeApiLoggingFilter implements Filter {
    private static final Logger LOGGER = Logger.getLogger(SafeApiLoggingFilter.class.getName());

    @Override
    public Response filter(
            FilterableRequestSpecification request,
            FilterableResponseSpecification responseSpecification,
            FilterContext context
    ) {
        String method = request.getMethod();
        String path = URI.create(request.getURI()).getPath();
        long startTime = System.nanoTime();
        Response response = context.next(request, responseSpecification);
        long durationMillis = (System.nanoTime() - startTime) / 1_000_000;

        ApiCallContext.record(new ApiCallContext.ApiCall(
                method, path, response.getStatusCode(), durationMillis));
        LOGGER.info(() -> String.format(
                "API %s %s -> HTTP %d (%d ms)",
                method, path, response.getStatusCode(), durationMillis));
        return response;
    }
}
