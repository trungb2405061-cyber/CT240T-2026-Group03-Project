package com.ctu.datvephim.dto.request;

import java.time.LocalDate;

/**
 * DTO yêu cầu đăng ký tài khoản khách hàng mới.
 *
 * Không chứa trường mã tài khoản hay vai trò để bảo đảm mã tài khoản được tạo ở backend
 * và API đăng ký công khai chỉ tạo tài khoản khách hàng (KHACH_HANG).
 *
 * @param hoTen họ tên khách hàng (bắt buộc)
 * @param email địa chỉ email (bắt buộc)
 * @param matKhau mật khẩu ban đầu tối thiểu 8 ký tự (bắt buộc)
 * @param soDienThoai số điện thoại Việt Nam (bắt buộc)
 * @param ngaySinh ngày sinh theo ISO-8601 yyyy-MM-dd (tùy chọn, không ở tương lai)
 * @param diaChi địa chỉ liên hệ (tùy chọn)
 * @param gioiTinh giới tính (tùy chọn)
 */
public record RegisterRequest(
        String hoTen,
        String email,
        String matKhau,
        String soDienThoai,
        LocalDate ngaySinh,
        String diaChi,
        String gioiTinh) {

    /** Che mật khẩu để tránh vô tình ghi ra nhật ký hệ thống. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", matKhau=***]";
    }
}
