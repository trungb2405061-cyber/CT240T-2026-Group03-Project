package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo mã định danh đã tồn tại hoặc bị trùng với dữ liệu hiện có.
 */
public class DuplicateKeyException extends Exception {
    /**
     * Khởi tạo ngoại lệ với thông báo chi tiết.
     *
     * Hậu điều kiện:
     * - Thông báo được chuyển đến lớp Exception cha.
     *
     * @param message nội dung mô tả nguyên nhân lỗi
     */
    public DuplicateKeyException(String message) { super(message);
    }
}
