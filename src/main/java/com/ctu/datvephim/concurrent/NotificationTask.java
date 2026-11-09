package com.ctu.datvephim.concurrent;

import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một tác vụ thông báo trong hệ thống đặt vé xem phim.
 *
 * Bất biến:
 * - Mã tác vụ, loại thông báo, mã hóa đơn, email người nhận
 *   và nội dung được xác định khi khởi tạo.
 * - Các thuộc tính không thay đổi sau khi khởi tạo.
 */
public final class NotificationTask {

    private final String maTacVu;
    private final NotificationType loaiThongBao;
    private final String maHoaDon;
    private final String emailNguoiNhan;
    private final String noiDung;

    /**
     * Khởi tạo một tác vụ thông báo.
     *
     * Tiền điều kiện:
     * - Các chuỗi bắt buộc không được null hoặc rỗng.
     * - Loại thông báo không được null.
     *
     * Hậu điều kiện:
     * - Tạo tác vụ với thông tin hợp lệ đã được chuẩn hóa.
     * - Các thuộc tính không thể được gán lại.
     *
     * @param maTacVu mã định danh của tác vụ
     * @param loaiThongBao loại thông báo
     * @param maHoaDon mã hóa đơn liên quan
     * @param emailNguoiNhan email người nhận thông báo
     * @param noiDung nội dung thông báo
     * @throws IllegalArgumentException nếu chuỗi bắt buộc
     *         là null hoặc rỗng
     * @throws NullPointerException nếu loại thông báo là null
     */
    public NotificationTask(String maTacVu,
                            NotificationType loaiThongBao,
                            String maHoaDon,
                            String emailNguoiNhan,
                            String noiDung) {

        this.maTacVu = ValidationUtils.kiemTraChuoiBatBuoc(
                maTacVu, "Mã tác vụ");

        this.loaiThongBao = Objects.requireNonNull(
                loaiThongBao, "Loại thông báo không được null!");

        this.maHoaDon = ValidationUtils.kiemTraChuoiBatBuoc(
                maHoaDon, "Mã hóa đơn");

        this.emailNguoiNhan = ValidationUtils.kiemTraChuoiBatBuoc(
                emailNguoiNhan, "Email người nhận");

        this.noiDung = ValidationUtils.kiemTraChuoiBatBuoc(
                noiDung, "Nội dung thông báo");
    }

    /**
     * Lấy mã định danh của tác vụ.
     *
     * @return mã tác vụ
     */
    public String getMaTacVu() {
        return maTacVu;
    }

    /**
     * Lấy loại thông báo.
     *
     * @return loại thông báo
     */
    public NotificationType getLoaiThongBao() {
        return loaiThongBao;
    }

    /**
     * Lấy mã hóa đơn liên quan.
     *
     * @return mã hóa đơn
     */
    public String getMaHoaDon() {
        return maHoaDon;
    }

    /**
     * Lấy email người nhận.
     *
     * @return email người nhận
     */
    public String getEmailNguoiNhan() {
        return emailNguoiNhan;
    }

    /**
     * Lấy nội dung thông báo.
     *
     * @return nội dung thông báo
     */
    public String getNoiDung() {
        return noiDung;
    }

    /**
     * Trả về chuỗi mô tả thông tin của tác vụ.
     *
     * @return chuỗi biểu diễn tác vụ
     */
    @Override
    public String toString() {
        return "NotificationTask{"
                + "maTacVu='" + maTacVu + '\''
                + ", loaiThongBao=" + loaiThongBao
                + ", maHoaDon='" + maHoaDon + '\''
                + ", emailNguoiNhan='" + emailNguoiNhan + '\''
                + ", noiDung='" + noiDung + '\''
                + '}';
    }
}
