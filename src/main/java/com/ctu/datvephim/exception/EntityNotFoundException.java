package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo không tìm thấy đối tượng theo mã định danh được yêu cầu.
 */
public class EntityNotFoundException extends Exception {
    /**
     * Khởi tạo ngoại lệ với thông báo chi tiết.
     *
     * Hậu điều kiện:
     * - Thông báo được chuyển đến lớp Exception cha.
     *
     * @param message nội dung mô tả nguyên nhân lỗi
     */
    public EntityNotFoundException(String message) { super(message);
    }
}
