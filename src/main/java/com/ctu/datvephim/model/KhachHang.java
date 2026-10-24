package com.ctu.datvephim.model;

import java.time.LocalDate;

public class KhachHang extends NguoiDung{
	// Thuộc tính riêng
    private int diemTichLuy;

    // Constructor
    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        super(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);
        this.diemTichLuy = 0;
    }

    // Constructor phục vụ khởi tạo lại khách hàng đã có điểm tích lũy
    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh, int diemTichLuy) {
        this(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);

        if (diemTichLuy < 0) {
            throw new IllegalArgumentException("Diem tich luy khong duoc am.");
        }
        this.diemTichLuy = diemTichLuy;
    }

    // Getter
    public int getDiemTichLuy() {
        return diemTichLuy;
    }

    // Các phương thức nghiệp vụ
    public void congDiemTichLuy(int diem) {
        if (diem <= 0) 
            throw new IllegalArgumentException("So diem cong phai lon hon 0!");
        this.diemTichLuy = Math.addExact(this.diemTichLuy, diem);
    }

    public void suDungDiemTichLuy(int diem) {
        if (diem <= 0) 
            throw new IllegalArgumentException("So diem su dung phai lon hon 0!");
        if (diem > this.diemTichLuy)
            throw new IllegalArgumentException("Khong du diem tich luy!");
        this.diemTichLuy -= diem;
    }

    // Override Abstract Method
    @Override
    public String getVaiTro() {
        return "KHACH_HANG";
    }
}
