package com.poc.tests;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poc.framework.client.RestClient;
import com.poc.framework.specs.SpecFactory;
import io.restassured.response.Response;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

public class UserLifecycleChainingTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(100);
    private static final Map<Integer, Map<String, Object>> USERS = new ConcurrentHashMap<>();

    private MockWebServer server;

    @BeforeClass(alwaysRun = true)
    public void startStatefulTestApi() throws IOException {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) throws InterruptedException {
                try {
                    String path = request.getPath();
                    if ("POST".equals(request.getMethod()) && "/users".equals(path)) {
                        Map<String, Object> user = readBody(request);
                        int id = NEXT_ID.incrementAndGet();
                        user.put("id", id);
                        USERS.put(id, user);
                        return jsonResponse(201, user);
                    }

                    if (path != null && path.matches("/users/\\d+")) {
                        int id = Integer.parseInt(path.substring("/users/".length()));
                        Map<String, Object> user = USERS.get(id);
                        if (user == null) {
                            return new MockResponse().setResponseCode(404).setBody("{\"message\":\"User not found\"}");
                        }
                        if ("PUT".equals(request.getMethod())) {
                            user.putAll(readBody(request));
                            USERS.put(id, user);
                        }
                        return jsonResponse(200, user);
                    }
                    return new MockResponse().setResponseCode(404).setBody("{\"message\":\"Route not found\"}");
                } catch (IOException exception) {
                    return new MockResponse().setResponseCode(400).setBody("{\"message\":\"Invalid JSON\"}");
                }
            }
        });
        server.start();
    }

    @AfterClass(alwaysRun = true)
    public void stopStatefulTestApi() throws IOException {
        if (server != null) {
            server.shutdown();
        }
        USERS.clear();
    }

    @Test(groups = "regression", description = "Chain create, retrieve and update using the created resource ID")
    public void createRetrieveAndUpdateUser() {
        var api = SpecFactory.getRequestSpec(server.url("/").toString());
        Response created = RestClient.post(api, "/users", Map.of("name", "Srinivas", "role", "qa"));
        assertThat(created.statusCode(), is(201));
        int userId = created.jsonPath().getInt("id");

        Response retrieved = RestClient.get(api, "/users/{id}", Map.of("id", userId));
        assertThat(retrieved.statusCode(), is(200));
        assertThat(retrieved.jsonPath().getString("name"), equalTo("Srinivas"));

        Response updated = RestClient.put(api, "/users/{id}", Map.of("id", userId), Map.of("role", "senior-qa"));
        assertThat(updated.statusCode(), is(200));
        assertThat(updated.jsonPath().getString("role"), equalTo("senior-qa"));

        Response retrievedAfterUpdate = RestClient.get(api, "/users/{id}", Map.of("id", userId));
        assertThat(retrievedAfterUpdate.statusCode(), is(200));
        assertThat(retrievedAfterUpdate.jsonPath().getString("role"), equalTo("senior-qa"));
    }

    private static Map<String, Object> readBody(RecordedRequest request) throws IOException {
        return OBJECT_MAPPER.readValue(request.getBody().readUtf8(), new TypeReference<>() {});
    }

    private static MockResponse jsonResponse(int status, Object body) throws IOException {
        return new MockResponse()
                .setResponseCode(status)
                .addHeader("Content-Type", "application/json")
                .setBody(OBJECT_MAPPER.writeValueAsString(body));
    }
}
