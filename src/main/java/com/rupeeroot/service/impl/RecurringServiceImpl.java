package com.rupeeroot.service.impl;

import com.rupeeroot.dto.recurring.RecurringRequest;
import com.rupeeroot.dto.recurring.RecurringResponse;
import com.rupeeroot.dto.transaction.TransactionRequest;
import com.rupeeroot.dto.transaction.TransactionResponse;
import com.rupeeroot.entity.RecurringTransaction;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.entity.User;
import com.rupeeroot.exception.BadRequestException;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.RecurringTransactionRepository;
import com.rupeeroot.repository.UserRepository;
import com.rupeeroot.service.RecurringService;
import com.rupeeroot.service.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class RecurringServiceImpl implements RecurringService {

    private final RecurringTransactionRepository recurringRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;

    public RecurringServiceImpl(
            RecurringTransactionRepository recurringRepository,
            UserRepository userRepository,
            TransactionService transactionService
    ) {
        this.recurringRepository = recurringRepository;
        this.userRepository = userRepository;
        this.transactionService = transactionService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecurringResponse> list(Long userId) {
        LocalDate soonCutoff = LocalDate.now().plusDays(5);
        return recurringRepository.findAllByUserIdOrderByNextDueDateAsc(userId).stream()
                .map(r -> toResponse(r, soonCutoff))
                .toList();
    }

    @Override
    @Transactional
    public RecurringResponse create(Long userId, RecurringRequest request) {
        validateCategory(request.type(), request.category());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        RecurringTransaction entity = new RecurringTransaction();
        entity.setUser(user);
        applyRequest(entity, request);
        return toResponse(recurringRepository.save(entity), LocalDate.now().plusDays(5));
    }

    @Override
    @Transactional
    public RecurringResponse update(Long userId, Long id, RecurringRequest request) {
        validateCategory(request.type(), request.category());
        RecurringTransaction entity = recurringRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring item not found"));
        applyRequest(entity, request);
        return toResponse(recurringRepository.save(entity), LocalDate.now().plusDays(5));
    }

    @Override
    @Transactional
    public TransactionResponse logNow(Long userId, Long id) {
        RecurringTransaction entity = recurringRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring item not found"));

        TransactionResponse created = transactionService.create(
                userId,
                new TransactionRequest(
                        entity.getType(),
                        entity.getAmount(),
                        entity.getCategory(),
                        entity.getTitle(),
                        LocalDate.now(),
                        entity.getPaymentMethod()
                )
        );

        LocalDate next = entity.getNextDueDate().plusMonths(1).withDayOfMonth(entity.getDayOfMonth());
        entity.setNextDueDate(next);
        recurringRepository.save(entity);
        return created;
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        RecurringTransaction entity = recurringRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring item not found"));
        recurringRepository.delete(entity);
    }

    private static void validateCategory(TransactionType type, String category) {
        Set<String> allowed = type == TransactionType.INCOME
                ? TransactionServiceImpl.INCOME_CATEGORIES
                : TransactionServiceImpl.EXPENSE_CATEGORIES;
        if (!allowed.contains(category.trim())) {
            throw new BadRequestException("Invalid category '" + category + "' for " + type);
        }
    }

    private static void applyRequest(RecurringTransaction entity, RecurringRequest req) {
        entity.setTitle(req.title().trim());
        entity.setType(req.type());
        entity.setAmount(req.amount());
        entity.setCategory(req.category().trim());
        entity.setPaymentMethod(req.paymentMethod());
        entity.setDayOfMonth(req.dayOfMonth());
        entity.setNextDueDate(req.nextDueDate() != null ? req.nextDueDate() : computeNextDue(req.dayOfMonth()));
        entity.setActive(req.active() == null || req.active());
    }

    private static LocalDate computeNextDue(int dayOfMonth) {
        LocalDate today = LocalDate.now();
        LocalDate candidate = today.withDayOfMonth(dayOfMonth);
        return candidate.isBefore(today) ? candidate.plusMonths(1) : candidate;
    }

    private static RecurringResponse toResponse(RecurringTransaction r, LocalDate soonCutoff) {
        boolean dueSoon = r.isActive() && !r.getNextDueDate().isAfter(soonCutoff);
        return new RecurringResponse(
                r.getId(),
                r.getTitle(),
                r.getType(),
                r.getAmount(),
                r.getCategory(),
                r.getPaymentMethod(),
                r.getDayOfMonth(),
                r.getNextDueDate(),
                r.isActive(),
                dueSoon
        );
    }
}
