package com.ctu.datvephim.dto.request;

/**
 * DTO yêu cầu đổi mật khẩu của tài khoản đang đăng nhập (PUT /api/users/me/password).
 *
 * @param matKhauCu mật khẩu hiện tại
 * @param matKhauMoi mật khẩu mới (tối thiểu 8 ký tự và khác mật khẩu cũ)
 */
public record ChangePasswordRequest(
        String matKhauCu,
        String matKhauMoi) {

    /** Che mật khẩu cũ và mới để tránh vô tình ghi ra nhật ký hệ thống. */
    @Override
    public String toString() {
        return "ChangePasswordRequest[matKhauCu=***, matKhauMoi=***]";
    }
}
