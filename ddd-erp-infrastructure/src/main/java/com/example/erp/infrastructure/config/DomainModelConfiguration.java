package com.example.erp.infrastructure.config;

import com.example.erp.domain.expense.BudgetRepository;
import com.example.erp.domain.expense.BudgetDomainService;
import com.example.erp.domain.finance.AccountRepository;
import com.example.erp.domain.finance.LedgerRepository;
import com.example.erp.domain.finance.LedgerService;
import com.example.erp.domain.finance.VoucherFactory;
import com.example.erp.domain.inventory.InventoryDomainService;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.purchase.PurchaseOrderFactory;
import com.example.erp.domain.sales.SalesOrderFactory;
import com.example.erp.domain.expense.ExpenseRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 领域对象装配：领域类保持纯净（无 Spring 注解），由基础设施配置装配。 */
@Configuration
public class DomainModelConfiguration {

    @Bean
    public InventoryDomainService inventoryDomainService(InventoryRepository inventoryRepository) {
        return new InventoryDomainService(inventoryRepository);
    }

    @Bean
    public LedgerService ledgerService(LedgerRepository ledgerRepository, AccountRepository accountRepository) {
        return new LedgerService(ledgerRepository, accountRepository);
    }

    @Bean
    public BudgetDomainService budgetDomainService(BudgetRepository budgetRepository) {
        return new BudgetDomainService(budgetRepository);
    }

    @Bean
    public VoucherFactory voucherFactory() {
        return new VoucherFactory();
    }

    @Bean
    public PurchaseOrderFactory purchaseOrderFactory() {
        return new PurchaseOrderFactory();
    }

    @Bean
    public SalesOrderFactory salesOrderFactory() {
        return new SalesOrderFactory();
    }

    @Bean
    public ExpenseRequestFactory expenseRequestFactory() {
        return new ExpenseRequestFactory();
    }
}
