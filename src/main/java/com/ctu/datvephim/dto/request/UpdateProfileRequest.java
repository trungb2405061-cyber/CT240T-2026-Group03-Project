package com.ctu.datvephim.dto.request;

import java.time.LocalDate;

/**
 * DTO yêu cầu cập nhật hồ sơ cá nhân đầy đủ (PUT /api/users/me).
 *
 * Không chứa mã tài khoản, vai trò, trạng thái tài khoản hoặc mật khẩu để ngăn client
 * thay đổi các trường nhạy cảm hoặc chỉnh sửa hồ sơ của người dùng khác.
 *
 * @param hoTen họ tên mới (bắt buộc)
 * @param email địa chỉ email mới (bắt buộc)
 * @param soDienThoai số điện thoại mới (bắt buộc)
 * @param ngaySinh ngày sinh mới theo ISO-8601 yyyy-MM-dd (tùy chọn)
 * @param diaChi địa chỉ mới (tùy chọn)
 * @param gioiTinh giới tính mới (tùy chọn)
 */
public record UpdateProfileRequest(
        String hoTen,
        String email,
        String soDienThoai,
        LocalDate ngaySinh,
        String diaChi,
        String gioiTinh) {
}
