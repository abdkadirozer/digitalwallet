package org.example.digitalwallet.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;

    private Customer customer = new Customer();

    private Employee employee = new Employee();

    private Anonymous anonymous = new Anonymous();

    @Data
    public static class Customer {

        private int requestsPerMinute = 100;

    }

    @Data
    public static class Employee {

        private int requestsPerMinute = 500;

    }

    @Data
    public static class Anonymous {

        private int requestsPerMinute = 20;

    }

}