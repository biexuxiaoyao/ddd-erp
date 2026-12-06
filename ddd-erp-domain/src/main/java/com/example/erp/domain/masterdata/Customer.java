package com.example.erp.domain.masterdata;

import com.example.erp.domain.shared.DomainException;

/** 客户主数据——同物料：简单实体 + 事务脚本（非 DDD 示范）。 */
public class Customer {

    private String customerId;
    private String name;
    private String taxNo;      // 纳税人识别号（开票用）
    private String contact;

    public Customer(String customerId, String name, String taxNo, String contact) {
        if (customerId == null || customerId.isBlank()) {
            throw new DomainException("客户编码不能为空");
        }
        this.customerId = customerId;
        this.name = name;
        this.taxNo = taxNo;
        this.contact = contact;
    }

    public String getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getTaxNo() { return taxNo; }
    public String getContact() { return contact; }
}
