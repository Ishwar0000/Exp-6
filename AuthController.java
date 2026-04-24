package com.auth.demo.controller;

import com.auth.demo.model.*;
import com.auth.demo.repository.UserRepository;
import com.auth.demo.security.JwtUtils;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AuthController - Handles user authentication
 * Routes:
 *   POST /api/auth/login     - Login & get JWT token
 *   POST /api/auth/register  - Register new user
 *   POST /api/auth/logout    - Logout (invalidate token)
 *   GET  /api/auth/me        - Get current user info (protected)
 */
@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtUtils jwtUtils;

    /**
     * LOGIN - Authenticate user and return JWT token
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);
            Date expiresAt = jwtUtils.getExpirationFromToken(jwt);

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            List<String> roles = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            User user = userRepository.findByUsername(userDetails.getUsername())
                    .orElseThrow();

            return ResponseEntity.ok(new JwtResponse(
                    jwt,
                    user.getId(),
                    userDetails.getUsername(),
                    user.getEmail(),
                    roles,
                    expiresAt
            ));

        } catch (BadCredentialsException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 401);
            error.put("error", "Unauthorized");
            error.put("message", "Invalid username or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    /**
     * REGISTER - Create new user account
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        Map<String, Object> response = new HashMap<>();

        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            response.put("status", 400);
            response.put("error", "Bad Request");
            response.put("message", "Username '" + registerRequest.getUsername() + "' is already taken");
            return ResponseEntity.badRequest().body(response);
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            response.put("status", 400);
            response.put("error", "Bad Request");
            response.put("message", "Email is already registered");
            return ResponseEntity.badRequest().body(response);
        }

        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(encoder.encode(registerRequest.getPassword()));
        user.setRole("ROLE_USER");

        userRepository.save(user);

        response.put("status", 201);
        response.put("message", "User registered successfully!");
        response.put("username", user.getUsername());
        response.put("email", user.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * LOGOUT - Invalidate the JWT token (add to blacklist)
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logoutUser(HttpServletRequest request) {
        String headerAuth = request.getHeader("Authorization");
        Map<String, Object> response = new HashMap<>();

        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
            String jwt = headerAuth.substring(7);
            jwtUtils.blacklistToken(jwt);

            response.put("status", 200);
            response.put("message", "Successfully logged out. Token has been invalidated.");
            response.put("tokenStatus", "BLACKLISTED");
            return ResponseEntity.ok(response);
        }

        response.put("status", 400);
        response.put("error", "Bad Request");
        response.put("message", "No token provided in Authorization header");
        return ResponseEntity.badRequest().body(response);
    }

    /**
     * VALIDATE TOKEN - Check if a token is valid
     * GET /api/auth/validate
     */
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(HttpServletRequest request) {
        String headerAuth = request.getHeader("Authorization");
        Map<String, Object> response = new HashMap<>();

        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
            String jwt = headerAuth.substring(7);
            boolean isValid = jwtUtils.validateJwtToken(jwt);
            boolean isBlacklisted = jwtUtils.isTokenBlacklisted(jwt);

            response.put("valid", isValid);
            response.put("blacklisted", isBlacklisted);

            if (isValid) {
                response.put("username", jwtUtils.getUserNameFromJwtToken(jwt));
                response.put("expiresAt", jwtUtils.getExpirationFromToken(jwt));
                response.put("message", "Token is valid and active");
            } else {
                response.put("message", isBlacklisted ? "Token has been revoked (logged out)" : "Token is invalid or expired");
            }
            return ResponseEntity.ok(response);
        }

        response.put("valid", false);
        response.put("message", "No token provided");
        return ResponseEntity.ok(response);
    }
}
