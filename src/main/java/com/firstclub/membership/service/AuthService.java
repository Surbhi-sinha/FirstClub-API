package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.LoginRequest;
import com.firstclub.membership.dto.request.RegisterRequest;
import com.firstclub.membership.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}