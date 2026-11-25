package com.ctu.datvephim.dto.request;

/**
 * DTO yêu cầu đăng nhập vào hệ thống.
 *
 * @param email địa chỉ email tài khoản
 * @param matKhau mật khẩu đăng nhập
 */
public record LoginRequest(
        String email,
        String matKhau) {

    /** Che mật khẩu để tránh vô tình ghi ra nhật ký hệ thống. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", matKhau=***]";
    }
}
