package org.example.digitalwallet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.digitalwallet.dto.ErrorResponse;
import org.example.digitalwallet.dto.JwtResponse;
import org.example.digitalwallet.dto.LoginRequest;
import org.example.digitalwallet.entity.User;
import org.example.digitalwallet.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication API for login and JWT token management")
public class AuthController {

    private final AuthenticationManager authenticationManager;

    private final JwtUtil jwtUtil;

    @Operation(
        summary = "Authenticate user",
        description = "Login with username and password to receive a JWT token for API authentication"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Successfully authenticated",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = JwtResponse.class),
                examples = @ExampleObject(
                    name = "Employee Login",
                    value = """
                        {
                          "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJlbXBsb3llZSIsImlhdCI6MTcwMDAwMDAwMCwiZXhwIjoxNzAwMDA3MjAwfQ...",
                          "username": "employee",
                          "role": "EMPLOYEE",
                          "customerId": null
                        }
                        """
                )
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Invalid credentials",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(
                    value = """
                        {
                          "message": "Invalid username or password",
                          "timestamp": "2025-01-15T10:30:45"
                        }
                        """
                )
            )
        )
    })
    @PostMapping("/login")
    public ResponseEntity<JwtResponse> authenticateUser(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Login credentials",
            required = true,
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = LoginRequest.class),
                examples = {
                    @ExampleObject(
                        name = "Employee Login",
                        value = """
                            {
                              "username": "employee",
                              "password": "password"
                            }
                            """
                    ),
                    @ExampleObject(
                        name = "Customer Login",
                        value = """
                            {
                              "username": "customer1",
                              "password": "password"
                            }
                            """
                    )
                }
            )
        )
        @Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        String jwt = jwtUtil.generateToken(authentication);

        User userPrincipal = (User) authentication.getPrincipal();
        Long customerId = userPrincipal.getCustomer() != null ? userPrincipal.getCustomer().getId() : null;

        return ResponseEntity.ok(new JwtResponse(
            jwt,
            userPrincipal.getUsername(),
            userPrincipal.getRole(),
            customerId
        ));
    }

}