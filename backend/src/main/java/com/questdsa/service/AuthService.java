package com.questdsa.service;

import com.questdsa.dto.AuthResponse;
import com.questdsa.dto.LoginRequest;
import com.questdsa.dto.RegisterRequest;
import com.questdsa.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request, HttpServletResponse response);

    AuthResponse loginWithGoogle(com.questdsa.dto.GoogleAuthRequest request, HttpServletResponse response);

    AuthResponse refresh(HttpServletRequest request, HttpServletResponse response);

    void logout(HttpServletRequest request, HttpServletResponse response);

    UserResponse getCurrentUser(String username);
}
