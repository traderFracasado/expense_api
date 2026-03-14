package com.expense.service;

import com.expense.api.model.LoginRequest;
import com.expense.api.model.LoginResponse;
import com.expense.config.JwtUtil;
import com.expense.model.CustomUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthService(AuthenticationManager authenticationManager, JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()));

        CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();

        String token = jwtUtil.generateToken(auth.getName(),
                userDetails.getUuid(), userDetails.getRole());

        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUsername(auth.getName());
        response.setRole(userDetails.getRole());
        response.setUuid(userDetails.getUuid().toString());
        return response;
    }
}
