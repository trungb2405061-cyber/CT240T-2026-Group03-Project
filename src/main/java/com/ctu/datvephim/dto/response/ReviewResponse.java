package com.ctu.datvephim.dto.response;

import java.time.LocalDateTime;

import com.ctu.datvephim.model.DanhGiaPhim;

/**
 * DTO cung cấp thông tin đánh giá phim cho client.
 *
 * Không chứa email, số điện thoại, mật khẩu hoặc thông tin riêng tư của người đánh giá.
 *
 * @param maDanhGia mã đánh giá
 * @param maPhim mã phim được đánh giá
 * @param tenKhachHang tên hiển thị của người đánh giá
 * @param diem điểm đánh giá
 * @param noiDung nội dung nhận xét
 * @param ngayDanhGia thời điểm tạo đánh giá
 * @param cuaToi đánh giá có thuộc khách hàng hiện tại hay không
 */
public record ReviewResponse(
        String maDanhGia,
        String maPhim,
        String tenKhachHang,
        int diem,
        String noiDung,
        LocalDateTime ngayDanhGia,
        boolean cuaToi) {

    /**
     * Chuyển Model đánh giá thành Response DTO.
     *
     * Phương thức phải được gọi trong phạm vi khóa phối hợp thích hợp để bảo đảm dữ liệu nhất quán.
     *
     * @param danhGia đánh giá cần chuyển đổi
     * @param maKhachHangHienTai mã khách hàng hiện tại, có thể null nếu chưa đăng nhập hoặc không phải khách hàng
     * @return DTO đánh giá phim
     */
    public static ReviewResponse from(DanhGiaPhim danhGia, String maKhachHangHienTai) {
        boolean cuaToi = maKhachHangHienTai != null && maKhachHangHienTai.equals(danhGia.getKhachHang().getId());
        return new ReviewResponse(
                danhGia.getMaDanhGia(),
                danhGia.getPhim().getMaPhim(),
                danhGia.getKhachHang().getHoTen(),
                danhGia.getDiem(),
                danhGia.getNoiDung(),
                danhGia.getNgayDanhGia(),
                cuaToi);
    }
}