package com.ctu.datvephim.concurrent;

/**
 * Định nghĩa phương thức xử lý thông báo trong hệ thống
 * đặt vé xem phim.
 *
 * Các lớp triển khai interface này sẽ quyết định
 * cách xử lý một NotificationTask cụ thể.
 */
public interface NotificationHandler {

    /**
     * Xử lý một tác vụ thông báo.
     *
     * Tiền điều kiện:
     * - Tác vụ thông báo được cung cấp hợp lệ.
     *
     * Hậu điều kiện:
     * - Tác vụ được xử lý theo cách của lớp triển khai
     *   nếu không xảy ra ngoại lệ.
     *
     * @param task tác vụ thông báo cần xử lý
     * @throws Exception nếu quá trình xử lý xảy ra lỗi
     */
    void xuLy(NotificationTask task) throws Exception;
}
