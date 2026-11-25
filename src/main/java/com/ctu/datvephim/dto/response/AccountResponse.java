package com.ctu.datvephim.dto.response;

import java.time.LocalDate;
import java.util.Objects;

import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;

/**
 * DTO phản hồi thông tin tài khoản người dùng an toàn cho client.
 *
 * Tuyệt đối không chứa mật khẩu, chuỗi băm mật khẩu (matKhauHash) hoặc Bearer Token.
 */
public class AccountResponse {

    private final String maTaiKhoan;
    private final String hoTen;
    private final String email;
    private final String soDienThoai;
    private final LocalDate ngaySinh;
    private final String diaChi;
    private final String gioiTinh;
    private final String vaiTro;
    private final String trangThaiTaiKhoan;
    private final Integer diemTichLuy;

    private AccountResponse(NguoiDung nguoiDung) {
        Objects.requireNonNull(nguoiDung, "Người dùng không được null!");
        TrangThaiTaiKhoan trangThai = nguoiDung.getTrangThaiTaiKhoan();

        this.maTaiKhoan = nguoiDung.getId();
        this.hoTen = nguoiDung.getHoTen();
        this.email = nguoiDung.getEmail();
        this.soDienThoai = nguoiDung.getSoDienThoai();
        this.ngaySinh = nguoiDung.getNgaySinh();
        this.diaChi = nguoiDung.getDiaChi();
        this.gioiTinh = nguoiDung.getGioiTinh();
        this.vaiTro = nguoiDung.getVaiTro();
        this.trangThaiTaiKhoan = trangThai != null ? trangThai.name() : null;
        this.diemTichLuy = (nguoiDung instanceof KhachHang khachHang)
                ? khachHang.getDiemTichLuy()
                : null;
    }

    /**
     * Chuyển đổi từ Model {@link NguoiDung} sang {@link AccountResponse}.
     *
     * @param nguoiDung đối tượng người dùng nguồn
     * @return DTO thông tin tài khoản không chứa dữ liệu xác thực nhạy cảm
     * @throws NullPointerException nếu nguoiDung là null
     */
    public static AccountResponse from(NguoiDung nguoiDung) {
        return new AccountResponse(nguoiDung);
    }

    public String getMaTaiKhoan() {
        return maTaiKhoan;
    }

    public String getHoTen() {
        return hoTen;
    }

    public String getEmail() {
        return email;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public String getGioiTinh() {
        return gioiTinh;
    }

    public String getVaiTro() {
        return vaiTro;
    }

    public String getTrangThaiTaiKhoan() {
        return trangThaiTaiKhoan;
    }

    public Integer getDiemTichLuy() {
        return diemTichLuy;
    }
}
