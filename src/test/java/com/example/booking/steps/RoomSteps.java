package com.example.booking.steps;

import com.example.booking.client.ApiClient;
import com.example.booking.context.ScenarioContext;
import com.example.booking.model.response.AvailabilityResponse;
import com.example.booking.model.response.RoomResponse;
import com.example.booking.model.response.ErrorResponse;
import com.example.booking.support.ReservationDataFactory;
import io.cucumber.java.en.*;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.ThreadLocalRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RoomSteps {
    @Autowired
    private ApiClient api;
    @Autowired
    private ScenarioContext context;

    @When("I request all rooms")
    public void requestAllRooms() {
        context.setResponse(api.getRooms());
    }

    @When("I request room ID {int}")
    public void requestRoomById(int id) {
        context.setResponse(api.getRoom(id));
    }

    @When("I check availability for room {int} from {string} to {string}")
    public void checkAvailability(int roomId, String start, String end) {
        context.setResponse(api.checkAvailability(roomId, start, end));
    }

    @When("I check availability for a randomly selected room using a timestamp without offset")
    public void checkAvailabilityWithoutOffset() {
        List<RoomResponse> rooms = api.getRooms().as(new TypeRef<>() {
        });
        if (rooms == null || rooms.isEmpty()) throw new AssertionError("No meeting rooms returned by GET /api/rooms");
        int roomId = rooms.get(ThreadLocalRandom.current().nextInt(rooms.size())).getId();
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withSecond(0).withNano(0);
        context.setResponse(api.checkAvailability(roomId, start.toLocalDateTime().toString(), start.plusHours(1).toString()));
    }

    @When("I check availability for a randomly selected room")
    public void checkAvailabilityForRandomRoom() {
        List<RoomResponse> rooms = api.getRooms().as(new TypeRef<>() {
        });
        if (rooms == null || rooms.isEmpty()) throw new AssertionError("No meeting rooms returned by GET /api/rooms");
        int roomId = rooms.get(ThreadLocalRandom.current().nextInt(rooms.size())).getId();
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withSecond(0).withNano(0);
        context.setResponse(api.checkAvailability(roomId, start.toString(), start.plusHours(1).toString()));
    }

    @When("I check availability for a missing room using a dynamically generated interval")
    public void checkAvailabilityForMissingRoom() {
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withSecond(0).withNano(0);
        context.setResponse(api.checkAvailability(999, start.toString(), start.plusHours(1).toString()));
    }

    @When("I check availability with invalid interval {string}")
    public void checkAvailabilityWithInvalidInterval(String testCase) {
        List<RoomResponse> rooms = api.getRooms().as(new TypeRef<>() {
        });
        if (rooms == null || rooms.isEmpty()) throw new AssertionError("No meeting rooms returned by GET /api/rooms");
        int roomId = rooms.get(ThreadLocalRandom.current().nextInt(rooms.size())).getId();
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withSecond(0).withNano(0);
        OffsetDateTime end = switch (testCase) {
            case "<15minutes" -> start.plusMinutes(14);
            case ">4h" -> start.plusHours(4).plusMinutes(1);
            case "beforeStart" -> start.minusHours(1);
            default -> throw new IllegalArgumentException("Unknown invalid interval case: " + testCase);
        };
        context.setResponse(api.checkAvailability(roomId, start.toString(), end.toString()));
    }

    @When("I check availability for a randomly selected room with a positive UTC offset")
    public void checkAvailabilityForRandomRoomWithOffset() {
        List<RoomResponse> rooms = api.getRooms().jsonPath().getList("", RoomResponse.class);
        if (rooms == null || rooms.isEmpty()) throw new AssertionError("No meeting rooms returned by GET /api/rooms");
        int roomId = rooms.get(ThreadLocalRandom.current().nextInt(rooms.size())).getId();
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.ofHours(2)).plusDays(2).withSecond(0).withNano(0);
        context.setResponse(api.checkAvailability(roomId, start.toString(), start.plusHours(1).toString()));
    }

    @When("I check availability for the interval of the active reservation")
    public void checkAvailabilityForActiveReservation() {
        context.setResponse(api.checkAvailability(context.getRoomId(), context.getStartTime(), context.getEndTime()));
    }

    @When("I check availability for the adjacent interval of the active reservation")
    public void checkAvailabilityForAdjacentInterval() {
        OffsetDateTime end = OffsetDateTime.parse(context.getEndTime());
        context.setResponse(api.checkAvailability(context.getRoomId(), end.toString(), end.plusHours(1).toString()));
    }

    @When("I check availability for the overlapping interval of the active reservation")
    public void checkAvailabilityForOverlappingInterval() {
        OffsetDateTime start = OffsetDateTime.parse(context.getStartTime());
        context.setResponse(api.checkAvailability(context.getRoomId(), start.plusMinutes(30).toString(), start.plusMinutes(90).toString()));
    }

    @Then("the response should contain {int} rooms")
    public void responseContainsRooms(int count) {
        assertEquals(200, context.getResponse().statusCode());
        List<RoomResponse> rooms = context.getResponse().jsonPath().getList("", RoomResponse.class);
        assertEquals(count, rooms.size());
    }

    @Then("rooms should be ordered by ascending ID")
    public void roomsOrderedById() {
        List<RoomResponse> rooms = context.getResponse().jsonPath().getList("", RoomResponse.class);
        List<Integer> ids = rooms.stream().map(RoomResponse::getId).toList();
        List<Integer> sorted = new ArrayList<>(ids);
        Collections.sort(sorted);
        assertEquals(sorted, ids);
    }

    @Then("room {int} should be {string} with capacity {int}")
    public void roomDetails(int id, String name, int capacity) {
        List<RoomResponse> rooms = context.getResponse().jsonPath().getList("", RoomResponse.class);
        RoomResponse room = rooms.stream().filter(item -> item.getId().longValue() == id).findFirst()
                .orElseThrow(() -> new AssertionError("Room ID not found: " + id));
        assertEquals(name, room.getName());
        assertEquals(Integer.valueOf(capacity), room.getCapacity());
    }

    @Then("the room details should be {string}, capacity {int}, location {string}")
    public void roomDetailsById(String name, int capacity, String location) {
        assertEquals(200, context.getResponse().statusCode());
        RoomResponse room = context.getResponse().as(RoomResponse.class);
        assertEquals(name, room.getName());
        assertEquals(Integer.valueOf(capacity), room.getCapacity());
        assertEquals(location, room.getLocation());
    }

    @Then("the room should be available")
    public void roomShouldBeAvailable() {
        assertEquals(200, context.getResponse().statusCode());
        AvailabilityResponse availability = context.getResponse().as(AvailabilityResponse.class);
        assertNotNull(availability.getRoomId());
        assertTrue(availability.isAvailable());
    }

    @Then("the room should not be available")
    public void roomShouldNotBeAvailable() {
        assertEquals(200, context.getResponse().statusCode());
        AvailabilityResponse availability = context.getResponse().as(AvailabilityResponse.class);
        assertNotNull(availability.getRoomId());
        assertFalse(availability.isAvailable());
    }

    @Then("the room availability request should be rejected")
    public void availabilityRequestRejected() {
        assertErrorResponse(400, "Bad Request");
    }

    @Then("the room availability response should indicate not found")
    public void availabilityRoomNotFound() {
        assertErrorResponse(404, "Not Found");
    }

    @Then("the room should be available for the adjacent interval")
    public void adjacentIntervalAvailable() {
        roomShouldBeAvailable();
    }

    private void assertErrorResponse(int expectedStatus, String expectedError) {
        Response response = context.getResponse();
        assertEquals(expectedStatus, response.statusCode(), "Unexpected error response: " + response.asString());
        ErrorResponse error = response.as(ErrorResponse.class);
        assertNotNull(error.getTimestamp());
        assertEquals(Integer.valueOf(expectedStatus), error.getStatus());
        assertEquals(expectedError, error.getError());
        assertNotNull(error.getMessage());
        assertFalse(error.getMessage().isBlank());
    }
}
