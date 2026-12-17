package com.example.booking.client;

import com.example.booking.config.Config;
import com.example.booking.model.request.CreateReservationRequest;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import static io.restassured.RestAssured.given;

@Component
public class ApiClient {
    @Autowired
    Config config;

    public Response reset() {
        return given().baseUri(config.getBaseUrl()).contentType("application/json")
                .when().post("/api/test/reset");
    }

    public Response createReservation(CreateReservationRequest body) {
        return given().baseUri(config.getBaseUrl()).contentType("application/json")
                .body(body).when().post("/api/reservations");
    }

    public Response getReservations() {
        return given().baseUri(config.getBaseUrl()).when().get("/api/reservations");
    }

    public Response getReservation(long id) {
        return given().baseUri(config.getBaseUrl()).pathParam("id", id)
                .when().get("/api/reservations/{id}");
    }

    public Response cancelReservation(long id) {
        return given().baseUri(config.getBaseUrl()).pathParam("id", id)
                .when().post("/api/reservations/{id}/cancel");
    }

    public Response getRooms() {
        return given().baseUri(config.getBaseUrl()).when().get("/api/rooms");
    }

    public Response getRoom(long id) {
        return given().baseUri(config.getBaseUrl()).pathParam("id", id)
                .when().get("/api/rooms/{id}");
    }

    public Response checkAvailability(long roomId, String startTime, String endTime) {
        return given().baseUri(config.getBaseUrl()).pathParam("id", roomId)
                .queryParam("startTime", startTime).queryParam("endTime", endTime)
                .when().get("/api/rooms/{id}/availability");
    }
}
