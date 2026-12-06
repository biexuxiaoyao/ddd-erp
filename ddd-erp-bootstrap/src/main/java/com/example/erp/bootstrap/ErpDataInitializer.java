package com.example.erp.bootstrap;

import com.example.erp.domain.expense.Budget;
import com.example.erp.domain.expense.BudgetRepository;
import com.example.erp.domain.finance.Account;
import com.example.erp.domain.finance.AccountRepository;
import com.example.erp.domain.finance.Period;
import com.example.erp.domain.finance.PeriodRepository;
import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.masterdata.Customer;
import com.example.erp.domain.masterdata.CustomerRepository;
import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.MaterialRepository;
import com.example.erp.domain.masterdata.Supplier;
import com.example.erp.domain.masterdata.SupplierRepository;
import com.example.erp.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** ERP 演示数据：科目表 / 物料 / 往来单位 / 预算 / 期间 / 期初库存。 */
@Component
@RequiredArgsConstructor
public class ErpDataInitializer implements CommandLineRunner {

    private final AccountRepository accountRepository;
    private final MaterialRepository materialRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;
    private final BudgetRepository budgetRepository;
    private final PeriodRepository periodRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (accountRepository.find("1002").isPresent()) {
            return;
        }
        seedAccounts();
        seedMasterData();
        seedInventory();
        seedBudgetAndPeriod();
    }

    private void seedAccounts() {
        List<Account> accounts = List.of(
                new Account("1002", "银行存款", Account.Direction.DEBIT),
                new Account("1122", "应收账款", Account.Direction.DEBIT),
                new Account("1405", "库存商品", Account.Direction.DEBIT),
                new Account("2202", "应付账款", Account.Direction.CREDIT),
                new Account("222101", "应交税费-进项税额", Account.Direction.DEBIT),
                new Account("222102", "应交税费-销项税额", Account.Direction.CREDIT),
                new Account("2241", "其他应付款-员工", Account.Direction.CREDIT),
                new Account("6001", "主营业务收入", Account.Direction.CREDIT),
                new Account("6602", "管理费用", Account.Direction.DEBIT));
        accounts.forEach(accountRepository::save);
    }

    private void seedMasterData() {
        materialRepository.save(new Material("M1", "笔记本电脑", "电子设备", "台", new BigDecimal("4000")));
        materialRepository.save(new Material("M2", "显示器", "电子设备", "台", new BigDecimal("800")));
        customerRepository.save(new Customer("C1", "某科技有限公司", "91330100MA27X8P", "李经理"));
        supplierRepository.save(new Supplier("S1", "某电子供应商", "91330100MA27Y9Q", "王经理"));
    }

    private void seedInventory() {
        inventoryRepository.save(Inventory.create("M1", "WH01", 100));
        inventoryRepository.save(Inventory.create("M2", "WH01", 200));
        inventoryRepository.save(Inventory.create("M1", "WH02", 10));
    }

    private void seedBudgetAndPeriod() {
        String period = "%04d-%02d".formatted(LocalDate.now().getYear(), LocalDate.now().getMonthValue());
        budgetRepository.save(Budget.open("ORG01", "TRAVEL", period, Money.ofYuan("50000")));
        periodRepository.save(Period.open(period));
    }
}
