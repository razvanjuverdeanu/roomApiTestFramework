
package com.example.booking.steps;

import com.example.booking.config.SpringConfig;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;

@CucumberContextConfiguration
@ContextConfiguration(classes = SpringConfig.class)
@TestPropertySource(locations = "classpath:application.properties")
public class CucumberSpringConfiguration {
}
