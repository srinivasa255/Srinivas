package com.poc.framework.reporting;

import java.util.ArrayList;
import java.util.List;

public final class ApiCallContext {
    private static final ThreadLocal<List<ApiCall>> API_CALLS =
            ThreadLocal.withInitial(ArrayList::new);

    private ApiCallContext() {}

    public static void record(ApiCall apiCall) {
        API_CALLS.get().add(apiCall);
    }

    public static List<ApiCall> drain() {
        List<ApiCall> calls = List.copyOf(API_CALLS.get());
        API_CALLS.remove();
        return calls;
    }

    public record ApiCall(String method, String path, int statusCode, long durationMillis) {}
}
