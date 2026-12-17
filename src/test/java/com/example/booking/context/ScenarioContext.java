package com.example.booking.context;

import com.example.booking.model.response.ReservationResponse;
import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import lombok.Data;
import org.springframework.stereotype.Component;

@Data
@Component
@ScenarioScope
public class ScenarioContext {
    private Response response;
    private long reservationId;
    private ReservationResponse reservation;
    private String expectedEmployeeEmail;
    private Integer roomId;
    private String startTime;
    private String endTime;

}
