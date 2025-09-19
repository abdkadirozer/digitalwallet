package org.example.digitalwallet.service;

import org.example.digitalwallet.enums.Role;

public interface RateLimitingService {

    boolean isAllowed(String clientId, Role userRole, String endpoint);

    int getRemainingRequests(String clientId, Role userRole, String endpoint);

    long getResetTime(String clientId, String endpoint);

}