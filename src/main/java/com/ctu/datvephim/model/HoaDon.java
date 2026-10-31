package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class HoaDon {
    private final String maHoaDon;
    private final LocalDateTime ngayTao;
    private final KhachHang khachHang;
    private final List<VeXemPhim> danhSachVe = new ArrayList<>();
    private TrangThaiHoaDon trangThai;
    
    public HoaDon(String maHoaDon, LocalDateTime ngayTao, KhachHang khachHang, TrangThaiHoaDon trangThai) {
        this.maHoaDon = ValidationUtils.kiemTraChuoiBatBuoc(maHoaDon, "Mã đơn đặt vé");
        this.ngayTao = Objects.requireNonNull(ngayTao, "Ngày tạo đơn không được null!");
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái đơn không được null!");
    }

    // Getters
    public String getMaHoaDon() {
        return maHoaDon;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public TrangThaiHoaDon getTrangThai() {
        return trangThai;
    }

    public List<VeXemPhim> getDanhSachVe() {
        return Collections.unmodifiableList(new ArrayList<>(danhSachVe));
    }

    // Số lượng vé trong đơn, bao gồm cả vé đã hủy
    public int getSoLuongVe() {
        return danhSachVe.size();
    }

    // Số lượng vé còn hiệu lực
    public int getSoLuongVeConHieuLuc() {
        int soLuong = 0;
        for (VeXemPhim ve : danhSachVe) 
            if (ve.kiemTraVeDaDat()) 
                soLuong++;
        return soLuong;
    }

    // Thêm vé vào đơn
    public void themVe(VeXemPhim ve) {
        Objects.requireNonNull(ve, "Vé không được null!");
        if (!ve.getKhachHang().equals(khachHang)) 
            throw new IllegalArgumentException("Vé không thuộc khách hàng của đơn đặt vé!");        
        if (!ve.kiemTraVeDaDat()) 
            throw new IllegalArgumentException("Không thể thêm vé đã bị hủy vào đơn đặt vé!");      
        if (danhSachVe.contains(ve)) 
            throw new IllegalArgumentException("Vé đã tồn tại trong đơn đặt vé!");       
        danhSachVe.add(ve);
    }

    // Tính tổng giá trị các vé còn hiệu lực
    public BigDecimal tinhTongTien() {
        BigDecimal tongTien = BigDecimal.ZERO;
        for (VeXemPhim ve : danhSachVe) 
            if (ve.kiemTraVeDaDat()) 
                tongTien = tongTien.add(ve.getGiaVe());          
        return tongTien;
    }

    public BigDecimal getTongTien() {
        return tinhTongTien();
    }

    // Cập nhật trạng thái đơn
    public void capNhatTrangThai(TrangThaiHoaDon trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái đơn không được null!");
    }

    // So sánh đơn đặt vé theo mã đơn
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;      
        if (obj == null || getClass() != obj.getClass()) 
            return false;
        HoaDon other = (HoaDon) obj;
        return maHoaDon.equals(other.maHoaDon);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maHoaDon);
    }

    @Override
    public String toString() {
        return "HoaDon{" + "maHoaDon='" + maHoaDon + '\'' + ", ngayTao=" + ngayTao + ", soLuongVe=" + getSoLuongVe() + ", tongTien=" + tinhTongTien() + ", trangThai=" + trangThai + '}';
    }
}