package com.example.erp.domain.finance;

/** 凭证状态：草稿可改；过账后不可修改（财务铁律）。 */
public enum VoucherStatus {

    DRAFT("草稿"),
    POSTED("已过账");

    private final String description;

    VoucherStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
