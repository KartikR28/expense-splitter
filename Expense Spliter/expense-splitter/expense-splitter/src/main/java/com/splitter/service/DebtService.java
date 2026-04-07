package com.splitter.service;

import com.splitter.dto.DebtSummary;
import com.splitter.entity.Debt;
import com.splitter.entity.User;
import com.splitter.repository.DebtRepository;
import com.splitter.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DebtService {

    private final DebtRepository debtRepository;
    private final UserRepository userRepository;
    private final DebtSimplifier debtSimplifier;

    public List<Debt> getRawDebts(Long groupId) {
        return debtRepository.findByGroupIdAndSettledFalse(groupId);
    }

    public List<DebtSummary> getSimplifiedDebts(Long groupId) {
        List<Debt> unsettled = debtRepository.findByGroupIdAndSettledFalse(groupId);

        // build a map of userId -> User so the simplifier can include names
        Map<Long, User> userMap = unsettled.stream()
                .flatMap(d -> java.util.stream.Stream.of(d.getDebtor(), d.getCreditor()))
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        return debtSimplifier.simplify(unsettled, userMap);
    }

    public List<Debt> getMyDebts(Long groupId, Long userId) {
        List<Debt> owedByMe = debtRepository.findByGroupIdAndDebtorIdAndSettledFalse(groupId, userId);
        List<Debt> owedToMe = debtRepository.findByGroupIdAndCreditorIdAndSettledFalse(groupId, userId);
        owedByMe.addAll(owedToMe);
        return owedByMe;
    }

    public List<Debt> getSettlementHistory(Long groupId) {
        return debtRepository.findByGroupIdAndSettledTrue(groupId);
    }

    @Transactional
    public Debt settleDebt(Long debtId, Long currentUserId) {
        Debt debt = debtRepository.findById(debtId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Debt not found"));

        if (!debt.getDebtor().getId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the debtor can mark this as settled");
        }

        if (debt.isSettled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This debt is already settled");
        }

        debt.markSettled();
        return debtRepository.save(debt);
    }
}
