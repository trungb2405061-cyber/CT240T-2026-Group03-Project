package com.ctu.datvephim.pattern.factory;

import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;

/**
 * Concrete Creator tạo tác vụ thông báo khi đặt vé thành công.
 *
 * Thông báo chỉ xác nhận yêu cầu đặt vé đã được ghi nhận, không khẳng định hóa đơn đã được thanh toán.
 */
public final class DatVeNotificationCreator extends NotificationTaskCreator {

    /**
     * Tạo thông báo ghi nhận yêu cầu đặt vé.
     *
     * Tiền điều kiện:
     * - Mã hóa đơn và email người nhận phải hợp lệ.
     *
     * Hậu điều kiện:
     * - Tác vụ có loại DAT_VE_THANH_CONG.
     * - Nội dung nêu rõ hóa đơn đang ở trạng thái chưa thanh toán.
     *
     * @param maHoaDon mã hóa đơn đặt vé
     * @param emailNguoiNhan email của khách hàng
     * @return tác vụ thông báo đặt vé thành công
     * @throws IllegalArgumentException nếu mã hóa đơn hoặc email không hợp lệ
     */
    @Override
    public NotificationTask taoTask(String maHoaDon, String emailNguoiNhan) {
        return taoTacVu(NotificationType.DAT_VE_THANH_CONG, maHoaDon, emailNguoiNhan,
                "Yêu cầu đặt vé của bạn đã được ghi nhận. " + "Trạng thái hiện tại: Chưa thanh toán.");
    }
}
