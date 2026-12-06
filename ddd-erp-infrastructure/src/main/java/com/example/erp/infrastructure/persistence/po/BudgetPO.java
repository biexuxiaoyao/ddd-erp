package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_budget")
public class BudgetPO {

    @Id
    @Column(name = "budget_key", length = 96)
    private String budgetKey;

    @Column(name = "org_id", length = 32)
    private String orgId;

    @Column(name = "category_code", length = 32)
    private String categoryCode;

    @Column(length = 10)
    private String period;

    @Column(name = "total_amount", precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "occupied", precision = 14, scale = 2)
    private BigDecimal occupied;

    @Column(name = "used", precision = 14, scale = 2)
    private BigDecimal used;

    @OneToMany(mappedBy = "budget", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<BudgetOccupationPO> occupations = new ArrayList<>();
}
