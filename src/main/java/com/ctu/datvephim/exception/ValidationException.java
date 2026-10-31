package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo dữ liệu đầu vào không hợp lệ theo quy tắc kiểm tra của hệ thống.
 */
public class ValidationException extends Exception {
    /**
     * Khởi tạo ngoại lệ với thông báo chi tiết.
     *
     * Hậu điều kiện:
     * - Thông báo được chuyển đến lớp Exception cha.
     *
     * @param message nội dung mô tả nguyên nhân lỗi
     */
    public ValidationException(String message) { super(message);
    }
}
