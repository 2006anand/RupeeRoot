package com.rupeeroot.service;

import com.rupeeroot.dto.transaction.TransactionRequest;
import com.rupeeroot.dto.transaction.TransactionResponse;
import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface TransactionService {
    Page<TransactionResponse> list(
            Long userId,
            TransactionType type,
            String category,
            PaymentMethod paymentMethod,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            Pageable pageable
    );
    TransactionResponse getById(Long userId, Long id);
    TransactionResponse create(Long userId, TransactionRequest request);
    TransactionResponse update(Long userId, Long id, TransactionRequest request);
    void delete(Long userId, Long id);
    String exportCsv(
            Long userId,
            TransactionType type,
            String category,
            PaymentMethod paymentMethod,
            LocalDate startDate,
            LocalDate endDate,
            String search
    );
}
