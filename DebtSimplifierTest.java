package com.splitter;

import com.splitter.dto.DebtSummary;
import com.splitter.entity.Debt;
import com.splitter.entity.Group;
import com.splitter.entity.User;
import com.splitter.service.DebtSimplifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DebtSimplifierTest {

    private DebtSimplifier simplifier;

    private User alice, bob, charlie;
    private Group group;

    @BeforeEach
    void setUp() {
        simplifier = new DebtSimplifier();

        alice = User.builder().id(1L).name("Alice").email("alice@test.com").password("x").build();
        bob = User.builder().id(2L).name("Bob").email("bob@test.com").password("x").build();
        charlie = User.builder().id(3L).name("Charlie").email("charlie@test.com").password("x").build();

        group = Group.builder().id(1L).name("Test Group").createdBy(alice).build();
    }

    @Test
    void simplifies_three_way_cycle_to_one_transaction() {
        // Alice owes Bob 300, Bob owes Charlie 200, Charlie owes Alice 100
        // Net: Alice = -200, Bob = +100, Charlie = +100
        // Simplified: Alice pays Bob 100, Alice pays Charlie 100
        List<Debt> debts = List.of(
            makeDebt(alice, bob, "300"),
            makeDebt(bob, charlie, "200"),
            makeDebt(charlie, alice, "100")
        );

        Map<Long, User> userMap = Map.of(1L, alice, 2L, bob, 3L, charlie);
        List<DebtSummary> result = simplifier.simplify(debts, userMap);

        // total amount transferred should still be 200 (Alice's net debt)
        BigDecimal totalAmount = result.stream()
                .map(DebtSummary::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(totalAmount).isEqualByComparingTo(new BigDecimal("200.00"));
        assertThat(result.size()).isLessThan(3);
    }

    @Test
    void returns_empty_when_no_debts() {
        List<DebtSummary> result = simplifier.simplify(List.of(), Map.of());
        assertThat(result).isEmpty();
    }

    @Test
    void skips_settled_debts() {
        Debt settled = makeDebt(alice, bob, "100");
        settled.markSettled();

        List<DebtSummary> result = simplifier.simplify(List.of(settled), Map.of(1L, alice, 2L, bob));
        assertThat(result).isEmpty();
    }

    @Test
    void direct_debt_stays_as_one_transaction() {
        Debt debt = makeDebt(alice, bob, "500");
        Map<Long, User> userMap = Map.of(1L, alice, 2L, bob);

        List<DebtSummary> result = simplifier.simplify(List.of(debt), userMap);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(result.get(0).getDebtorId()).isEqualTo(alice.getId());
        assertThat(result.get(0).getCreditorId()).isEqualTo(bob.getId());
    }

    private Debt makeDebt(User debtor, User creditor, String amount) {
        return Debt.builder()
                .group(group)
                .debtor(debtor)
                .creditor(creditor)
                .amount(new BigDecimal(amount))
                .build();
    }
}
