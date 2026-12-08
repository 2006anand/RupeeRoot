package com.rupeeroot.service.impl;

import com.rupeeroot.dto.transaction.TransactionRequest;
import com.rupeeroot.dto.transaction.TransactionResponse;
import com.rupeeroot.entity.PaymentMethod;
import com.rupeeroot.entity.Transaction;
import com.rupeeroot.entity.TransactionType;
import com.rupeeroot.entity.User;
import com.rupeeroot.exception.BadRequestException;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.TransactionRepository;
import com.rupeeroot.repository.UserRepository;
import com.rupeeroot.service.TransactionService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TransactionServiceImpl implements TransactionService {

    public static final Set<String> INCOME_CATEGORIES = Set.of(
            "Salary", "Pocket Money", "Scholarship", "Freelancing", "Business", "Investment Returns", "Other"
    );
    public static final Set<String> EXPENSE_CATEGORIES = Set.of(
            "Food", "Transportation", "Education", "Shopping", "Entertainment",
            "Healthcare", "Bills", "Rent", "Subscriptions", "Other"
    );

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public TransactionServiceImpl(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> list(
            Long userId,
            TransactionType type,
            String category,
            PaymentMethod paymentMethod,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            Pageable pageable
    ) {
        return transactionRepository.findAll(
                buildSpecification(userId, type, category, paymentMethod, startDate, endDate, search),
                pageable
        ).map(TransactionServiceImpl::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportCsv(
            Long userId,
            TransactionType type,
            String category,
            PaymentMethod paymentMethod,
            LocalDate startDate,
            LocalDate endDate,
            String search
    ) {
        List<Transaction> rows = transactionRepository.findAll(
                buildSpecification(userId, type, category, paymentMethod, startDate, endDate, search),
                Sort.by(Sort.Direction.DESC, "transactionDate", "id")
        );
        StringBuilder sb = new StringBuilder("id,date,type,category,payment_method,amount,description\n");
        for (Transaction t : rows) {
            sb.append(t.getId()).append(',')
              .append(t.getTransactionDate()).append(',')
              .append(t.getType()).append(',')
              .append(csvCell(t.getCategory())).append(',')
              .append(t.getPaymentMethod()).append(',')
              .append(t.getAmount()).append(',')
              .append(csvCell(t.getDescription() != null ? t.getDescription() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private static Specification<Transaction> buildSpecification(
            Long userId,
            TransactionType type,
            String category,
            PaymentMethod paymentMethod,
            LocalDate startDate,
            LocalDate endDate,
            String search
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(root.get("category"), category.trim()));
            }
            if (paymentMethod != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("transactionDate"), endDate));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern),
                        cb.like(cb.lower(root.get("category")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String csvCell(String raw) {
        String safe = raw;
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getById(Long userId, Long id) {
        Transaction tx = transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        return toDto(tx);
    }

    @Override
    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        validateCategory(request.type(), request.category());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Transaction tx = new Transaction();
        tx.setUser(user);
        applyRequest(tx, request);
        return toDto(transactionRepository.save(tx));
    }

    @Override
    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        validateCategory(request.type(), request.category());
        Transaction tx = transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        applyRequest(tx, request);
        return toDto(transactionRepository.save(tx));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        Transaction tx = transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        transactionRepository.delete(tx);
    }

    private static void validateCategory(TransactionType type, String category) {
        Set<String> allowed = type == TransactionType.INCOME ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        if (!allowed.contains(category.trim())) {
            throw new BadRequestException("Invalid category '" + category + "' for " + type);
        }
    }

    private static void applyRequest(Transaction tx, TransactionRequest req) {
        tx.setType(req.type());
        tx.setAmount(req.amount());
        tx.setCategory(req.category().trim());
        tx.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        tx.setTransactionDate(req.transactionDate());
        tx.setPaymentMethod(req.paymentMethod());
    }

    private static TransactionResponse toDto(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getCategory(),
                tx.getDescription(),
                tx.getTransactionDate(),
                tx.getPaymentMethod(),
                tx.getCreatedAt()
        );
    }
}
