package com.ctu.datvephim.model;
import java.util.*;
public class VeXemPhim {
    private SuatChieu suatChieu;
    private Ghe ghe;
    private String ngayDat;
    private String trangThai;
    private KhachHang khachHang;
    private double dongia;

    public VeXemPhim(SuatChieu suatChieu, Ghe ghe,
                     String ngayDat, String trangThai,
                     KhachHang khachHang, double dongia) {
        this.suatChieu = suatChieu;
        this.ghe = ghe;
        this.ngayDat = ngayDat;
        this.trangThai = trangThai;
        this.khachHang = khachHang;
        this.dongia= dongia;
    }

    
    public SuatChieu getSuatChieu() {
        return suatChieu;
    }

    public void setSuatChieu(SuatChieu suatChieu) {
        this.suatChieu = suatChieu;
    }

    public Ghe getGhe() {
        return ghe;
    }

    public void setGhe(Ghe ghe) {
        this.ghe = ghe;
    }

    public String getNgayDat() {
        return ngayDat;
    }

    public void setNgayDat(String ngayDat) {
        this.ngayDat = ngayDat;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = khachHang;
    }

    public double getDonGia() {
    	return this.dongia;
    }
    
    public void setDonGia(double dongia) {
    	this.dongia=dongia;
    }
    public void huyVe() {
        this.trangThai = "DA_HUY";
    }
}


