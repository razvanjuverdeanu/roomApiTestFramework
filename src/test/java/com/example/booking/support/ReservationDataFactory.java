package com.example.booking.support;

import com.example.booking.model.request.CreateReservationRequest;
import com.github.javafaker.Faker;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class ReservationDataFactory {

    private final Faker faker = new Faker(Locale.ENGLISH);

    public CreateReservationRequest createValidReservation(int roomId, String start, String end) {
        return createReservationDTO(roomId, generateEmail(), start, end);
    }

    public CreateReservationRequest createReservationDTO(int roomId, String email, String start, String end) {
        return CreateReservationRequest.builder()
                .roomId(roomId)
                .employeeEmail(email)
                .startTime(start)
                .endTime(end)
                .build();
    }

    public String generateEmail() {
        return faker.internet().safeEmailAddress();
    }
}
