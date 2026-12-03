package com.poc.framework.endpoints;

public final class Routes {
    private Routes() {}

    // Restful Booker Endpoints
    public static final String AUTH = "/auth";
    public static final String BOOKING = "/booking";
    public static final String BOOKING_BY_ID = "/booking/{id}";

    // Website / Mobile Backend Endpoints (DummyJSON)
    public static final String APP_LOGIN = "/auth/login";
    public static final String APP_ME = "/auth/me";
    public static final String APP_PRODUCTS = "/products";
    public static final String APP_PRODUCT_SEARCH = "/products/search";
    public static final String APP_POSTS = "/posts";
    public static final String APP_POST_CREATE = "/posts/add";
    public static final String APP_POST_BY_ID = "/posts/{id}";
}
