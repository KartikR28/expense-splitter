package com.splitter.repository;

import com.splitter.entity.Debt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DebtRepository extends JpaRepository<Debt, Long> {

    List<Debt> findByGroupIdAndSettledFalse(Long groupId);

    List<Debt> findByGroupId(Long groupId);

    List<Debt> findByGroupIdAndSettledTrue(Long groupId);

    List<Debt> findByGroupIdAndDebtorIdAndSettledFalse(Long groupId, Long debtorId);

    List<Debt> findByGroupIdAndCreditorIdAndSettledFalse(Long groupId, Long creditorId);

    void deleteByGroupId(Long groupId);
}
