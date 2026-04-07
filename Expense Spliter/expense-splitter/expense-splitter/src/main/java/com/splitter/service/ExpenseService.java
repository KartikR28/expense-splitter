package com.splitter.service;

import com.splitter.dto.ExpenseRequest;
import com.splitter.dto.SplitRequest;
import com.splitter.entity.*;
import com.splitter.repository.DebtRepository;
import com.splitter.repository.ExpenseRepository;
import com.splitter.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final DebtRepository debtRepository;
    private final UserRepository userRepository;
    private final GroupService groupService;

    public List<Expense> getGroupExpenses(Long groupId) {
        return expenseRepository.findByGroupIdOrderByCreatedAtDesc(groupId);
    }

    public Expense getExpenseById(Long expenseId) {
        return expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));
    }

    @Transactional
    public Expense addExpense(Long groupId, ExpenseRequest request, User currentUser) {
        Group group = groupService.getGroupById(groupId);
        groupService.verifyMembership(groupId, currentUser.getId());

        validateSplits(request);

        Expense expense = Expense.builder()
                .group(group)
                .paidBy(currentUser)
                .title(request.getTitle())
                .amount(request.getAmount())
                .splitType(request.getSplitType())
                .build();

        List<ExpenseSplit> splits = computeSplits(expense, request);
        expense.setSplits(splits);
        expense = expenseRepository.save(expense);

        // whenever a new expense is added, we recalculate all debts for the group
        recalculateDebts(groupId);

        return expense;
    }

    @Transactional
    public Expense updateExpense(Long expenseId, ExpenseRequest request, Long currentUserId) {
        Expense expense = getExpenseById(expenseId);

        if (!expense.getPaidBy().getId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the person who paid can edit this expense");
        }

        validateSplits(request);

        expense.setTitle(request.getTitle());
        expense.setAmount(request.getAmount());
        expense.setSplitType(request.getSplitType());
        expense.getSplits().clear();
        expense.getSplits().addAll(computeSplits(expense, request));

        expense = expenseRepository.save(expense);
        recalculateDebts(expense.getGroup().getId());

        return expense;
    }

    @Transactional
    public void deleteExpense(Long expenseId, Long currentUserId) {
        Expense expense = getExpenseById(expenseId);

        if (!expense.getPaidBy().getId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the person who paid can delete this expense");
        }

        Long groupId = expense.getGroup().getId();
        expenseRepository.delete(expense);
        recalculateDebts(groupId);
    }

    private List<ExpenseSplit> computeSplits(Expense expense, ExpenseRequest request) {
        List<SplitRequest> splitReqs = request.getSplits();
        List<ExpenseSplit> splits = new ArrayList<>();

        switch (request.getSplitType()) {
            case EQUAL -> {
                BigDecimal share = request.getAmount()
                        .divide(BigDecimal.valueOf(splitReqs.size()), 2, RoundingMode.HALF_UP);

                for (SplitRequest s : splitReqs) {
                    User user = userRepository.findById(s.getUserId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
                    splits.add(ExpenseSplit.builder().expense(expense).user(user).share(share).build());
                }
            }
            case PERCENTAGE -> {
                BigDecimal total = splitReqs.stream()
                        .map(SplitRequest::getShare)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                if (total.compareTo(BigDecimal.valueOf(100)) != 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Percentages must add up to 100");
                }

                for (SplitRequest s : splitReqs) {
                    User user = userRepository.findById(s.getUserId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
                    BigDecimal share = request.getAmount()
                            .multiply(s.getShare())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    splits.add(ExpenseSplit.builder().expense(expense).user(user).share(share).build());
                }
            }
            case EXACT -> {
                BigDecimal total = splitReqs.stream()
                        .map(SplitRequest::getShare)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                if (total.compareTo(request.getAmount()) != 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Exact splits must add up to the total amount");
                }

                for (SplitRequest s : splitReqs) {
                    User user = userRepository.findById(s.getUserId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
                    splits.add(ExpenseSplit.builder().expense(expense).user(user).share(s.getShare()).build());
                }
            }
        }

        return splits;
    }

    private void validateSplits(ExpenseRequest request) {
        if (request.getSplits() == null || request.getSplits().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one split is required");
        }
    }

    // recalculates all unsettled debts for the group from scratch
    // this is simpler than trying to patch individual debt records
    private void recalculateDebts(Long groupId) {
        debtRepository.deleteByGroupId(groupId);

        List<Expense> expenses = expenseRepository.findByGroupIdOrderByCreatedAtDesc(groupId);

        for (Expense expense : expenses) {
            User payer = expense.getPaidBy();

            for (ExpenseSplit split : expense.getSplits()) {
                User debtor = split.getUser();

                if (debtor.getId().equals(payer.getId())) continue;

                Debt debt = Debt.builder()
                        .group(expense.getGroup())
                        .debtor(debtor)
                        .creditor(payer)
                        .amount(split.getShare())
                        .build();
                debtRepository.save(debt);
            }
        }
    }
}
