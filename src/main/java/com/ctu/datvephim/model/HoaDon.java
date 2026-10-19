package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class HoaDon {

    private String maHoaDon;
    private String ngayTao;
    private double tongTien;
    private KhachHang khachHang;
    private int soLuongVe;
    private TrangThaiHoaDon trangThai; 
    
    public HoaDon(String maHoaDon, String ngayTao,
                  double tongTien, KhachHang khachHang,
                  int soLuongVe) {
        this.maHoaDon = maHoaDon;
        this.ngayTao = ngayTao;
        this.tongTien = tongTien;
        this.khachHang = khachHang;
        this.soLuongVe = soLuongVe;
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    public String getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(String ngayTao) {
        this.ngayTao = ngayTao;
    }

    public double getTongTien() {
        return tongTien;
    }

    public void setTongTien(double tongTien) {
        this.tongTien = tongTien;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(KhachHang khachHang) {
        this.khachHang = khachHang;
    }

    public int getSoLuongVe() {
        return soLuongVe;
    }

    public void setSoLuongVe(int soLuongVe) {
        this.soLuongVe = soLuongVe;
    }
    public TrangThaiHoaDon getTrangThai() {
        return trangThai;
    }
    public void setTrangThai(TrangThaiHoaDon trangThai) {
    	this.trangThai=trangThai;
    }
    public List<VeXemPhim> getDanhSachVe() {
        return veRepository.timTheoMaHoaDon(this.maHoaDon);
    }
    
    // Them ve vao hoa don
    public void themVe(VeXemPhim ve) {
        if (ve != null) {
            
        }
    }

    // Tinh tong tien hoa don
    public BigDecimal tinhTongTien() {
         
    }

    // Lay trang thai hoa don
    
}

