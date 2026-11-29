package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo thao tác quản trị bị từ chối do vi phạm điều kiện hoặc ràng buộc nghiệp vụ hiện tại.
 *
 * Được {@code GlobalExceptionHandler} ánh xạ thành HTTP 409 với mã lỗi {@code ADMIN_OPERATION_NOT_ALLOWED}.
 */
public class AdminOperationNotAllowedException extends RuntimeException {

    /**
     * Khởi tạo ngoại lệ với thông báo mô tả nguyên nhân nghiệp vụ.
     *
     * @param message nội dung lỗi trả về cho quản lý
     */
    public AdminOperationNotAllowedException(String message) {
        super(message);
    }

    /**
     * Khởi tạo ngoại lệ kèm ngoại lệ gốc từ Java Core.
     *
     * @param message nội dung lỗi trả về cho quản lý
     * @param cause ngoại lệ gốc
     */
    public AdminOperationNotAllowedException(String message, Throwable cause) {
        super(message, cause);
    }
}
