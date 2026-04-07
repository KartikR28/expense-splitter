package com.splitter.controller;

import com.splitter.dto.DebtSummary;
import com.splitter.entity.Debt;
import com.splitter.entity.User;
import com.splitter.repository.UserRepository;
import com.splitter.service.DebtService;
import com.splitter.service.GroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups/{groupId}/debts")
@RequiredArgsConstructor
public class DebtController {

    private final DebtService debtService;
    private final GroupService groupService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<Debt>> getRawDebts(@PathVariable Long groupId,
                                                  @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(debtService.getRawDebts(groupId));
    }

    @GetMapping("/simplified")
    public ResponseEntity<List<DebtSummary>> getSimplifiedDebts(@PathVariable Long groupId,
                                                                @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(debtService.getSimplifiedDebts(groupId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<Debt>> getMyDebts(@PathVariable Long groupId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(debtService.getMyDebts(groupId, currentUser.getId()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<Debt>> getHistory(@PathVariable Long groupId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(debtService.getSettlementHistory(groupId));
    }

    @PostMapping("/settle/{debtId}")
    public ResponseEntity<Debt> settleDebt(@PathVariable Long groupId,
                                           @PathVariable Long debtId,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        Debt settled = debtService.settleDebt(debtId, currentUser.getId());
        return ResponseEntity.ok(settled);
    }

    private User getUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
    }
}
