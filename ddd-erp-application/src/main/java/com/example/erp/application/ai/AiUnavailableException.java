package com.example.erp.application.ai;

/**
 * AI 服务不可用（网络/限流/鉴权失败）：接口层翻译为 503，提示可重试。
 * 与"输出不合法"严格区分——这里是"没拿到结果"，那里是"拿到了但不能用"。
 */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
