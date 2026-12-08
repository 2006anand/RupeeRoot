package com.rupeeroot.service.impl;

import com.rupeeroot.dto.split.SplitOverviewDto;
import com.rupeeroot.dto.split.SplitRequest;
import com.rupeeroot.dto.split.SplitResponse;
import com.rupeeroot.dto.split.SplitSettleRequest;
import com.rupeeroot.dto.transaction.TransactionRequest;
import com.rupeeroot.entity.*;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.SplitExpenseRepository;
import com.rupeeroot.repository.UserRepository;
import com.rupeeroot.service.SplitService;
import com.rupeeroot.service.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class SplitServiceImpl implements SplitService {

    private final SplitExpenseRepository splitRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;

    public SplitServiceImpl(
            SplitExpenseRepository splitRepository,
            UserRepository userRepository,
            TransactionService transactionService
    ) {
        this.splitRepository = splitRepository;
        this.userRepository = userRepository;
        this.transactionService = transactionService;
    }

    @Override
    @Transactional(readOnly = true)
    public SplitOverviewDto list(Long userId) {
        List<SplitExpense> rows = splitRepository.findAllByUserIdOrderBySettledAscExpenseDateDesc(userId);
        BigDecimal owedToMe = BigDecimal.ZERO;
        BigDecimal iOwe = BigDecimal.ZERO;

        for (SplitExpense s : rows) {
            if (!s.isSettled()) {
                if (s.getDirection() == SplitDirection.OWED_TO_ME) {
                    owedToMe = owedToMe.add(s.getAmount());
                } else {
                    iOwe = iOwe.add(s.getAmount());
                }
            }
        }

        return new SplitOverviewDto(
                owedToMe,
                iOwe,
                owedToMe.subtract(iOwe),
                rows.stream().map(SplitServiceImpl::toResponse).toList()
        );
    }

    @Override
    @Transactional
    public SplitResponse create(Long userId, SplitRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        SplitExpense entity = new SplitExpense();
        entity.setUser(user);
        entity.setFriendName(request.friendName().trim());
        entity.setDirection(request.direction());
        entity.setAmount(request.amount());
        entity.setDescription(request.description().trim());
        entity.setExpenseDate(request.expenseDate());
        entity.setSettled(false);

        return toResponse(splitRepository.save(entity));
    }

    @Override
    @Transactional
    public SplitResponse settle(Long userId, Long id, SplitSettleRequest request) {
        SplitExpense entity = splitRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Split record not found"));

        if (!entity.isSettled()) {
            entity.setSettled(true);
            entity.setSettledAt(Instant.now());
            splitRepository.save(entity);

            if (request != null && request.recordTransaction()) {
                TransactionType txType = entity.getDirection() == SplitDirection.OWED_TO_ME
                        ? TransactionType.INCOME
                        : TransactionType.EXPENSE;
                PaymentMethod method = request.paymentMethod() != null ? request.paymentMethod() : PaymentMethod.UPI;
                String note = "Split settled (" + entity.getFriendName() + "): " + entity.getDescription();
                if (note.length() > 255) {
                    note = note.substring(0, 255);
                }
                transactionService.create(
                        userId,
                        new TransactionRequest(txType, entity.getAmount(), "Other", note, LocalDate.now(), method)
                );
            }
        }

        return toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        SplitExpense entity = splitRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Split record not found"));
        splitRepository.delete(entity);
    }

    private static SplitResponse toResponse(SplitExpense s) {
        return new SplitResponse(
                s.getId(),
                s.getFriendName(),
                s.getDirection(),
                s.getAmount(),
                s.getDescription(),
                s.getExpenseDate(),
                s.isSettled(),
                s.getSettledAt()
        );
    }
}
