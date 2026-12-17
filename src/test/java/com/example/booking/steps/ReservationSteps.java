package com.example.booking.steps;

import com.example.booking.client.ApiClient;
import com.example.booking.context.ScenarioContext;
import com.example.booking.model.request.CreateReservationRequest;
import com.example.booking.model.response.ReservationResponse;
import com.example.booking.model.response.ErrorResponse;
import com.example.booking.model.response.RoomResponse;
import com.example.booking.support.ReservationDataFactory;
import io.restassured.common.mapper.TypeRef;
import org.springframework.beans.factory.annotation.Autowired;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.*;
import io.restassured.response.Response;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.ThreadLocalRandom;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ReservationSteps {
    @Autowired
    private ApiClient api;
    @Autowired
    private ScenarioContext context;
    @Autowired
    private ReservationDataFactory reservationDataFactory;

    private static OffsetDateTime dynamicStart() {
        int randomDays = ThreadLocalRandom.current().nextInt(2, 366);
        int randomMinutes = ThreadLocalRandom.current().nextInt(0, 24 * 60);
        return OffsetDateTime.now(ZoneOffset.UTC).plusDays(randomDays).plusMinutes(randomMinutes).withSecond(0).withNano(0);
    }

    private static void assertSuccessfullyCreated(Response response) {
        assertEquals(201, response.statusCode(), "Expected successful HTTP status, got " + response.statusCode() + ": " + response.asString());
    }

    private static void assertSuccessfullyOk(Response response) {
        assertEquals(200, response.statusCode(), "Expected successful HTTP status, got " + response.statusCode() + ": " + response.asString());
    }

    private static void assertErrorResponse(Response response, int expectedStatus, String expectedError) {
        assertNotNull(response, "HTTP response must not be null");
        assertEquals(expectedStatus, response.statusCode(), "Unexpected error response: " + response.asString());
        ErrorResponse error = response.as(ErrorResponse.class);
        assertNotNull( error.getTimestamp(), "Error response must contain timestamp");
        assertEquals( error.getStatus(),  Integer.valueOf(expectedStatus), "status field must match HTTP status");
        assertEquals(expectedError, error.getError());
        assertNotNull( error.getMessage(), "Error response must contain message");
        assertFalse( error.getMessage().isBlank(),"Error message must not be blank");
    }

    @Given("an active reservation exists for room {int} from {string} to {string}")
    public void activeReservationExists(int roomId, String start, String end) {
        CreateReservationRequest request = reservationDataFactory.createValidReservation(roomId, start, end);
        context.setExpectedEmployeeEmail(request.getEmployeeEmail());
        Response response = api.createReservation(request);
        assertSuccessfullyCreated(response);
        context.setReservationId(response.as(ReservationResponse.class).getId());
    }

    @Given("an active reservation exists")
    public void activeReservationExistsDefault() {
        int roomId = randomRoomId();
        OffsetDateTime start = dynamicStart();
        activeReservationExists(roomId, start.toString(), start.plusHours(1).toString());
        context.setRoomId(roomId);
        context.setStartTime(start.toString());
        context.setEndTime(start.plusHours(1).toString());
    }

    @Given("a reservation has been cancelled")
    public void reservationHasBeenCancelled() {
        activeReservationExistsDefault();
        cancelCreatedReservation();
    }

    @Given("a reservation for a randomly selected room has been cancelled")
    public void randomRoomReservationHasBeenCancelled() {
        activeReservationExistsDefault();
        cancelCreatedReservation();
    }

    private void cancelCreatedReservation() {
        Response cancelled = api.cancelReservation(context.getReservationId());
        assertSuccessfullyOk(cancelled);
        assertEquals("CANCELLED", cancelled.as(ReservationResponse.class).getStatus());
    }

    @When("I create a reservation for room {int} with email {string} from {string} to {string}")
    public void createReservation(int roomId, String email, String start, String end) {
        CreateReservationRequest request = reservationDataFactory.createReservationDTO(roomId, email, start, end);
        context.setExpectedEmployeeEmail(email);
        context.setResponse(api.createReservation(request));
        captureReservationId();
    }

    @When("I create a reservation with generated data")
    public void createReservationWithGeneratedData() {
        OffsetDateTime start = dynamicStart();
        createReservation(randomRoomId(), reservationDataFactory.generateEmail(), start.toString(), start.plusHours(1).toString());
    }

    @When("I create a reservation with generated data and a positive UTC offset")
    public void createReservationWithPositiveOffset() {
        OffsetDateTime start = dynamicStart().withOffsetSameInstant(java.time.ZoneOffset.ofHours(2));
        createReservation(randomRoomId(), reservationDataFactory.generateEmail(), start.toString(), start.plusHours(1).toString());
    }

    @When("I create a reservation with invalid email {string}")
    public void createReservationWithInvalidEmail(String email) {
        OffsetDateTime start = dynamicStart();
        createReservation(randomRoomId(), email, start.toString(), start.plusHours(1).toString());
    }

    @When("I create a reservation with invalid interval {string}")
    public void createReservationWithInvalidInterval(String testCase) {
        OffsetDateTime start = dynamicStart();
        OffsetDateTime end = switch (testCase) {
            case "<15minutes" -> start.plusMinutes(ThreadLocalRandom.current().nextInt(15));
            case ">4h" -> start.plusHours(ThreadLocalRandom.current().nextInt(4, 10)).plusMinutes(1);
            case "beforeStart" -> start.minusHours(1);
            case "equalToStart" -> start;
            default -> throw new IllegalArgumentException("Unknown invalid interval case: " + testCase);
        };

        createReservation(randomRoomId(), reservationDataFactory.generateEmail(), start.toString(), end.toString());
    }

    @When("I submit a reservation with a dynamically generated timestamp without an offset")
    public void submitReservationWithoutOffset() {
        OffsetDateTime start = dynamicStart();
        CreateReservationRequest request = CreateReservationRequest.builder()
                .roomId(randomRoomId())
                .employeeEmail(reservationDataFactory.generateEmail())
                .startTime(start.toLocalDateTime().toString())
                .endTime(start.plusHours(1).toString())
                .build();
        context.setResponse(api.createReservation(request));
    }

    @When("I create a reservation lasting {int} minutes")
    public void createReservationMinutes(int minutes) {
        OffsetDateTime start = dynamicStart();
        createReservation(randomRoomId(), reservationDataFactory.generateEmail(), start.toString(), start.plusMinutes(minutes).toString());
    }

    @When("I create a reservation lasting {int} hours")
    public void createReservationHours(int hours) {
        OffsetDateTime start = dynamicStart();
        createReservation(randomRoomId(), reservationDataFactory.generateEmail(), start.toString(), start.plusHours(hours).toString());
    }

    @When("I create an overlapping reservation in the same room")
    public void createOverlappingReservationInSameRoom() {
        OffsetDateTime start = OffsetDateTime.parse(context.getStartTime());
        createReservation(context.getRoomId(), reservationDataFactory.generateEmail(), start.plusMinutes(30).toString(), start.plusMinutes(90).toString());
    }

    @When("I create an adjacent reservation in the same room")
    public void createAdjacentReservationInSameRoom() {
        OffsetDateTime end = OffsetDateTime.parse(context.getEndTime());
        createReservation(context.getRoomId(), reservationDataFactory.generateEmail(), end.toString(), end.plusHours(1).toString());
    }

    @When("I create a replacement reservation in the same room and interval")
    public void createReplacementReservationInSameRoomAndInterval() {
        createReservation(context.getRoomId(), reservationDataFactory.generateEmail(), context.getStartTime(), context.getEndTime());
    }

    @When("I create an overlapping reservation in another room")
    public void createOverlappingReservationInAnotherRoom() {
        List<RoomResponse> rooms = api.getRooms().jsonPath().getList("", RoomResponse.class);
        int otherRoom = rooms.stream().map(RoomResponse::getId)
                .findFirst().orElseThrow(() -> new AssertionError("No second room available"));
        createReservation(otherRoom, reservationDataFactory.generateEmail(), context.getStartTime(), context.getEndTime());
    }

    private int randomRoomId() {
        List<RoomResponse> rooms = api.getRooms().jsonPath().getList("", RoomResponse.class);
        if (rooms == null || rooms.isEmpty()) throw new AssertionError("No meeting rooms returned by GET /api/rooms");
        return rooms.get(ThreadLocalRandom.current().nextInt(rooms.size())).getId();
    }

    @When("I submit a reservation with the following fields")
    public void submitReservation(DataTable table) {
        Map<String, String> values = table.asMap(String.class, String.class);
        CreateReservationRequest.CreateReservationRequestBuilder builder = CreateReservationRequest.builder();
        OffsetDateTime generatedStart = dynamicStart();
        values.forEach((key, value) -> {
            if (value == null || value.isBlank()) {
                return;
            }
            switch (key) {
                case "roomId" -> builder.roomId("DYNAMIC".equals(value) ? randomRoomId() : Integer.parseInt(value));
                case "email" -> builder.employeeEmail("DYNAMIC".equals(value) ? reservationDataFactory.generateEmail() : value);
                case "startTime" -> builder.startTime("DYNAMIC".equals(value) ? generatedStart.toString() : value);
                case "endTime" -> builder.endTime("DYNAMIC".equals(value) ? generatedStart.plusHours(1).toString() : value);
                default -> throw new IllegalArgumentException("Unknown reservation field: " + key);
            }
        });
        context.setResponse(api.createReservation(builder.build()));
        captureReservationId();
    }

    @When("I request all reservations")
    public void requestAllReservations() {
        context.setResponse(api.getReservations());
    }

    @When("I retrieve reservation ID {int}")
    public void retrieveReservation(int id) {
        context.setResponse(api.getReservation(id));
    }

    @When("I retrieve the reservation by ID")
    public void retrieveCurrentReservation() {
        context.setResponse(api.getReservation(context.getReservationId()));
    }

    @When("I cancel reservation ID {int}")
    public void cancelReservation(int id) {
        context.setResponse(api.cancelReservation(id));
    }

    @When("I cancel the reservation")
    public void cancelCurrentReservation() {
        context.setResponse(api.cancelReservation(context.getReservationId()));
    }

    @When("I cancel the same reservation again")
    public void cancelSameReservationAgain() {
        context.setResponse(api.cancelReservation(context.getReservationId()));
    }

    @Then("the reservation should be created successfully")
    public void reservationCreatedSuccessfully() {
        assertSuccessfullyCreated(context.getResponse());
        ReservationResponse reservation = context.getResponse().as(ReservationResponse.class);
        assertNotNull( reservation.getId(), "Create response should contain an id");
        assertNotNull( reservation.getRoomId(), "Create response should contain roomId");
        assertEquals("ACTIVE", reservation.getStatus());
        if (context.getExpectedEmployeeEmail() != null) {
            assertEquals(context.getExpectedEmployeeEmail(), reservation.getEmployeeEmail());
        }
        context.setReservationId(reservation.getId());
        context.setReservation(reservation);
    }

    @Then("the reservation status should be {string}")
    public void reservationStatusShouldBe(String status) {
        assertEquals(status, context.getResponse().as(ReservationResponse.class).getStatus());
    }

    @Then("the reservation status should remain {string}")
    public void reservationStatusShouldRemain(String status) {
        reservationStatusShouldBe(status);
    }

    @Then("timestamps should be returned in UTC")
    public void timestampsReturnedInUtc() {
        ReservationResponse reservation = context.getResponse().as(ReservationResponse.class);
        assertTrue(reservation.getStartTime().endsWith("Z"));
        assertTrue(reservation.getEndTime().endsWith("Z"));
    }

    @Then("the reservation should be rejected")
    public void reservationRejected() {
        assertErrorResponse(context.getResponse(), 400, "Bad Request");
    }

    @Then("the reservation should be rejected because of an overlap")
    public void reservationOverlapRejected() {
        assertErrorResponse(context.getResponse(), 409, "Conflict");
    }

    @Then("the response status should be {int}")
    public void responseStatusShouldBe(int status) {
        assertEquals(status, context.getResponse().statusCode());
    }

    @Then("the response should be successful")
    public void responseShouldBeSuccessful() {
        assertSuccessfullyOk(context.getResponse());
    }

    @Then("the response should indicate that the reservation was not found")
    public void reservationNotFound() {
        assertErrorResponse(context.getResponse(), 404, "Not Found");
    }

    @Then("the response should contain both reservations")
    public void responseContainsBothReservations() {
        List<ReservationResponse> reservations = context.getResponse().as(new TypeRef<>() {
        });
        assertEquals(2, reservations.size());
        List<String> statuses = reservations.stream().map(ReservationResponse::getStatus).toList();
        assertTrue(statuses.contains("ACTIVE"));
        assertTrue(statuses.contains("CANCELLED"));
    }

    @Then("reservations should be ordered by ascending ID")
    public void reservationsOrderedById() {
        List<ReservationResponse> reservations = context.getResponse().as(new TypeRef<>() {
        });
        List<Integer> ids = reservations.stream().map(ReservationResponse::getId).toList();
        List<Integer> sorted = new ArrayList<>(ids);
        Collections.sort(sorted);
        assertEquals(sorted, ids);
    }

    @Then("the response should contain an empty list")
    public void emptyReservations() {
        assertTrue(context.getResponse().jsonPath().getList("$").isEmpty());
    }

    @Then("the reservation should be marked as cancelled in the system")
    public void cancelledReservationPersisted() {
        Response get = api.getReservation(context.getReservationId());
        assertEquals(200, get.statusCode());
        ReservationResponse persisted = get.as(ReservationResponse.class);
        assertEquals(context.getReservationId(), persisted.getId().longValue());
        assertEquals("CANCELLED", persisted.getStatus());
    }

    @Then("the new reservation should be created successfully")
    public void newReservationCreatedSuccessfully() {
        reservationCreatedSuccessfully();
    }

    @Then("the response should contain the correct reservation details")
    public void correctReservationDetails() {
        ReservationResponse reservation = context.getResponse().as(ReservationResponse.class);
        assertEquals(context.getReservationId(), reservation.getId().longValue());
        assertNotNull(reservation.getRoomId());
        assertEquals(context.getExpectedEmployeeEmail(), reservation.getEmployeeEmail());
        assertNotNull(reservation.getStartTime());
        assertNotNull(reservation.getEndTime());
        assertNotNull(reservation.getStatus());
    }

    @Then("the response should contain the existing reservations")
    public void containsExistingReservations() {
        assertTrue(context.getResponse().jsonPath().getList("$").size() > 0);
    }

    private void captureReservationId() {
        Response response = context.getResponse();
        if (response != null && response.statusCode() == 200 && response.jsonPath().get("id") != null) {
            context.setReservationId(response.as(ReservationResponse.class).getId());
        }
    }

}
