package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.finance.Account;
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
@Table(name = "t_account")
public class AccountPO {

    @Id
    @Column(name = "code", length = 16)
    private String code;

    @Column(length = 64)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 8)
    private Account.Direction direction;
}
