package com.rupeeroot.controller;

import com.rupeeroot.dto.transaction.PagedResponse;
import com.rupeeroot.dto.transaction.TransactionRequest;
import com.rupeeroot.dto.transaction.TransactionResponse;
import com.rupeeroot.dto.transaction.TypedTransactionRequest;
import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping("/transactions")
    public ResponseEntity<PagedResponse<TransactionResponse>> list(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(PagedResponse.from(transactionService.list(
                user.getUserId(), type, category, paymentMethod, startDate, endDate, search, pageable)));
    }

    @GetMapping(value = "/transactions/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search
    ) {
        String csv = transactionService.exportCsv(
                user.getUserId(), type, category, paymentMethod, startDate, endDate, search);
        byte[] payload = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rupeeroot-transactions.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .contentLength(payload.length)
                .body(payload);
    }

    @GetMapping("/transactions/{id}")
    public ResponseEntity<TransactionResponse> getOne(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(transactionService.getById(user.getUserId(), id));
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> create(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody TransactionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.create(user.getUserId(), request));
    }

    @PutMapping("/transactions/{id}")
    public ResponseEntity<TransactionResponse> update(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody TransactionRequest request
    ) {
        return ResponseEntity.ok(transactionService.update(user.getUserId(), id, request));
    }

    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id
    ) {
        transactionService.delete(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/income")
    public ResponseEntity<PagedResponse<TransactionResponse>> listIncome(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(PagedResponse.from(transactionService.list(
                user.getUserId(), TransactionType.INCOME, category, paymentMethod, startDate, endDate, search, pageable)));
    }

    @PostMapping("/income")
    public ResponseEntity<TransactionResponse> createIncome(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody TypedTransactionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.create(
                user.getUserId(),
                new TransactionRequest(TransactionType.INCOME, req.amount(), req.category(), req.description(), req.transactionDate(), req.paymentMethod())
        ));
    }

    @GetMapping("/expenses")
    public ResponseEntity<PagedResponse<TransactionResponse>> listExpenses(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(PagedResponse.from(transactionService.list(
                user.getUserId(), TransactionType.EXPENSE, category, paymentMethod, startDate, endDate, search, pageable)));
    }

    @PostMapping("/expenses")
    public ResponseEntity<TransactionResponse> createExpense(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody TypedTransactionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.create(
                user.getUserId(),
                new TransactionRequest(TransactionType.EXPENSE, req.amount(), req.category(), req.description(), req.transactionDate(), req.paymentMethod())
        ));
    }
}
