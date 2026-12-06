package com.example.erp.application.finance;

/** 试算平衡表行。 */
public record TrialBalanceDTO(String accountCode, String accountName, String direction,
                              String debitTotal, String creditTotal, String balance) {
}
