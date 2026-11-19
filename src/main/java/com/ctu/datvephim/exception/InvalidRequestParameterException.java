package com.ctu.datvephim.exception;

/**
 * Ngoại lệ dành riêng cho tham số HTTP Request không hợp lệ.
 *
 * Ví dụ:
 * - keyword rỗng hoặc chỉ có khoảng trắng.
 * - sort không thuộc time hoặc price.
 *
 * Ngoại lệ này thuộc tầng REST API và không thay thế ValidationException của Java Core.
 */
public class InvalidRequestParameterException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public InvalidRequestParameterException(String message) {
        super(message);
    }
}
