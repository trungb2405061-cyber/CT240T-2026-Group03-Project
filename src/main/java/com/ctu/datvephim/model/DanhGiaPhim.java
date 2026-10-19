package com.ctu.datvephim.model;

import java.util.Date;

public class DanhGiaPhim {

    // Thuoc tinh
    private String maDanhGia;
    private KhachHang khachHang;
    private Phim phim;
    private int diem;
    private String noiDung;
    private Date ngayDanhGia;


    // Constructor day du tham so
    public DanhGiaPhim(String maDanhGia,
                       KhachHang khachHang,
                       Phim phim,
                       int diem,
                       String noiDung,
                       Date ngayDanhGia) {
        this.maDanhGia = maDanhGia;
        this.khachHang = khachHang;
        this.phim = phim;
        this.diem = diem;
        this.noiDung = noiDung;
        this.ngayDanhGia = ngayDanhGia;
    }

    // Getter va Setter
    public String getMaDanhGia() {
        return maDanhGia;
    }

    public void setMaDanhGia(String maDanhGia) {
        this.maDanhGia = maDanhGia;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = khachHang;
    }

    public Phim getPhim() {
        return phim;
    }

    public void setPhim(Phim phim) {
        this.phim = phim;
    }

    public int getDiem() {
        return diem;
    }

    public void setDiem(int diem) {
        this.diem = diem;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    public Date getNgayDanhGia() {
        return ngayDanhGia;
    }

    public void setNgayDanhGia(Date ngayDanhGia) {
        this.ngayDanhGia = ngayDanhGia;
    }

   
}

