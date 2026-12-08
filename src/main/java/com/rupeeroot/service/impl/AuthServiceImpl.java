package com.rupeeroot.service.impl;

import com.rupeeroot.dto.auth.*;
import com.rupeeroot.entity.*;
import com.rupeeroot.exception.BadRequestException;
import com.rupeeroot.exception.DuplicateResourceException;
import com.rupeeroot.exception.ResourceNotFoundException;
import com.rupeeroot.repository.*;
import com.rupeeroot.security.CustomUserDetails;
import com.rupeeroot.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final SavingsGoalRepository goalRepository;
    private final RecurringTransactionRepository recurringRepository;
    private final SplitExpenseRepository splitRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthServiceImpl(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            BudgetRepository budgetRepository,
            SavingsGoalRepository goalRepository,
            RecurringTransactionRepository recurringRepository,
            SplitExpenseRepository splitRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.goalRepository = goalRepository;
        this.recurringRepository = recurringRepository;
        this.splitRepository = splitRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Override
    @Transactional
    public UserProfileDto register(RegisterRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);

        authenticateSession(normalizedEmail, request.password(), httpRequest, httpResponse);
        return toDto(saved);
    }

    @Override
    public UserProfileDto login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Authentication auth = authenticateSession(normalizedEmail, request.password(), httpRequest, httpResponse);
        CustomUserDetails details = (CustomUserDetails) auth.getPrincipal();
        return getProfile(details.getUserId());
    }

    @Override
    public void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), httpRequest, httpResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toDto(user);
    }

    @Override
    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(request.fullName().trim());
        user.setMonthlyAllowanceGoal(request.monthlyAllowanceGoal());
        return toDto(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void seedDemoData(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        LocalDate today = LocalDate.now();
        YearMonth ym = YearMonth.from(today);
        LocalDate monthStart = ym.atDay(1);

        List<Transaction> txList = List.of(
                tx(user, TransactionType.INCOME, "24500.00", "Salary", "Monthly internship stipend", monthStart),
                tx(user, TransactionType.INCOME, "4500.00", "Freelancing", "Landing page UI work", today.minusDays(5)),
                tx(user, TransactionType.EXPENSE, "6500.00", "Rent", "PG / Hostel rent", monthStart.plusDays(1)),
                tx(user, TransactionType.EXPENSE, "2150.00", "Food", "Mess & groceries", today.minusDays(3)),
                tx(user, TransactionType.EXPENSE, "1100.00", "Food", "Cafe & snacks", today.minusDays(1)),
                tx(user, TransactionType.EXPENSE, "780.00", "Transportation", "Metro card recharge", today.minusDays(4)),
                tx(user, TransactionType.EXPENSE, "499.00", "Subscriptions", "Music & cloud storage", today.minusDays(2)),
                tx(user, TransactionType.EXPENSE, "1200.00", "Education", "DSA prep books", today.minusDays(6))
        );
        transactionRepository.saveAll(txList);

        seedBudgetIfMissing(user, "Food", ym, "4000.00");
        seedBudgetIfMissing(user, "Transportation", ym, "1500.00");
        seedBudgetIfMissing(user, "Rent", ym, "6500.00");

        SavingsGoal g1 = new SavingsGoal();
        g1.setUser(user);
        g1.setName("Emergency Fund");
        g1.setTargetAmount(new BigDecimal("25000.00"));
        g1.setCurrentAmount(new BigDecimal("18000.00"));
        g1.setTargetDate(today.plusMonths(2));
        g1.setStatus(GoalStatus.ACTIVE);

        SavingsGoal g2 = new SavingsGoal();
        g2.setUser(user);
        g2.setName("Noise-Cancelling Headphones");
        g2.setTargetAmount(new BigDecimal("8000.00"));
        g2.setCurrentAmount(new BigDecimal("4200.00"));
        g2.setTargetDate(today.plusDays(25));
        g2.setStatus(GoalStatus.ACTIVE);
        goalRepository.saveAll(List.of(g1, g2));

        RecurringTransaction r1 = new RecurringTransaction();
        r1.setUser(user);
        r1.setTitle("Hostel / PG Rent");
        r1.setType(TransactionType.EXPENSE);
        r1.setAmount(new BigDecimal("6500.00"));
        r1.setCategory("Rent");
        r1.setPaymentMethod(PaymentMethod.UPI);
        r1.setDayOfMonth(5);
        r1.setNextDueDate(today.plusDays(2));
        r1.setActive(true);

        RecurringTransaction r2 = new RecurringTransaction();
        r2.setUser(user);
        r2.setTitle("Mobile & Fiber Plan");
        r2.setType(TransactionType.EXPENSE);
        r2.setAmount(new BigDecimal("699.00"));
        r2.setCategory("Bills");
        r2.setPaymentMethod(PaymentMethod.UPI);
        r2.setDayOfMonth(15);
        r2.setNextDueDate(today.plusDays(4));
        r2.setActive(true);
        recurringRepository.saveAll(List.of(r1, r2));

        SplitExpense s1 = new SplitExpense();
        s1.setUser(user);
        s1.setFriendName("Rohan");
        s1.setDirection(SplitDirection.OWED_TO_ME);
        s1.setAmount(new BigDecimal("850.00"));
        s1.setDescription("Weekend dinner split");
        s1.setExpenseDate(today.minusDays(2));

        SplitExpense s2 = new SplitExpense();
        s2.setUser(user);
        s2.setFriendName("Ananya");
        s2.setDirection(SplitDirection.I_OWE);
        s2.setAmount(new BigDecimal("320.00"));
        s2.setDescription("Shared cab to airport");
        s2.setExpenseDate(today.minusDays(1));
        splitRepository.saveAll(List.of(s1, s2));
    }

    @Override
    @Transactional
    public void deleteAccount(Long userId, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        userRepository.delete(user);
        logout(httpRequest, httpResponse);
    }

    private void seedBudgetIfMissing(User user, String category, YearMonth ym, String limit) {
        if (!budgetRepository.existsByUserIdAndCategoryAndBudgetMonthAndBudgetYear(
                user.getId(), category, ym.getMonthValue(), ym.getYear())) {
            Budget b = new Budget();
            b.setUser(user);
            b.setCategory(category);
            b.setBudgetMonth(ym.getMonthValue());
            b.setBudgetYear(ym.getYear());
            b.setLimitAmount(new BigDecimal(limit));
            budgetRepository.save(b);
        }
    }

    private static Transaction tx(User user, TransactionType type, String amt, String cat, String desc, LocalDate date) {
        Transaction t = new Transaction();
        t.setUser(user);
        t.setType(type);
        t.setAmount(new BigDecimal(amt));
        t.setCategory(cat);
        t.setDescription(desc);
        t.setTransactionDate(date);
        t.setPaymentMethod(type == TransactionType.INCOME ? PaymentMethod.BANK_TRANSFER : PaymentMethod.UPI);
        return t;
    }

    private Authentication authenticateSession(
            String email,
            String rawPassword,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, rawPassword)
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        return auth;
    }

    private static UserProfileDto toDto(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMonthlyAllowanceGoal()
        );
    }
}
