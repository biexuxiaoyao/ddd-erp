package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.expense.ExpenseStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_expense_request")
public class ExpenseRequestPO {

    @Id
    @Column(name = "request_no", length = 32)
    private String requestNo;

    @Column(name = "org_id", length = 32)
    private String orgId;

    @Column(length = 32)
    private String applicant;

    @Column(name = "category_code", length = 32)
    private String categoryCode;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private ExpenseStatus status;

    @Column(name = "reimbursed_at")
    private Instant reimbursedAt;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ApprovalRecordPO> approvals = new ArrayList<>();
}
