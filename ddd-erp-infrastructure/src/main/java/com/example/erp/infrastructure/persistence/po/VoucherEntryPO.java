package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_voucher_entry")
public class VoucherEntryPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "line_no")
    private int lineNo;

    @Column(name = "account_code", length = 16)
    private String accountCode;

    @Column(name = "account_name", length = 64)
    private String accountName;

    @Column(name = "debit", precision = 14, scale = 2)
    private BigDecimal debit;

    @Column(name = "credit", precision = 14, scale = 2)
    private BigDecimal credit;

    @Column(name = "auxiliary_type", length = 16)
    private String auxiliaryType;

    @Column(name = "auxiliary_code", length = 32)
    private String auxiliaryCode;

    @Column(length = 128)
    private String summary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_no")
    private VoucherPO voucher;
}
