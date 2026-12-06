package com.example.erp.application.finance.memo;

/**
 * 凭证摘要建议端口（Port）——应用层定义能力，基础设施层用 Spring AI 实现。
 *
 * 只读能力：不写库、不改凭证、不产生领域事件，因此没有事务也没有仓储。
 */
public interface VoucherMemoAdvisor {

    GeneratedVoucherMemo advise(VoucherMemoRequest request);
}
