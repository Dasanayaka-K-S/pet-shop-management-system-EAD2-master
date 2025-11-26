package com.petshopmanagementsystem.Pet.shop.management.system.controller;


import com.petshopmanagementsystem.Pet.shop.management.system.DTO.AuthenticationRequest;
import com.petshopmanagementsystem.Pet.shop.management.system.DTO.AuthenticationResponse;
import com.petshopmanagementsystem.Pet.shop.management.system.model.User;

import com.petshopmanagementsystem.Pet.shop.management.system.security.JwtUtil;
import com.petshopmanagementsystem.Pet.shop.management.system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:3000")
public class JwtAuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    /**
     * JWT Login endpoint - generates JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthenticationRequest authRequest) {
        try {
            System.out.println("🔐 JWT Login attempt for user: " + authRequest.getUsername());

            // Authenticate user
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            authRequest.getUsername(),
                            authRequest.getPassword()
                    )
            );

            // Load user details
            final UserDetails userDetails = userDetailsService.loadUserByUsername(authRequest.getUsername());
            final User user = userService.findByUsername(authRequest.getUsername());

            // Generate JWT token
            final String jwt = jwtUtil.generateToken(userDetails);

            System.out.println("✅ JWT Login successful for user: " + authRequest.getUsername());

            // Return token response
            AuthenticationResponse response = new AuthenticationResponse(
                    jwt,
                    authRequest.getUsername(),
                    "Login successful",
                    jwtUtil.getExpirationTime()
            );

            return ResponseEntity.ok(response);

        } catch (BadCredentialsException e) {
            System.err.println("❌ Invalid credentials for user: " + authRequest.getUsername());

            Map<String, String> error = new HashMap<>();
            error.put("message", "Invalid username or password");
            error.put("status", "error");

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);

        } catch (Exception e) {
            System.err.println("❌ JWT Login error: " + e.getMessage());

            Map<String, String> error = new HashMap<>();
            error.put("message", "Login failed: " + e.getMessage());
            error.put("status", "error");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * JWT Register endpoint
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        try {
            System.out.println("📝 JWT Registration attempt for user: " + user.getUsername());

            User newUser = userService.registerUser(user);

            System.out.println("✅ User registered successfully: " + newUser.getUsername());

            Map<String, String> response = new HashMap<>();
            response.put("message", "User registered successfully");
            response.put("username", newUser.getUsername());
            response.put("status", "success");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            error.put("status", "error");
            return ResponseEntity.badRequest().body(error);
        } catch (Exception e) {
            System.err.println("❌ Registration error: " + e.getMessage());

            Map<String, String> error = new HashMap<>();
            error.put("message", "Registration failed: " + e.getMessage());
            error.put("status", "error");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Validate token endpoint
     */
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader("Authorization") String authHeader) {
        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                String username = jwtUtil.extractUsername(token);

                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (jwtUtil.validateToken(token, userDetails)) {
                    Map<String, Object> response = new HashMap<>();
                    response.put("valid", true);
                    response.put("username", username);
                    response.put("message", "Token is valid");

                    return ResponseEntity.ok(response);
                }
            }

            Map<String, Object> error = new HashMap<>();
            error.put("valid", false);
            error.put("message", "Invalid token");

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("valid", false);
            error.put("message", "Token validation failed");

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    /**
     * JWT Logout endpoint (client-side token deletion)
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        Map<String, String> response = new HashMap<>();
        response.put("message", "Logged out successfully");
        response.put("status", "success");

        return ResponseEntity.ok(response);
    }
}