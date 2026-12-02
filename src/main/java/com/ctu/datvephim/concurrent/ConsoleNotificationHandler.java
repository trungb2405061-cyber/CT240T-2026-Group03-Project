package com.ctu.datvephim.concurrent;

/**
 * Xử lý thông báo bằng cách ghi thông tin ra Console phục vụ minh họa mô hình Producer - Consumer.
 *
 * Toàn bộ nội dung của một thông báo được tạo thành một khối văn bản hoàn chỉnh
 * trước khi ghi nguyên tử ra Console để tránh hiện tượng trộn dòng khi nhiều Worker chạy song song.
 */
public class ConsoleNotificationHandler implements NotificationHandler {

    private static final Object KHOA_GHI_CONSOLE = new Object();

    /**
     * Ghi thông tin của một tác vụ thông báo thành một khối hoàn chỉnh ra Console.
     *
     * Tiền điều kiện:
     * - {@code task} không được null.
     *
     * Hậu điều kiện:
     * - Thông tin mã tác vụ, loại thông báo, mã hóa đơn, người nhận và nội dung
     *   được ghi nguyên tử trong một khối thống nhất, không bị trộn dòng giữa các Worker.
     *
     * @param task tác vụ thông báo cần xử lý
     * @throws IllegalArgumentException nếu {@code task} là null
     */
    @Override
    public void xuLy(NotificationTask task) {
        if (task == null) {
            throw new IllegalArgumentException("Tác vụ thông báo không được null!");
        }

        String khoiThongBao = taoKhoiThongBao(task);
        synchronized (KHOA_GHI_CONSOLE) {
            System.out.print(khoiThongBao);
        }
    }

    /**
     * Định dạng toàn bộ nội dung của một tác vụ thành chuỗi một khối duy nhất.
     *
     * @param task tác vụ thông báo hợp lệ
     * @return chuỗi khối thông báo kết thúc bằng ký tự xuống dòng của hệ điều hành
     */
    static String taoKhoiThongBao(NotificationTask task) {
        String nl = System.lineSeparator();
        StringBuilder sb = new StringBuilder(256);
        sb.append("================================").append(nl)
                .append("ĐANG XỬ LÝ THÔNG BÁO").append(nl)
                .append("================================").append(nl)
                .append("Mã tác vụ: ").append(task.getMaTacVu()).append(nl)
                .append("Loại: ").append(task.getLoaiThongBao()).append(nl)
                .append("Mã hóa đơn: ").append(task.getMaHoaDon()).append(nl)
                .append("Người nhận: ").append(task.getEmailNguoiNhan()).append(nl)
                .append("Nội dung: ").append(task.getNoiDung()).append(nl)
                .append("================================").append(nl);
        return sb.toString();
    }
}
