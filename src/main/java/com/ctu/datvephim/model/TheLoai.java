package com.ctu.datvephim.model;

import java.util.Objects;
import com.ctu.datvephim.util.ValidationUtils;

public class TheLoai {
    private final String maTheLoai;
    private String tenTheLoai;
    private String moTa;

    public TheLoai(String maTheLoai, String tenTheLoai,String moTa) {
    		this.maTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(maTheLoai, "Ma the loai");
    		this.tenTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(tenTheLoai, "Ten the loai");
    		this.moTa = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
    }
    
    // Getters
    public String getMaTheLoai() {
        return maTheLoai;
    }

    public String getTenTheLoai() {
        return tenTheLoai;
    }

    public String getMoTa() {
        return moTa;
    }

    // Setters
    public void setTenTheLoai(String tenMoi) {
        this.tenTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(tenMoi, "Ten the loai");
    }

    public void setMoTa(String moTa) {
    		this.moTa = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
    }

    public void capNhatThongTin(String tenTheLoai,String moTa) {
        String tenMoi = ValidationUtils.kiemTraChuoiBatBuoc(tenTheLoai, "Ten the loai");
        String moTaMoi = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
        this.tenTheLoai = tenMoi;
        this.moTa = moTaMoi;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (!(obj instanceof TheLoai)) 
            return false;
        TheLoai other = (TheLoai) obj;
        return maTheLoai.equals(other.maTheLoai);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maTheLoai);
    }

    @Override
    public String toString() {
        return "TheLoai{" + "maTheLoai='" + maTheLoai + '\'' + ", tenTheLoai='" + tenTheLoai + '\'' + ", moTa='" + moTa + '\'' + '}';
    }
}