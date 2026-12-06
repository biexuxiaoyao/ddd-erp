package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.finance.VoucherStatus;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 凭证 PO。bizDocNo 加唯一索引：即使应用层幂等失效，
 * 并发重复生成凭证也会被数据库拒绝（幂等的最后一道防线）。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_voucher")
public class VoucherPO {

    @Id
    @Column(name = "voucher_no", length = 32)
    private String voucherNo;

    @Column(name = "biz_type", length = 32)
    private String bizType;

    @Column(name = "biz_doc_no", length = 64, unique = true)
    private String bizDocNo;

    @Column(name = "voucher_date")
    private LocalDate voucherDate;

    @Column(length = 10)
    private String period;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private VoucherStatus status;

    @OneToMany(mappedBy = "voucher", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<VoucherEntryPO> entries = new ArrayList<>();
}
