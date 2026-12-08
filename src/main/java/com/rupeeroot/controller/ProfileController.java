package com.rupeeroot.controller;

import com.rupeeroot.dto.auth.ChangePasswordRequest;
import com.rupeeroot.dto.auth.UpdateProfileRequest;
import com.rupeeroot.dto.auth.UserProfileDto;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final AuthService authService;

    public ProfileController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<UserProfileDto> getProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(authService.getProfile(user.getUserId()));
    }

    @PutMapping
    public ResponseEntity<UserProfileDto> updateProfile(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(authService.updateProfile(user.getUserId(), request));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(user.getUserId(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated"));
    }

    @PostMapping("/demo-data")
    public ResponseEntity<Map<String, String>> seedDemoData(@AuthenticationPrincipal CustomUserDetails user) {
        authService.seedDemoData(user.getUserId());
        return ResponseEntity.ok(Map.of("message", "Sample INR data added to your account"));
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(
            @AuthenticationPrincipal CustomUserDetails user,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        authService.deleteAccount(user.getUserId(), httpRequest, httpResponse);
        return ResponseEntity.noContent().build();
    }
}
