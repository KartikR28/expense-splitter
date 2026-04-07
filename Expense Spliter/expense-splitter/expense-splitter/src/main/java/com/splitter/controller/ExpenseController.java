package com.splitter.controller;

import com.splitter.dto.ExpenseRequest;
import com.splitter.entity.Expense;
import com.splitter.entity.User;
import com.splitter.repository.UserRepository;
import com.splitter.service.ExpenseService;
import com.splitter.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final GroupService groupService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<Expense> addExpense(@PathVariable Long groupId,
                                              @Valid @RequestBody ExpenseRequest request,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        Expense expense = expenseService.addExpense(groupId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(expense);
    }

    @GetMapping
    public ResponseEntity<List<Expense>> getExpenses(@PathVariable Long groupId,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(expenseService.getGroupExpenses(groupId));
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<Expense> getExpense(@PathVariable Long groupId,
                                              @PathVariable Long expenseId,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(expenseService.getExpenseById(expenseId));
    }

    @PutMapping("/{expenseId}")
    public ResponseEntity<Expense> updateExpense(@PathVariable Long groupId,
                                                 @PathVariable Long expenseId,
                                                 @Valid @RequestBody ExpenseRequest request,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        Expense updated = expenseService.updateExpense(expenseId, request, currentUser.getId());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<?> deleteExpense(@PathVariable Long groupId,
                                           @PathVariable Long expenseId,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        expenseService.deleteExpense(expenseId, currentUser.getId());
        return ResponseEntity.ok(Map.of("message", "Expense deleted"));
    }

    private User getUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
    }
}
