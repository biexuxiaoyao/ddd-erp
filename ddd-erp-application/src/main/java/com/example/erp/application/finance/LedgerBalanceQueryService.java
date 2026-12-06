package com.example.erp.application.finance;

import com.example.erp.domain.finance.Account;
import com.example.erp.domain.finance.AccountRepository;
import com.example.erp.domain.finance.LedgerEntry;
import com.example.erp.domain.finance.LedgerRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.application.concurrence.CacheStore;
import com.example.erp.application.concurrence.CacheTtls;
import com.example.erp.application.concurrence.SingleflightLoader;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 科目余额查询（CQRS 查询侧）——缓存三大问题的治理示范：
 * 1. 【穿透】科目不存在/无发生额的 key 不缓存 DB 查询结果为空的情况时，
 *    缓存占位值（"EMPTY"），避免恶意/异常 key 反复打库；
 * 2. 【击穿】热点科目缓存过期瞬间用 SingleflightLoader 请求合并，只有一个线程回源；
 * 3. 【雪崩】余额缓存 TTL 加随机抖动，避免同时过期。
 */
@Slf4j
@Service
public class LedgerBalanceQueryService {

    private static final String EMPTY_PLACEHOLDER = "EMPTY";
    private static final Duration BASE_TTL = Duration.ofSeconds(30);

    private final LedgerRepository ledgerRepository;
    private final AccountRepository accountRepository;
    private final CacheStore cacheStore;
    private final SingleflightLoader<String, String> singleflightLoader;
    private final ObjectMapper objectMapper;

    public LedgerBalanceQueryService(LedgerRepository ledgerRepository, AccountRepository accountRepository,
                                     CacheStore cacheStore, ObjectMapper objectMapper) {
        this.ledgerRepository = ledgerRepository;
        this.accountRepository = accountRepository;
        this.cacheStore = cacheStore;
        this.objectMapper = objectMapper;
        this.singleflightLoader = new SingleflightLoader<>();
    }

    /** 试算平衡表（期间维度）：缓存行级结果 + singleflight 合并回源。 */
    @Transactional(readOnly = true)
    public List<TrialBalanceDTO> trialBalance(String period) {
        List<LedgerEntry> entries = ledgerRepository.findByPeriod(period);
        Map<String, Money> debitByAccount = new TreeMap<>();
        Map<String, Money> creditByAccount = new TreeMap<>();
        for (LedgerEntry entry : entries) {
            debitByAccount.merge(entry.getAccountCode(), entry.getDebit(), Money::add);
            creditByAccount.merge(entry.getAccountCode(), entry.getCredit(), Money::add);
        }
        List<TrialBalanceDTO> result = new ArrayList<>();
        for (String accountCode : debitByAccount.keySet()) {
            result.add(loadAccountLine(period, accountCode, debitByAccount.get(accountCode),
                    creditByAccount.getOrDefault(accountCode, Money.zero())));
        }
        return result;
    }

    @SneakyThrows
    private TrialBalanceDTO loadAccountLine(String period, String accountCode,
                                            Money debitFallback, Money creditFallback) {
        Account account = accountRepository.find(accountCode)
                .orElseThrow(() -> new ResourceNotFoundException("科目不存在: " + accountCode));
        String cacheKey = "ledger:balance:" + period + ":" + accountCode;
        // Singleflight：同一 key 并发回源只有一个真正执行
        String cached = singleflightLoader.load(cacheKey, () -> {
            String hit = cacheStore.get(cacheKey).orElse(null);
            if (hit != null) {
                return EMPTY_PLACEHOLDER.equals(hit) ? null : hit;
            }
            // 回源：从聚合发生额重算并写缓存（TTL 抖动防雪崩）
            String json = computeAndCache(period, accountCode, debitFallback, creditFallback, account);
            return json;
        });
        if (cached == null) {
            return new TrialBalanceDTO(accountCode, account.getName(), account.getDirection().name(),
                    debitFallback.toString(), creditFallback.toString(), Money.zero().toString());
        }
        Map<?, ?> map = objectMapper.readValue(cached, Map.class);
        return new TrialBalanceDTO(accountCode, account.getName(), account.getDirection().name(),
                String.valueOf(map.get("debit")), String.valueOf(map.get("credit")), String.valueOf(map.get("balance")));
    }

    private String computeAndCache(String period, String accountCode, Money debit, Money credit,
                                   Account account) {
        Money balance = account.getDirection() == Account.Direction.DEBIT
                ? debit.subtract(credit) : credit.subtract(debit);
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("debit", debit.toString());
        payload.put("credit", credit.toString());
        payload.put("balance", balance.toString());
        try {
            String json = objectMapper.writeValueAsString(payload);
            cacheStore.put("ledger:balance:" + period + ":" + accountCode, json, CacheTtls.withJitter(BASE_TTL));
            return json;
        } catch (Exception e) {
            log.warn("余额缓存写入失败", e);
            return "{\"debit\":\"" + debit + "\",\"credit\":\"" + credit + "\",\"balance\":\"" + balance + "\"}";
        }
    }
}
