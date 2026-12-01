package com.ctu.datvephim.dto.response;

import java.time.LocalDate;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.snapshot.AccountSnapshot;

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

    private AccountResponse(AccountSnapshot snapshot) {
        this.maTaiKhoan = snapshot.maTaiKhoan();
        this.hoTen = snapshot.hoTen();
        this.email = snapshot.email();
        this.soDienThoai = snapshot.soDienThoai();
        this.ngaySinh = snapshot.ngaySinh();
        this.diaChi = snapshot.diaChi();
        this.gioiTinh = snapshot.gioiTinh();
        this.vaiTro = snapshot.vaiTro();
        this.trangThaiTaiKhoan = snapshot.trangThaiTaiKhoan() != null
                ? snapshot.trangThaiTaiKhoan().name() : null;
        this.diemTichLuy = snapshot.diemTichLuy();
    }

    /**
     * Chuyển đổi từ Model {@link NguoiDung} sang {@link AccountResponse}.
     *
     * @param nguoiDung đối tượng người dùng nguồn
     * @return DTO thông tin tài khoản không chứa dữ liệu xác thực nhạy cảm
     * @throws NullPointerException nếu nguoiDung là null
     */
    public static AccountResponse from(NguoiDung nguoiDung) {
        return fromSnapshot(AccountSnapshot.from(nguoiDung));
    }
    
    /**
     * Chuyển snapshot đã được tạo an toàn thành DTO phản hồi.
     */
    public static AccountResponse fromSnapshot(AccountSnapshot snapshot) {
        return new AccountResponse(snapshot);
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
