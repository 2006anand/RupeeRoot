package com.rupeeroot.service;

import com.rupeeroot.dto.recurring.RecurringRequest;
import com.rupeeroot.dto.recurring.RecurringResponse;
import com.rupeeroot.dto.transaction.TransactionResponse;

import java.util.List;

public interface RecurringService {
    List<RecurringResponse> list(Long userId);
    RecurringResponse create(Long userId, RecurringRequest request);
    RecurringResponse update(Long userId, Long id, RecurringRequest request);
    TransactionResponse logNow(Long userId, Long id);
    void delete(Long userId, Long id);
}
