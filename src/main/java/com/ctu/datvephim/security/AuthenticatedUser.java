package com.ctu.datvephim.security;

import java.security.Principal;

/**
 * Thông tin tối thiểu của người dùng đã xác thực được lưu trong {@code SecurityContextHolder}.
 *
 * Chỉ chứa mã tài khoản và vai trò, không chứa mật khẩu, hash mật khẩu hay Bearer Token.
 *
 * @param maTaiKhoan mã định danh tài khoản
 * @param vaiTro vai trò người dùng ({@code KHACH_HANG} hoặc {@code QUAN_LY})
 */
public record AuthenticatedUser(String maTaiKhoan, String vaiTro) implements Principal {

    @Override
    public String getName() {
        return maTaiKhoan;
    }
}
