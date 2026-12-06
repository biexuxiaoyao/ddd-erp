package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_ledger_entry")
public class LedgerEntryPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 10)
    private String period;

    @Column(name = "account_code", length = 16)
    private String accountCode;

    @Column(name = "debit", precision = 14, scale = 2)
    private BigDecimal debit;

    @Column(name = "credit", precision = 14, scale = 2)
    private BigDecimal credit;

    @Column(name = "voucher_no", length = 32)
    private String voucherNo;

    @Column(name = "biz_doc_no", length = 64)
    private String bizDocNo;
}
