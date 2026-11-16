package com.ctu.datvephim.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một phòng chiếu phim và danh sách ghế thuộc phòng đó.
 *
 * Bất biến:
 * - Mã phòng chiếu được xác định khi khởi tạo và không thay đổi.
 * - Mã phòng chiếu và tên phòng chiếu không rỗng.
 * - Trạng thái phòng chiếu luôn khác null.
 * - Mọi ghế trong danh sách đều thuộc phòng chiếu này và không có hai ghế trùng mã ghế.
 */
public class PhongChieu {
    private final String maPhongChieu;
    private String tenPhongChieu;
    private TrangThaiPhongChieu trangThai;
    private final List<Ghe> danhSachGhe = new ArrayList<>();

    /**
     * Khởi tạo một phòng chiếu mới với danh sách ghế rỗng.
     *
     * Tiền điều kiện:
     * - Mã phòng chiếu và tên phòng chiếu là chuỗi bắt buộc, không null và không chỉ chứa khoảng trắng.
     * - Trạng thái phòng chiếu khác null.
     *
     * Hậu điều kiện:
     * - Mã và tên phòng chiếu được lưu sau khi loại bỏ khoảng trắng ở hai đầu.
     * - Danh sách ghế của phòng chiếu rỗng.
     * - Tham số loaiPhongChieu hiện chưa được sử dụng để lưu thông tin.
     *
     * @param maPhongChieu mã phòng chiếu
     * @param tenPhongChieu tên phòng chiếu
     * @param trangThai trạng thái ban đầu của phòng chiếu
     * @throws NullPointerException nếu trangThai là null
     * @throws IllegalArgumentException nếu mã hoặc tên phòng chiếu rỗng
     */
    public PhongChieu(String maPhongChieu, String tenPhongChieu, TrangThaiPhongChieu trangThai) {
        this.maPhongChieu = ValidationUtils.kiemTraChuoiBatBuoc(maPhongChieu, "Mã phòng chiếu");
        this.tenPhongChieu = ValidationUtils.kiemTraChuoiBatBuoc(tenPhongChieu, "Tên phòng chiếu");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái phòng chiếu không được null!");
    }

    // Getters
    /**
     * Lấy mã phòng chiếu.
     *
     * @return mã phòng chiếu
     */
    public String getMaPhongChieu() {
        return maPhongChieu;
    }

    /**
     * Lấy tên phòng chiếu.
     *
     * @return tên phòng chiếu
     */
    public String getTenPhongChieu() {
        return tenPhongChieu;
    }

    /**
     * Lấy trạng thái phòng chiếu hiện tại.
     *
     * @return trạng thái phòng chiếu
     */
    public TrangThaiPhongChieu getTrangThai() {
        return trangThai;
    }

    /**
     * Lấy danh sách ghế của phòng chiếu.
     *
     * Hậu điều kiện:
     * - Trả về bản sao không thể sửa đổi; thay đổi danh sách trả về không ảnh hưởng đến phòng chiếu.
     *
     * @return danh sách ghế chỉ đọc
     */
    public List<Ghe> getDanhSachGhe() {
        return Collections.unmodifiableList(new ArrayList<>(danhSachGhe));
    }

    /**
     * Lấy số lượng ghế hiện có trong phòng chiếu.
     *
     * @return số lượng ghế
     */
    public int getSoLuongGhe() {
        return danhSachGhe.size();
    }

    // Kiểm tra trạng thái sử dụng
    /**
     * Kiểm tra phòng chiếu có đang hoạt động hay không.
     *
     * @return true nếu trạng thái là HOAT_DONG, ngược lại false
     */
    public boolean kiemTraPhongHoatDong() {
        return trangThai == TrangThaiPhongChieu.HOAT_DONG;
    }

    // Cập nhật tên phòng chiếu
    /**
     * Cập nhật tên phòng chiếu.
     *
     * Tiền điều kiện:
     * - Tên phòng chiếu mới không null và không chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Tên phòng chiếu được thay bằng giá trị mới đã loại bỏ khoảng trắng ở hai đầu.
     *
     * @param tenPhongChieu tên phòng chiếu mới
     * @throws IllegalArgumentException nếu tenPhongChieu là null hoặc rỗng
     */
    public void capNhatThongTin(String tenPhongChieu) {
        String tenMoi = ValidationUtils.kiemTraChuoiBatBuoc(tenPhongChieu, "Tên phòng chiếu");
        this.tenPhongChieu = tenMoi;
    }

