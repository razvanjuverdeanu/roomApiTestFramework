package com.example.booking.steps;

import com.example.booking.client.ApiClient;
import com.example.booking.model.response.ResetResponse;
import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;


public class Hooks {
    @Autowired
    private ApiClient api;

    @Before("@serial")
//    @Before
    public void resetApplicationState() {
        var response = api.reset();
        assertEquals(200, response.statusCode(), "Reset endpoint should return a successful HTTP status, got " + response.statusCode());
        ResetResponse resetResponse = response.as(ResetResponse.class);
        assertEquals("RESET_COMPLETED", resetResponse.getStatus());
    }
}
