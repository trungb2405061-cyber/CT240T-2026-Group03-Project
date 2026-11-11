package com.ctu.datvephim.pattern.factory;

import java.util.Objects;
import java.util.UUID;

import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Lớp Creator trong Factory Method Pattern, chịu trách nhiệm tạo tác vụ thông báo.
 *
 * Các lớp con quyết định loại thông báo và nội dung cụ thể thông qua phương thức taoTask(). 
 * Lớp cha xử lý phần chung: kiểm tra dữ liệu, chuẩn hóa chuỗi và tạo mã tác vụ mới.
 *
 * Lớp này chỉ tạo NotificationTask, không thực hiện gửi thông báo.
 */
public abstract class NotificationTaskCreator {

    /**
     * Tạo một tác vụ thông báo từ mã hóa đơn và email người nhận.
     *
     * Tiền điều kiện:
     * - Mã hóa đơn và email người nhận không được null, rỗng hoặc chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Trả về NotificationTask hợp lệ với loại và nội dung do lớp con quyết định.
     * - Không gửi thông báo và không thay đổi dữ liệu hóa đơn.
     *
     * @param maHoaDon mã hóa đơn cần thông báo
     * @param emailNguoiNhan email người nhận thông báo
     * @return tác vụ thông báo được tạo mới
     * @throws IllegalArgumentException nếu mã hóa đơn hoặc email không hợp lệ
     */
    public abstract NotificationTask taoTask(String maHoaDon, String emailNguoiNhan);

    /**
     * Tạo NotificationTask bằng các thao tác chung cho mọi Concrete Creator.
     *
     * Tiền điều kiện:
     * - Loại thông báo không được null.
     * - Mã hóa đơn, email người nhận và thông điệp phải hợp lệ.
     *
     * Hậu điều kiện:
     * - Mã tác vụ được tạo bằng UUID ngẫu nhiên.
     * - Mã hóa đơn và email được loại bỏ khoảng trắng ở hai đầu.
     * - Nội dung gồm mã hóa đơn và thông điệp do Concrete Creator cung cấp.
     *
     * @param loaiThongBao loại thông báo cần tạo
     * @param maHoaDon mã hóa đơn cần thông báo
     * @param emailNguoiNhan email người nhận thông báo
     * @param thongDiep thông điệp dành riêng cho loại thông báo
     * @return NotificationTask đã khởi tạo
     * @throws NullPointerException nếu loaiThongBao là null
     * @throws IllegalArgumentException nếu dữ liệu chuỗi không hợp lệ
     */
    protected final NotificationTask taoTacVu(NotificationType loaiThongBao, String maHoaDon,
                                            String emailNguoiNhan, String thongDiep) {
        Objects.requireNonNull(loaiThongBao, "Loại thông báo không được null!");

        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maHoaDon, "Mã hóa đơn");
        String emailHopLe = ValidationUtils.kiemTraChuoiBatBuoc(emailNguoiNhan, "Email người nhận");
        String thongDiepHopLe = ValidationUtils.kiemTraChuoiBatBuoc(thongDiep, "Nội dung thông báo");

        String noiDung = "Mã hóa đơn: " + maHopLe + ". " + thongDiepHopLe;
        return new NotificationTask(UUID.randomUUID().toString(), loaiThongBao, maHopLe, emailHopLe, noiDung);
    }
}