    // Cập nhật trạng thái
    /**
     * Cập nhật trạng thái phòng chiếu.
     *
     * Tiền điều kiện:
     * - Trạng thái mới khác null.
     *
     * Hậu điều kiện:
     * - Trạng thái phòng chiếu được thay bằng giá trị mới.
     *
     * @param trangThai trạng thái mới
     * @throws NullPointerException nếu trangThai là null
     */
    public void capNhatTrangThai(TrangThaiPhongChieu trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái phòng chiếu không được null!");
    }

    // Thêm ghế vào phòng
    /**
     * Thêm một ghế vào phòng chiếu.
     *
     * Tiền điều kiện:
     * - Ghế khác null.
     * - Ghế thuộc phòng chiếu này (cùng mã phòng chiếu).
     * - Mã ghế chưa tồn tại trong danh sách ghế của phòng chiếu.
     *
     * Hậu điều kiện:
     * - Ghế được thêm vào cuối danh sách ghế.
     * - Số lượng ghế của phòng chiếu tăng thêm 1.
     *
     * @param ghe ghế cần thêm
     * @throws NullPointerException nếu ghe là null
     * @throws IllegalArgumentException nếu ghế không thuộc phòng chiếu này hoặc mã ghế đã tồn tại
     */
    public void themGhe(Ghe ghe) {
        Objects.requireNonNull(ghe, "Ghế không được null!");
        if (!this.equals(ghe.getPhongChieu())) 
            throw new IllegalArgumentException("Ghế không thuộc phòng chiếu này!");        
        boolean daTonTai = danhSachGhe.stream().anyMatch(gheHienTai -> gheHienTai.getMaGhe().equals(ghe.getMaGhe()));
        if (daTonTai) 
            throw new IllegalArgumentException("Mã ghế đã tồn tại trong phòng chiếu này!");
        danhSachGhe.add(ghe);
    }
 // Xóa ghế khỏi phòng
    /**
     * Xóa một ghế khỏi phòng chiếu theo mã ghế.
     *
     * Tiền điều kiện:
     * - Mã ghế không null và không chỉ chứa khoảng trắng.
     * - Mã ghế đang tồn tại trong danh sách ghế của phòng chiếu.
     *
     * Hậu điều kiện:
     * - Ghế được loại khỏi danh sách ghế; số lượng ghế của phòng chiếu giảm đi 1.
     * - Phương thức không kiểm tra vé hoặc suất chiếu liên quan; các ràng buộc này do tầng dịch vụ xử lý.
     *
     * @param maGhe mã ghế cần xóa
     * @throws IllegalArgumentException nếu mã ghế rỗng hoặc không tồn tại trong phòng chiếu
     */
    public void xoaGhe(String maGhe) {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        boolean daXoa = danhSachGhe.removeIf(gheHienTai -> gheHienTai.getMaGhe().equals(maHopLe));
        if (!daXoa)
            throw new IllegalArgumentException("Không tìm thấy ghế " + maHopLe + " trong phòng chiếu này!");
    }
    // So sánh phòng chiếu theo mã
    /**
     * So sánh hai đối tượng theo mã định danh.
     *
     * @param obj đối tượng cần so sánh
     * @return true nếu cùng loại và có cùng mã định danh
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (obj == null || getClass() != obj.getClass()) 
            return false;       
        PhongChieu other = (PhongChieu) obj;
        return maPhongChieu.equals(other.maPhongChieu);
    }

    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    @Override
    public int hashCode() {
        return Objects.hash(maPhongChieu);
    }

    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    @Override
    public String toString() {
        return "PhongChieu{" + "maPhongChieu='" + maPhongChieu + '\'' + ", tenPhongChieu='" + tenPhongChieu + '\'' + ", trangThai=" + trangThai + ", soLuongGhe=" + getSoLuongGhe() + '}';
    }
}