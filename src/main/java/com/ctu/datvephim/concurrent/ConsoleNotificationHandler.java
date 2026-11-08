package com.ctu.datvephim.concurrent;

/**
 * Xử lý thông báo bằng cách in thông tin ra Console.
 *
 * Lớp triển khai NotificationHandler nhằm mô phỏng
 * quá trình gửi thông báo trong hệ thống đặt vé xem phim.
 */
public class ConsoleNotificationHandler implements NotificationHandler {

    /**
     * In thông tin của một tác vụ thông báo ra Console.
     *
     * Tiền điều kiện:
     * - task không được null.
     *
     * Hậu điều kiện:
     * - Thông tin của tác vụ được in ra Console
     *   nếu không xảy ra lỗi.
     *
     * @param task tác vụ thông báo cần xử lý
     * @throws IllegalArgumentException nếu task là null
     */
    @Override
    public void xuLy(NotificationTask task) {

        if (task == null) {
            throw new IllegalArgumentException(
                    "Tác vụ thông báo không được null!");
        }

        System.out.println("================================");
        System.out.println("ĐANG XỬ LÝ THÔNG BÁO");
        System.out.println("================================");
        System.out.println("Mã tác vụ: " + task.getMaTacVu());
        System.out.println("Loại: " + task.getLoaiThongBao());
        System.out.println("Mã hóa đơn: " + task.getMaHoaDon());
        System.out.println("Người nhận: " + task.getEmailNguoiNhan());
        System.out.println("Nội dung: " + task.getNoiDung());
        System.out.println("================================");
    }
}

