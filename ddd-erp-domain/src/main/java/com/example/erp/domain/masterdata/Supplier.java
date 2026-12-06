package com.example.erp.domain.masterdata;

import com.example.erp.domain.shared.DomainException;

/** 供应商主数据——同物料：简单实体 + 事务脚本（非 DDD 示范）。 */
public class Supplier {

    private String supplierId;
    private String name;
    private String taxNo;
    private String contact;

    public Supplier(String supplierId, String name, String taxNo, String contact) {
        if (supplierId == null || supplierId.isBlank()) {
            throw new DomainException("供应商编码不能为空");
        }
        this.supplierId = supplierId;
        this.name = name;
        this.taxNo = taxNo;
        this.contact = contact;
    }

    public String getSupplierId() { return supplierId; }
    public String getName() { return name; }
    public String getTaxNo() { return taxNo; }
    public String getContact() { return contact; }
}
