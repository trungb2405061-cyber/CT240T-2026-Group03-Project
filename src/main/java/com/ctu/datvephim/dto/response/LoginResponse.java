package com.ctu.datvephim.dto.response;

import java.util.Objects;

import com.ctu.datvephim.model.NguoiDung;

/**
 * DTO phản hồi kết quả đăng nhập thành công (POST /api/auth/login).
 *
 * Chỉ trả Bearer Token qua DTO này; không trả mật khẩu hoặc hash mật khẩu.
 */
public class LoginResponse {

    private static final String BEARER_TOKEN_TYPE = "Bearer";

    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
    private final String maTaiKhoan;
    private final String vaiTro;

    private LoginResponse(String accessToken, long expiresIn, String maTaiKhoan, String vaiTro) {
        this.accessToken = Objects.requireNonNull(accessToken, "Access token không được null!");
        this.tokenType = BEARER_TOKEN_TYPE;
        this.expiresIn = expiresIn;
        this.maTaiKhoan = Objects.requireNonNull(maTaiKhoan, "Mã tài khoản không được null!");
        this.vaiTro = Objects.requireNonNull(vaiTro, "Vai trò không được null!");
    }

    /**
     * Tạo đối tượng {@link LoginResponse} từ token vừa cấp và thông tin người dùng đã đăng nhập.
     *
     * @param accessToken chuỗi Bearer Token ngẫu nhiên
     * @param expiresIn thời hạn hiệu lực tính bằng giây (7200)
     * @param nguoiDung tài khoản đã xác thực thành công
     * @return đối tượng LoginResponse chuẩn
     */
    public static LoginResponse of(String accessToken, long expiresIn, NguoiDung nguoiDung) {
        Objects.requireNonNull(nguoiDung, "Người dùng không được null!");
        return new LoginResponse(accessToken, expiresIn, nguoiDung.getId(), nguoiDung.getVaiTro());
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public String getMaTaiKhoan() {
        return maTaiKhoan;
    }

    public String getVaiTro() {
        return vaiTro;
    }

    /** Che accessToken để tránh vô tình ghi ra nhật ký hệ thống. */
    @Override
    public String toString() {
        return "LoginResponse[accessToken=***, tokenType=" + tokenType
                + ", expiresIn=" + expiresIn
                + ", maTaiKhoan=" + maTaiKhoan
                + ", vaiTro=" + vaiTro + "]";
    }
}
