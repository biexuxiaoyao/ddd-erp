package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.finance.Period;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_period")
public class PeriodPO {

    @Id
    @Column(length = 10)
    private String period;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Period.Status status;
}
