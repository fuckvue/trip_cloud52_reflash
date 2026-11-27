package com.kawa.exception;

import com.kawa.utils.R;
import lombok.Getter;

/**
 * 统一异常处理
 * 和业务相关的异常
 */
@Getter
public class BusinessException extends RuntimeException {

    private Integer code = R.CODE_ERROR;

    public BusinessException() {
        super(R.MSG_ERROR);
    }

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
