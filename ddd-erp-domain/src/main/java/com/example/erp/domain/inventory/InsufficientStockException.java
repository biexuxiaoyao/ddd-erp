package com.example.erp.domain.inventory;

import com.example.erp.domain.shared.DomainException;

/** 库存不足异常。 */
public class InsufficientStockException extends DomainException {

    public InsufficientStockException(String materialId, int available, int required) {
        super("物料[" + materialId + "]可用库存不足：可用" + available + "，需要" + required);
    }
}
