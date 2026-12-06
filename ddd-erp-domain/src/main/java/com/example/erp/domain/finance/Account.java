package com.example.erp.domain.finance;

import com.example.erp.domain.shared.Entity;

import java.util.Objects;

/** 会计科目（主数据，简单实体——建模决策表中的"非DDD"场景）。 */
public class Account extends Entity<String> {

    public enum Direction { DEBIT("借"), CREDIT("贷"); private final String d; Direction(String d){this.d=d;} public String d(){return d;} }

    private final String code;
    private final String name;
    private final Direction direction;

    public Account(String code, String name, Direction direction) {
        Objects.requireNonNull(code, "科目编码不能为空");
        this.code = code;
        this.name = name;
        this.direction = direction;
    }

    @Override
    public String getId() {
        return code;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public Direction getDirection() { return direction; }
}
