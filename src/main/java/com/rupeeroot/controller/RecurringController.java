package com.rupeeroot.controller;

import com.rupeeroot.dto.recurring.RecurringRequest;
import com.rupeeroot.dto.recurring.RecurringResponse;
import com.rupeeroot.dto.transaction.TransactionResponse;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.RecurringService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recurring")
public class RecurringController {

    private final RecurringService recurringService;

    public RecurringController(RecurringService recurringService) {
        this.recurringService = recurringService;
    }

    @GetMapping
    public ResponseEntity<List<RecurringResponse>> list(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(recurringService.list(user.getUserId()));
    }

    @PostMapping
    public ResponseEntity<RecurringResponse> create(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody RecurringRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recurringService.create(user.getUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecurringResponse> update(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody RecurringRequest request
    ) {
        return ResponseEntity.ok(recurringService.update(user.getUserId(), id, request));
    }

    @PostMapping("/{id}/log")
    public ResponseEntity<TransactionResponse> logNow(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recurringService.logNow(user.getUserId(), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        recurringService.delete(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
