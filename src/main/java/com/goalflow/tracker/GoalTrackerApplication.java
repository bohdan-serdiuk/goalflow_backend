package com.goalflow.tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GoalTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(GoalTrackerApplication.class, args);
    }
}
