package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.AuthResponse;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.dto.UserResponse;
import com.questdsa.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final com.questdsa.security.LoginRateLimiter loginRateLimiter;

    public AuthController(AuthService authService, com.questdsa.security.LoginRateLimiter loginRateLimiter) {
        this.authService = authService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User registered successfully", response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletResponse response,
                                                           HttpServletRequest httpRequest) {
        String clientKey = loginRateLimiter.resolveClientKey(httpRequest, request.getUsernameOrEmail());
        loginRateLimiter.checkAllowed(clientKey);
        try {
            AuthResponse authResponse = authService.login(request, response);
            loginRateLimiter.recordSuccess(clientKey);
            return ResponseEntity.ok(ApiResponse.success("Login successful", authResponse));
        } catch (org.springframework.security.authentication.BadCredentialsException ex) {
            loginRateLimiter.recordFailure(clientKey);
            throw ex;
        }
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(@Valid @RequestBody com.questdsa.dto.GoogleAuthRequest request,
                                                                 HttpServletResponse response) {
        AuthResponse authResponse = authService.loginWithGoogle(request, response);
        return ResponseEntity.ok(ApiResponse.success("Google authentication successful", authResponse));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest request,
                                                             HttpServletResponse response) {
        AuthResponse authResponse = authService.refresh(request, response);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", authResponse));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request,
                                                    HttpServletResponse response) {
        authService.logout(request, response);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Unauthenticated"));
        }
        UserResponse userResponse = authService.getCurrentUser(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Current user profile", userResponse));
    }
}
