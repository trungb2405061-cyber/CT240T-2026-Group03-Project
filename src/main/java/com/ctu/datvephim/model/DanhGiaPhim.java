package com.ctu.datvephim.model;

import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class DanhGiaPhim {
    private final String maDanhGia;
    private final KhachHang khachHang;
    private final Phim phim;
    private final LocalDateTime ngayDanhGia;
    private int diem;
    private String noiDung;

    public DanhGiaPhim(String maDanhGia, KhachHang khachHang, Phim phim, int diem, String noiDung, LocalDateTime ngayDanhGia) {
        this.maDanhGia = ValidationUtils.kiemTraChuoiBatBuoc(maDanhGia, "Mã đánh giá");
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
        this.diem = kiemTraDiem(diem);
        this.noiDung = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
        this.ngayDanhGia = Objects.requireNonNull(ngayDanhGia, "Ngày đánh giá không được null!");
    }

    // Getters
    public String getMaDanhGia() {
        return maDanhGia;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public Phim getPhim() {
        return phim;
    }

    public int getDiem() {
        return diem;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public LocalDateTime getNgayDanhGia() {
        return ngayDanhGia;
    }

    // Cập nhật điểm đánh giá
    public void capNhatDiem(int diem) {
        this.diem = kiemTraDiem(diem);
    }

    // Cập nhật nội dung đánh giá
    public void capNhatNoiDung(String noiDung) {
        this.noiDung = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
    }

    // Cập nhật cả điểm và nội dung
    public void capNhatDanhGia(int diem, String noiDung) {
        int diemMoi = kiemTraDiem(diem);
        String noiDungMoi = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
        this.diem = diemMoi;
        this.noiDung = noiDungMoi;
    }

    // Kiểm tra điểm đánh giá từ 1 đến 5
    private static int kiemTraDiem(int diem) {
        if (diem < 1 || diem > 5) 
            throw new IllegalArgumentException("Điểm đánh giá phải nằm trong khoảng từ 1 đến 5!");      
        return diem;
    }

    // So sánh đánh giá theo mã đánh giá
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;        
        if (obj == null || getClass() != obj.getClass()) 
            return false;        
        DanhGiaPhim other = (DanhGiaPhim) obj;
        return maDanhGia.equals(other.maDanhGia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDanhGia);
    }

    @Override
    public String toString() {
        return "DanhGiaPhim{" + "maDanhGia='" + maDanhGia + '\'' + ", diem=" + diem + ", noiDung='" + noiDung + '\'' + ", ngayDanhGia=" + ngayDanhGia + '}';
    }
}