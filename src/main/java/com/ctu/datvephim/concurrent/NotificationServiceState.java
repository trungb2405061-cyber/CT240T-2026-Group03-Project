package com.ctu.datvephim.concurrent;

/**
 * Biểu diễn các trạng thái trong vòng đời của {@link BackgroundNotificationService}.
 *
 * Chiều chuyển trạng thái hợp lệ:
 * - {@code NEW -> RUNNING -> SHUTTING_DOWN -> TERMINATED}
 * - {@code NEW -> SHUTTING_DOWN -> TERMINATED} (đóng trực tiếp khi chưa khởi động Worker)
 *
 * Dịch vụ đã chuyển sang {@code SHUTTING_DOWN} hoặc {@code TERMINATED} không được khởi động lại.
 */
public enum NotificationServiceState {

    /** Dịch vụ mới được tạo, hàng đợi sẵn sàng tiếp nhận tác vụ nhưng các Worker chưa khởi chạy. */
    NEW,

    /** Toàn bộ Worker đã được gửi vào ExecutorService và đang tiếp nhận, xử lý tác vụ. */
    RUNNING,

    /** Ngừng tiếp nhận tác vụ mới, đang xử lý nốt hàng đợi hoặc đang dừng các Worker. */
    SHUTTING_DOWN,

    /** Toàn bộ Worker và ExecutorService đã kết thúc hoàn toàn. */
    TERMINATED
}
