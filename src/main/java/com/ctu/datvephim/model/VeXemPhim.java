package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class VeXemPhim {
    private final String maVe;
    private final SuatChieu suatChieu;
    private final Ghe ghe;
    private final LocalDateTime thoiGianDat;
    private final KhachHang khachHang;
    private final BigDecimal giaVe;
    private TrangThaiVe trangThai;

    public VeXemPhim(String maVe, SuatChieu suatChieu, Ghe ghe, LocalDateTime thoiGianDat, KhachHang khachHang, BigDecimal giaVe) {
        this.maVe = ValidationUtils.kiemTraChuoiBatBuoc(maVe, "Mã vé");
        this.suatChieu = Objects.requireNonNull(suatChieu, "Suất chiếu không được null.");
        this.ghe = Objects.requireNonNull(ghe, "Ghế không được null.");       
        // Ghế phải thuộc phòng chiếu của suất chiếu
        if (!ghe.getPhongChieu().equals(suatChieu.getPhongChieu())) 
            throw new IllegalArgumentException("Ghế không thuộc phòng chiếu của suất chiếu!");      
        this.thoiGianDat = Objects.requireNonNull(thoiGianDat, "Thời gian đặt vé không được null!");
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        this.giaVe = kiemTraGiaVe(giaVe);        
        // Vé mới được tạo ở trạng thái đã đặt     
        this.trangThai = TrangThaiVe.DA_DAT;
    }

    // Getters
    public String getMaVe() {
        return maVe;
    }

    public SuatChieu getSuatChieu() {
        return suatChieu;
    }

    public Ghe getGhe() {
        return ghe;
    }

    public LocalDateTime getThoiGianDat() {
        return thoiGianDat;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public BigDecimal getGiaVe() {
        return giaVe;
    }

    public TrangThaiVe getTrangThai() {
        return trangThai;
    }

    // Kiểm tra trạng thái vé
    public boolean kiemTraVeDaDat() {
        return trangThai == TrangThaiVe.DA_DAT;
    }

    public boolean kiemTraVeDaHuy() {
        return trangThai == TrangThaiVe.DA_HUY;
    }

    // Hủy vé
    public void huyVe() {
        if (trangThai == TrangThaiVe.DA_HUY) 
            throw new IllegalStateException("Vé đã bị hủy trước đó!");       
        this.trangThai = TrangThaiVe.DA_HUY;
    }

    // Kiểm tra giá vé
    private static BigDecimal kiemTraGiaVe(BigDecimal giaVe) {
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        if (giaVe.compareTo(BigDecimal.ZERO) <= 0) 
            throw new IllegalArgumentException("Giá vé phải lớn hơn 0!");        
        return giaVe;
    }

    // So sánh vé theo mã vé
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (obj == null || getClass() != obj.getClass()) 
            return false; 
        VeXemPhim other = (VeXemPhim) obj;
        return maVe.equals(other.maVe);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maVe);
    }

    @Override
    public String toString() {
        return "VeXemPhim{" + "maVe='" + maVe + '\'' + ", thoiGianDat=" + thoiGianDat + ", giaVe=" + giaVe + ", trangThai=" + trangThai + '}';
    }
}