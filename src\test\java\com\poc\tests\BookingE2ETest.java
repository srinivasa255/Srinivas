package com.poc.tests;

import com.poc.framework.client.RestClient;
import com.poc.framework.endpoints.Routes;
import com.poc.framework.models.Booking;
import com.poc.framework.models.BookingDates;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

@Epic("POC API Automation")
@Feature("Booking CRUD Lifecycle")
public class BookingE2ETest extends BaseTest {
    private int createdBookingId;

    @Test(priority = 1, description = "Create a booking and verify response payload")
    @Story("Create Booking")
    @Description("Sends POST /booking with a POJO payload and asserts booking ID and fields.")
    public void testCreateBooking() {
        Booking payload = new Booking(
                "Aarav",
                "Sharma",
                250,
                true,
                new BookingDates("2026-12-10", "2026-12-15"),
                "Breakfast"
        );

        Response response = RestClient.post(Routes.BOOKING, payload);
        Assert.assertEquals(response.statusCode(), 200,
                "Booking API returned an unexpected response: " + response.asString());

        createdBookingId = response.jsonPath().getInt("bookingid");
        Assert.assertTrue(createdBookingId > 0, "Booking ID should be positive");

        Booking created = response.jsonPath().getObject("booking", Booking.class);
        Assert.assertEquals(created.getFirstname(), "Aarav");
        Assert.assertEquals(created.getTotalprice(), 250);
    }

    @Test(priority = 2, dependsOnMethods = "testCreateBooking", description = "Fetch booking and validate JSON schema")
    @Story("Get Booking & Contract Validation")
    @Description("Validates GET /booking/{id} against schemas/booking-schema.json.")
    public void testGetBookingAndSchema() {
        Response response = RestClient.get(Routes.BOOKING_BY_ID, Map.of("id", createdBookingId));
        Assert.assertEquals(response.statusCode(), 200);

        response.then().assertThat()
                .body(JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/booking-schema.json"));
    }

    @Test(priority = 3, dependsOnMethods = "testGetBookingAndSchema", description = "Update booking with auth token")
    @Story("Update Booking")
    @Description("Sends PUT /booking/{id} with cookie auth token and verifies updated fields.")
    public void testUpdateBooking() {
        Booking updatedPayload = new Booking(
                "Aarav",
                "Sharma",
                320,
                true,
                new BookingDates("2026-12-10", "2026-12-16"),
                "Airport Pickup"
        );

        Response response = RestClient.put(
                Routes.BOOKING_BY_ID,
                Map.of("id", createdBookingId),
                updatedPayload,
                authToken
        );
        Assert.assertEquals(response.statusCode(), 200);
        Assert.assertEquals(response.jsonPath().getInt("totalprice"), 320);
        Assert.assertEquals(response.jsonPath().getString("additionalneeds"), "Airport Pickup");
    }

    @Test(priority = 4, dependsOnMethods = "testUpdateBooking", description = "Delete booking and verify 404")
    @Story("Delete Booking")
    @Description("Deletes the created booking and confirms subsequent GET returns 404.")
    public void testDeleteBooking() {
        Response deleteResp = RestClient.delete(
                Routes.BOOKING_BY_ID,
                Map.of("id", createdBookingId),
                authToken
        );
        Assert.assertEquals(deleteResp.statusCode(), 201);

        Response getAfterDelete = RestClient.get(Routes.BOOKING_BY_ID, Map.of("id", createdBookingId));
        Assert.assertEquals(getAfterDelete.statusCode(), 404);
    }
}
