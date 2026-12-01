package com.ctu.datvephim.model.snapshot;

import java.time.LocalDate;
import java.util.Objects;

import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;

/**
 * Bản chụp bất biến của thông tin tài khoản tại một thời điểm.
 * Không chứa mật khẩu, password hash hoặc Bearer Token.
 */
public record AccountSnapshot(
        String maTaiKhoan, String hoTen, String email, String soDienThoai,
        LocalDate ngaySinh, String diaChi, String gioiTinh, String vaiTro,
        TrangThaiTaiKhoan trangThaiTaiKhoan, Integer diemTichLuy) {

    /**
     * Tạo bản chụp hồ sơ trong phạm vi Monitor Lock của tài khoản.
     */
    public static AccountSnapshot from(NguoiDung nguoiDung) {
        Objects.requireNonNull(nguoiDung, "Người dùng không được null!");
        synchronized (nguoiDung) {
            Integer diem = nguoiDung instanceof KhachHang kh ? kh.getDiemTichLuy() : null;
            return new AccountSnapshot(nguoiDung.getId(), nguoiDung.getHoTen(), nguoiDung.getEmail(),
                    nguoiDung.getSoDienThoai(), nguoiDung.getNgaySinh(), nguoiDung.getDiaChi(),
                    nguoiDung.getGioiTinh(), nguoiDung.getVaiTro(), nguoiDung.getTrangThaiTaiKhoan(), diem);
        }
    }
}