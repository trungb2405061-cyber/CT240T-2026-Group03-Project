package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn đơn đặt vé của khách hàng và danh sách vé thuộc đơn.
 *
 * Bất biến:
 * - Mã hóa đơn, ngày tạo và khách hàng được xác định khi khởi tạo.
 * - Danh sách vé được quản lý bên trong hóa đơn.
 * - Trạng thái hóa đơn không được null.
 */
public class HoaDon {
    private final String maHoaDon;
    private final LocalDateTime ngayTao;
    private final KhachHang khachHang;
    private final List<VeXemPhim> danhSachVe = new ArrayList<>();
    private TrangThaiHoaDon trangThai;
    
    /**
     * Khởi tạo hóa đơn với danh sách vé ban đầu rỗng.
     *
     * Tiền điều kiện:
     * - Mã hóa đơn hợp lệ; ngày tạo, khách hàng và trạng thái khác null.
     *
     * Hậu điều kiện:
     * - Hóa đơn được khởi tạo với trạng thái được cung cấp và chưa có vé.
     *
     * @param maHoaDon mã hóa đơn
     * @param ngayTao thời điểm tạo
     * @param khachHang khách hàng sở hữu
     * @param trangThai trạng thái ban đầu
     * @throws NullPointerException nếu tham số đối tượng bắt buộc là null
     * @throws IllegalArgumentException nếu mã hóa đơn không hợp lệ
     */
    public HoaDon(String maHoaDon, LocalDateTime ngayTao, KhachHang khachHang, TrangThaiHoaDon trangThai) {
        this.maHoaDon = ValidationUtils.kiemTraChuoiBatBuoc(maHoaDon, "Mã đơn đặt vé");
        this.ngayTao = Objects.requireNonNull(ngayTao, "Ngày tạo đơn không được null!");
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái đơn không được null!");
    }

    // Getters
    /**
     * Lấy mã hóa đơn.
     *
     * @return mã hóa đơn
     */
    public String getMaHoaDon() {
        return maHoaDon;
    }

    /**
     * Lấy ngày tạo hóa đơn.
     *
     * @return ngày tạo
     */
    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    /**
     * Lấy khách hàng sở hữu hóa đơn.
     *
     * @return khách hàng
     */
    public KhachHang getKhachHang() {
        return khachHang;
    }

    /**
     * Lấy trạng thái hóa đơn.
     *
     * @return trạng thái hiện tại
     */
    public TrangThaiHoaDon getTrangThai() {
        return trangThai;
    }

    /**
     * Lấy bản sao danh sách vé dưới dạng không cho phép chỉnh sửa danh sách.
     *
     * @return danh sách vé chỉ đọc
     */
    public List<VeXemPhim> getDanhSachVe() {
        return Collections.unmodifiableList(new ArrayList<>(danhSachVe));
    }

    // Số lượng vé trong đơn, bao gồm cả vé đã hủy
    /**
     * Đếm tất cả vé trong đơn, kể cả vé đã hủy.
     *
     * @return tổng số vé
     */
    public int getSoLuongVe() {
        return danhSachVe.size();
    }

    // Số lượng vé còn hiệu lực
    /**
     * Đếm số vé còn ở trạng thái đã đặt.
     *
     * @return số vé còn hiệu lực
     */
    public int getSoLuongVeConHieuLuc() {
        int soLuong = 0;
        for (VeXemPhim ve : danhSachVe) 
            if (ve.kiemTraVeDaDat()) 
                soLuong++;
        return soLuong;
    }

    // Thêm vé vào đơn
    /**
     * Thêm một vé hợp lệ vào hóa đơn.
     *
     * Tiền điều kiện:
     * - Vé khác null, thuộc đúng khách hàng, chưa hủy và chưa có trong đơn.
     *
     * Hậu điều kiện:
     * - Vé được thêm vào danh sách của hóa đơn.
     *
     * @param ve vé cần thêm
     * @throws NullPointerException nếu vé là null
     * @throws IllegalArgumentException nếu vé không đáp ứng điều kiện thêm
     */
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
    /**
     * Tính tổng giá của những vé chưa bị hủy.
     *
     * Hậu điều kiện:
     * - Không làm thay đổi danh sách vé.
     *
     * @return tổng tiền dưới dạng BigDecimal
     */
    public BigDecimal tinhTongTien() {
        BigDecimal tongTien = BigDecimal.ZERO;
        for (VeXemPhim ve : danhSachVe) 
            if (ve.kiemTraVeDaDat()) 
                tongTien = tongTien.add(ve.getGiaVe());          
        return tongTien;
    }

    /**
     * Lấy tổng tiền của các vé còn hiệu lực.
     *
     * @return tổng tiền
     */
    public BigDecimal getTongTien() {
        return tinhTongTien();
    }

    // Cập nhật trạng thái đơn
    /**
     * Thay đổi trạng thái hóa đơn.
     *
     * Tiền điều kiện:
     * - Trạng thái mới khác null.
     *
     * Hậu điều kiện:
     * - Trạng thái hóa đơn được cập nhật.
     *
     * @param trangThai trạng thái mới
     * @throws NullPointerException nếu trạng thái là null
     */
    public void capNhatTrangThai(TrangThaiHoaDon trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái đơn không được null!");
    }

    // So sánh đơn đặt vé theo mã đơn
    @Override
    /**
     * So sánh hai đối tượng theo mã định danh.
     *
     * @param obj đối tượng cần so sánh
     * @return true nếu cùng loại và có cùng mã định danh
     */
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;      
        if (obj == null || getClass() != obj.getClass()) 
            return false;
        HoaDon other = (HoaDon) obj;
        return maHoaDon.equals(other.maHoaDon);
    }

    @Override
    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    public int hashCode() {
        return Objects.hash(maHoaDon);
    }

    @Override
    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    public String toString() {
        return "HoaDon{" + "maHoaDon='" + maHoaDon + '\'' + ", ngayTao=" + ngayTao + ", soLuongVe=" + getSoLuongVe() + ", tongTien=" + tinhTongTien() + ", trangThai=" + trangThai + '}';
    }
}