package com.ctu.datvephim.pattern.factory;

import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;

/**
 * Concrete Creator tạo tác vụ thông báo khi hủy vé thành công.
 *
 * Thông điệp trung tính để sử dụng cho cả trường hợp hủy một vé và hủy hóa đơn, không khẳng định tất cả vé đã bị hủy.
 */
public final class HuyVeNotificationCreator extends NotificationTaskCreator {

    /**
     * Tạo thông báo ghi nhận yêu cầu hủy vé đã được xử lý thành công.
     *
     * Tiền điều kiện:
     * - Mã hóa đơn và email người nhận phải hợp lệ.
     *
     * Hậu điều kiện:
     * - Tác vụ có loại HUY_VE.
     * - Nội dung không khẳng định toàn bộ hóa đơn đã bị hủy.
     *
     * @param maHoaDon mã hóa đơn có vé được hủy
     * @param emailNguoiNhan email của khách hàng
     * @return tác vụ thông báo hủy vé thành công
     * @throws IllegalArgumentException nếu mã hóa đơn hoặc email không hợp lệ
     */
    @Override
    public NotificationTask taoTask(String maHoaDon, String emailNguoiNhan) {
        return taoTacVu(NotificationType.HUY_VE, maHoaDon, emailNguoiNhan,
                "Yêu cầu hủy vé của bạn đã được xử lý thành công. " + "Vui lòng kiểm tra trạng thái vé trong hệ thống.");
    }
}
