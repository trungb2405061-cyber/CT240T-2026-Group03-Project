package com.ctu.datvephim.model;

import java.time.LocalDate;

public class QuanLy extends NguoiDung{

	// Constructor
    public QuanLy(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        super(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);
    }

    // Override Abstract Method
    @Override
    public String getVaiTro() {
        return "QUAN_LY";
    }
}
