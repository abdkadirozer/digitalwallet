package org.example.digitalwallet.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        String jwt = jwtUtil.generateToken(authentication);

        User userPrincipal = (User) authentication.getPrincipal();
        Long customerId = userPrincipal.getCustomer() != null ? userPrincipal.getCustomer().getId() : null;

        return ResponseEntity.ok(new JwtResponse(jwt, userPrincipal.getUsername(), userPrincipal.getRole(), customerId));
    }
}