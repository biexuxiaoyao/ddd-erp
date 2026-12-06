package com.example.erp.application.ai;

/**
 * AI 输出不合法（解析失败/字段缺失/置信度不足）：接口层翻译为 422。
 *
 * 与"服务不可用"区分：这是模型/提示词的问题，盲目重试通常无效，
 * 应先调整提示词、模型或人工处理。
 */
public class AiOutputInvalidException extends RuntimeException {

    public AiOutputInvalidException(String message) {
        super(message);
    }

    public AiOutputInvalidException(String message, Throwable cause) {
        super(message, cause);
    }
}
