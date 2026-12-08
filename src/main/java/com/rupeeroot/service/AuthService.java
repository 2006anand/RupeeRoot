package com.rupeeroot.service;

import com.rupeeroot.dto.auth.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    UserProfileDto register(RegisterRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);
    UserProfileDto login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);
    void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse);
    UserProfileDto getProfile(Long userId);
    UserProfileDto updateProfile(Long userId, UpdateProfileRequest request);
    void changePassword(Long userId, ChangePasswordRequest request);
    void seedDemoData(Long userId);
    void deleteAccount(Long userId, HttpServletRequest httpRequest, HttpServletResponse httpResponse);
}
