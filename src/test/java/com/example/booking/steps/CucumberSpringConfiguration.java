
package com.example.booking.steps;

import com.example.booking.config.SpringConfig;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.test.context.ContextConfiguration;

@CucumberContextConfiguration
@ContextConfiguration(classes = SpringConfig.class)
public class CucumberSpringConfiguration {
}
