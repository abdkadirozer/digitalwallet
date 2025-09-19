package org.example.digitalwallet.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.digitalwallet.enums.Role;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtResponse {

    private String token;

    private String type = "Bearer";

    private String username;

    private Role role;

    private Long customerId;

    public JwtResponse(String token, String username, Role role, Long customerId) {
        this.token = token;
        this.username = username;
        this.role = role;
        this.customerId = customerId;
    }

}