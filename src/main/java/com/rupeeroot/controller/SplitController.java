package com.rupeeroot.controller;

import com.rupeeroot.dto.split.SplitOverviewDto;
import com.rupeeroot.dto.split.SplitRequest;
import com.rupeeroot.dto.split.SplitResponse;
import com.rupeeroot.dto.split.SplitSettleRequest;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.SplitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/splits")
public class SplitController {

    private final SplitService splitService;

    public SplitController(SplitService splitService) {
        this.splitService = splitService;
    }

    @GetMapping
    public ResponseEntity<SplitOverviewDto> list(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(splitService.list(user.getUserId()));
    }

    @PostMapping
    public ResponseEntity<SplitResponse> create(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody SplitRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(splitService.create(user.getUserId(), request));
    }

    @PostMapping("/{id}/settle")
    public ResponseEntity<SplitResponse> settle(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @RequestBody(required = false) SplitSettleRequest request
    ) {
        return ResponseEntity.ok(splitService.settle(user.getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        splitService.delete(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
