package com.example.erp.domain.expense.preview;

/**
 * 模型返回的"原始"预审条目——【不可信输入】，故意不做任何校验。
 *
 * 为什么要多一个 Data 记录，而不让适配器直接 new PreReviewFinding？
 * 1. 模型输出里 severity 是自由字符串、code 可能被编造、evidence 可能为空，
 *    这些东西不配直接成为领域值对象；
 * 2. 先落成 Data，再交给 {@link ExpensePreReviewPolicy} 校验/清洗，
 *    才得到合法的 {@link PreReviewFinding}——"解析宽松、领域严格"的落地方式；
 * 3. 校验失败抛领域异常（400），与"AI 服务不可用"（503）、
 *    "模型输出不可解析"（422）在语义上严格区分。
 *
 * 对应地，这个类型只描述"模型说了什么"，不表达任何业务规则。
 */
public record PreReviewFindingData(String code, String severity, String message, String evidence) {
}
