package com.ctu.datvephim.model;

import java.time.LocalDate;

public class KhachHang extends NguoiDung{
    private int diemTichLuy;

    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        super(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);
        this.diemTichLuy = 0;
    }

    // Constructor phuc vu khoi tao lai khach hang da co diem tich luy, vi du khi nap du lieu.
    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh, int diemTichLuy) {
        this(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);

        if (diemTichLuy < 0) {
            throw new IllegalArgumentException("Diem tich luy khong duoc am.");
        }
        this.diemTichLuy = diemTichLuy;
    }

    public int getDiemTichLuy() {
        return diemTichLuy;
    }

    public void congDiemTichLuy(int diem) {
        if (diem <= 0) {
            throw new IllegalArgumentException("So diem cong phai lon hon 0.");
        }
        this.diemTichLuy = Math.addExact(this.diemTichLuy, diem);
    }

    public void suDungDiemTichLuy(int diem) {
        if (diem <= 0) {
            throw new IllegalArgumentException("So diem su dung phai lon hon 0.");
        }
        if (diem > this.diemTichLuy) {
            throw new IllegalArgumentException("Khong du diem tich luy.");
        }
        this.diemTichLuy -= diem;
    }

    @Override
    public String getVaiTro() {
        return "KHACH_HANG";
    }
}
