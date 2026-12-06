package com.example.erp.interfaces.web;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.ai.AiUnavailableException;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.application.concurrence.BreakerOpenException;
import com.example.erp.application.concurrence.LockAcquireFailedException;
import com.example.erp.application.concurrence.RateLimitRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理——接口层把领域/基础设施异常翻译为 HTTP 语义：
 * 业务规则违规 400；限流 429；获取锁失败 409；AI 不可用/熔断 503；
 * AI 输出不合法 422；未知 500。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RateLimitRejectedException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ApiResponse<Void> handleRateLimit(RateLimitRejectedException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(BreakerOpenException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleBreakerOpen(BreakerOpenException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(LockAcquireFailedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleLockFailed(LockAcquireFailedException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(DomainException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleDomain(DomainException e) {
        return ApiResponse.fail(e.getMessage());
    }

    /** AI 服务不可用（网络/限流/鉴权失败）：可重试，返回 503。 */
    @ExceptionHandler(AiUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleAiUnavailable(AiUnavailableException e) {
        return ApiResponse.fail("AI 服务暂时不可用，请稍后重试: " + e.getMessage());
    }

    /** AI 输出不合法（解析失败/字段缺失/置信度不足）：不是网络问题，返回 422。 */
    @ExceptionHandler(AiOutputInvalidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ApiResponse<Void> handleAiOutputInvalid(AiOutputInvalidException e) {
        return ApiResponse.fail("AI 输出未通过校验: " + e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleUnexpected(Exception e) {
        return ApiResponse.fail("服务器内部错误: " + e.getMessage());
    }
}
