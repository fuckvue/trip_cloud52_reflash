package com.kawa.advice;


import com.kawa.exception.BusinessException;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 自定义全局统一异常处理
 * 本质使用AOP
 */
@Slf4j
@RestControllerAdvice
public class ControllerExceptionAdvice {

    /**
     * 捕获最大的异常处理
     *
     * @param e
     * @return
     */
    @ExceptionHandler(Exception.class)
    public R<?> commonExceptionHandler(Exception e) {
        log.error("[统一异常处理] 拦截到其他异常", e);
        return R.defaultError();
    }

    /**
     * 业务异常
     *
     * @param e
     * @return
     */
    @ExceptionHandler(BusinessException.class)
    public R<?> businessExceptionHandler(BusinessException e) {
        if (log.isDebugEnabled()) {
            log.debug("[统一异常处理] 拦截到业务异常", e);
        } else {
            log.warn("[统一异常处理] 拦截到业务异常, code={}, msg={}", e.getCode(), e.getMessage());
        }
        return R.error(e.getCode(), e.getMessage());
    }

}
