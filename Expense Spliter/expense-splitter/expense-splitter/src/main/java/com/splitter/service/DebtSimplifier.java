package com.splitter.service;

import com.splitter.dto.DebtSummary;
import com.splitter.entity.Debt;
import com.splitter.entity.User;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class DebtSimplifier {

    /**
     * Takes the raw list of debts for a group and reduces them to the
     * minimum number of transactions needed to settle everything.
     *
     * The idea: instead of tracking A owes B, B owes C separately,
     * we compute each person's net balance and greedily match the
     * biggest creditor with the biggest debtor until everyone's settled.
     */
    public List<DebtSummary> simplify(List<Debt> rawDebts, Map<Long, User> userMap) {
        Map<Long, BigDecimal> netBalance = new HashMap<>();

        for (Debt debt : rawDebts) {
            if (debt.isSettled()) continue;

            Long debtorId = debt.getDebtor().getId();
            Long creditorId = debt.getCreditor().getId();

            netBalance.merge(debtorId, debt.getAmount().negate(), BigDecimal::add);
            netBalance.merge(creditorId, debt.getAmount(), BigDecimal::add);
        }

        // split into who gets money (creditors) and who owes money (debtors)
        PriorityQueue<long[]> creditors = new PriorityQueue<>(
            (a, b) -> Long.compare(b[1], a[1])
        );
        PriorityQueue<long[]> debtors = new PriorityQueue<>(
            (a, b) -> Long.compare(a[1], b[1])
        );

        for (Map.Entry<Long, BigDecimal> entry : netBalance.entrySet()) {
            long cents = entry.getValue().multiply(BigDecimal.valueOf(100)).longValue();
            if (cents > 0) {
                creditors.offer(new long[]{entry.getKey(), cents});
            } else if (cents < 0) {
                debtors.offer(new long[]{entry.getKey(), cents});
            }
        }

        List<DebtSummary> result = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            long[] creditor = creditors.poll();
            long[] debtor = debtors.poll();

            long settle = Math.min(creditor[1], -debtor[1]);
            BigDecimal settleAmount = BigDecimal.valueOf(settle).divide(BigDecimal.valueOf(100));

            User debtorUser = userMap.get(debtor[0]);
            User creditorUser = userMap.get(creditor[0]);

            result.add(new DebtSummary(
                debtor[0], debtorUser != null ? debtorUser.getName() : "Unknown",
                creditor[0], creditorUser != null ? creditorUser.getName() : "Unknown",
                settleAmount
            ));

            long remainCreditor = creditor[1] - settle;
            long remainDebtor = debtor[1] + settle;

            if (remainCreditor > 0) creditors.offer(new long[]{creditor[0], remainCreditor});
            if (remainDebtor < 0) debtors.offer(new long[]{debtor[0], remainDebtor});
        }

        return result;
    }
}
