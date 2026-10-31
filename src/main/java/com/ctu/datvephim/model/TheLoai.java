package com.ctu.datvephim.model;

import java.util.Objects;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một thể loại phim.
 *
 * Bất biến:
 * - Mã thể loại được xác định khi khởi tạo và không thay đổi.
 * - Mã thể loại và tên thể loại không rỗng.
 * - Mô tả luôn khác null; nếu không có mô tả thì là chuỗi rỗng.
 */
public class TheLoai {
    private final String maTheLoai;
    private String tenTheLoai;
    private String moTa;

    /**
     * Khởi tạo một thể loại phim mới.
     *
     * Tiền điều kiện:
     * - Mã thể loại và tên thể loại là chuỗi bắt buộc, không null và không chỉ chứa khoảng trắng.
     * - Mô tả có thể là null.
     *
     * Hậu điều kiện:
     * - Mã thể loại và tên thể loại được lưu sau khi loại bỏ khoảng trắng ở hai đầu.
     * - Mô tả được chuẩn hóa; nếu là null thì được lưu là chuỗi rỗng.
     *
     * @param maTheLoai mã thể loại
     * @param tenTheLoai tên thể loại
     * @param moTa mô tả thể loại, có thể là null
     * @throws IllegalArgumentException nếu mã hoặc tên thể loại là null hoặc rỗng
     */
    public TheLoai(String maTheLoai, String tenTheLoai,String moTa) {
    		this.maTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(maTheLoai, "Ma the loai");
    		this.tenTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(tenTheLoai, "Ten the loai");
    		this.moTa = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
    }
    
    // Getters
    /**
     * Lấy mã thể loại.
     *
     * @return mã thể loại
     */
    public String getMaTheLoai() {
        return maTheLoai;
    }

    /**
     * Lấy tên thể loại.
     *
     * @return tên thể loại
     */
    public String getTenTheLoai() {
        return tenTheLoai;
    }

    /**
     * Lấy mô tả thể loại.
     *
     * @return mô tả đã chuẩn hóa, là chuỗi rỗng nếu không có mô tả
     */
    public String getMoTa() {
        return moTa;
    }

    // Setters
    /**
     * Cập nhật tên thể loại.
     *
     * Tiền điều kiện:
     * - Tên mới không null và không chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Tên thể loại được thay bằng giá trị mới đã loại bỏ khoảng trắng ở hai đầu.
     *
     * @param tenMoi tên thể loại mới
     * @throws IllegalArgumentException nếu tenMoi là null hoặc rỗng
     */
    public void setTenTheLoai(String tenMoi) {
        this.tenTheLoai = ValidationUtils.kiemTraChuoiBatBuoc(tenMoi, "Ten the loai");
    }

    /**
     * Cập nhật mô tả thể loại.
     *
     * Hậu điều kiện:
     * - Mô tả được chuẩn hóa và lưu lại; nếu moTa là null thì mô tả là chuỗi rỗng.
     *
     * @param moTa mô tả mới, có thể là null
     */
    public void setMoTa(String moTa) {
    		this.moTa = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
    }

    // Cập nhật tên và mô tả
    /**
     * Cập nhật đồng thời tên và mô tả thể loại.
     *
     * Tiền điều kiện:
     * - Tên mới không null và không chỉ chứa khoảng trắng.
     * - Mô tả mới có thể là null.
     *
     * Hậu điều kiện:
     * - Tên và mô tả đều được cập nhật sau khi dữ liệu được kiểm tra.
     * - Nếu tên không hợp lệ, thông tin hiện tại không bị thay đổi.
     *
     * @param tenTheLoai tên thể loại mới
     * @param moTa mô tả mới, có thể là null
     * @throws IllegalArgumentException nếu tenTheLoai là null hoặc rỗng
     */
    public void capNhatThongTin(String tenTheLoai,String moTa) {
        String tenMoi = ValidationUtils.kiemTraChuoiBatBuoc(tenTheLoai, "Ten the loai");
        String moTaMoi = ValidationUtils.chuanHoaChuoiTuyChon(moTa);
        this.tenTheLoai = tenMoi;
        this.moTa = moTaMoi;
    }

    // So sánh thể loại theo mã thể loại
    /**
     * So sánh hai đối tượng theo mã định danh.
     *
     * @param obj đối tượng cần so sánh
     * @return true nếu là thể loại và có cùng mã định danh
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (!(obj instanceof TheLoai)) 
            return false;
        TheLoai other = (TheLoai) obj;
        return maTheLoai.equals(other.maTheLoai);
    }

    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    @Override
    public int hashCode() {
        return Objects.hash(maTheLoai);
    }

    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    @Override
    public String toString() {
        return "TheLoai{" + "maTheLoai='" + maTheLoai + '\'' + ", tenTheLoai='" + tenTheLoai + '\'' + ", moTa='" + moTa + '\'' + '}';
    }
}