package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một ghế trong phòng chiếu.
 *
 * Bất biến:
 * - Mã ghế, số ghế và phòng chiếu được xác định khi khởi tạo và không thay đổi.
 * - Mã ghế và số ghế không rỗng.
 * - Loại ghế và phòng chiếu luôn khác null.
 * - Phụ phí khác null và không nhỏ hơn 0.
 */
public class Ghe {
    private final String maGhe;
    private final String soGhe;
    private final PhongChieu phongChieu;
    private LoaiGhe loaiGhe;
    private BigDecimal phuPhi;

    /**
     * Khởi tạo một ghế mới.
     *
     * Tiền điều kiện:
     * - Mã ghế và số ghế là chuỗi bắt buộc, không null và không chỉ chứa khoảng trắng.
     * - Loại ghế và phòng chiếu khác null.
     * - Phụ phí khác null và không nhỏ hơn 0.
     *
     * Hậu điều kiện:
     * - Mã ghế và số ghế được lưu sau khi loại bỏ khoảng trắng ở hai đầu.
     * - Ghế chưa được thêm vào danh sách ghế của phòng chiếu; việc này do {@link PhongChieu#themGhe(Ghe)} thực hiện.
     *
     * @param maGhe mã ghế
     * @param soGhe số ghế hiển thị cho khách hàng
     * @param loaiGhe loại ghế
     * @param phongChieu phòng chiếu chứa ghế
     * @param phuPhi phụ phí của ghế
     * @throws NullPointerException nếu loaiGhe, phongChieu hoặc phuPhi là null
     * @throws IllegalArgumentException nếu mã ghế, số ghế rỗng hoặc phụ phí nhỏ hơn 0
     */
    public Ghe(String maGhe, String soGhe, LoaiGhe loaiGhe, PhongChieu phongChieu, BigDecimal phuPhi) {
        this.maGhe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        this.soGhe = ValidationUtils.kiemTraChuoiBatBuoc(soGhe, "Số ghế");
        this.loaiGhe = Objects.requireNonNull(loaiGhe, "Loại ghế không được null!");
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
        this.phuPhi = kiemTraPhuPhi(phuPhi);
    }

    // Getters
    /**
     * Lấy mã ghế.
     *
     * @return mã ghế
     */
    public String getMaGhe() {
        return maGhe;
    }

    /**
     * Lấy số ghế.
     *
     * @return số ghế
     */
    public String getSoGhe() {
        return soGhe;
    }

    /**
     * Lấy loại ghế hiện tại.
     *
     * @return loại ghế
     */
    public LoaiGhe getLoaiGhe() {
        return loaiGhe;
    }

    /**
     * Lấy phòng chiếu chứa ghế.
     *
     * @return phòng chiếu
     */
    public PhongChieu getPhongChieu() {
        return phongChieu;
    }

    /**
     * Lấy phụ phí hiện tại của ghế.
     *
     * @return phụ phí, không nhỏ hơn 0
     */
    public BigDecimal getPhuPhi() {
        return phuPhi;
    }

    // Cập nhật loại ghế
    /**
     * Cập nhật loại ghế.
     *
     * Tiền điều kiện:
     * - Loại ghế mới khác null.
     *
     * Hậu điều kiện:
     * - Loại ghế được thay bằng giá trị mới.
     *
     * @param loaiMoi loại ghế mới
     * @throws NullPointerException nếu loaiMoi là null
     */
    public void capNhatLoaiGhe(LoaiGhe loaiMoi) {
        this.loaiGhe = Objects.requireNonNull(loaiMoi, "Loại ghế không được null!");
    }

    // Cập nhật phụ phí
    /**
     * Cập nhật phụ phí của ghế.
     *
     * Tiền điều kiện:
     * - Phụ phí mới khác null và không nhỏ hơn 0.
     *
     * Hậu điều kiện:
     * - Phụ phí được thay bằng giá trị hợp lệ.
     *
     * @param phuPhi phụ phí mới
     * @throws NullPointerException nếu phuPhi là null
     * @throws IllegalArgumentException nếu phuPhi nhỏ hơn 0
     */
    public void capNhatPhuPhi(BigDecimal phuPhi) {
        this.phuPhi = kiemTraPhuPhi(phuPhi);
    }

    // Kiểm tra phụ phí
    /**
     * Kiểm tra phụ phí có hợp lệ hay không.
     *
     * Tiền điều kiện:
     * - Phụ phí khác null và không nhỏ hơn 0.
     *
     * Hậu điều kiện:
     * - Trả về phụ phí nếu hợp lệ.
     *
     * @param phuPhi phụ phí cần kiểm tra
     * @return phụ phí hợp lệ
     * @throws NullPointerException nếu phuPhi là null
     * @throws IllegalArgumentException nếu phuPhi nhỏ hơn 0
     */
    private static BigDecimal kiemTraPhuPhi(BigDecimal phuPhi) {
        Objects.requireNonNull(phuPhi, "Phụ phí không được null!");
        if (phuPhi.compareTo(BigDecimal.ZERO) < 0) 
            throw new IllegalArgumentException("Phụ phí không được nhỏ hơn 0!");
        return phuPhi;
    }

    // So sánh ghế theo mã ghế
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
        Ghe other = (Ghe) obj;
        return maGhe.equals(other.maGhe);
    }

    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    @Override
    public int hashCode() {
        return Objects.hash(maGhe);
    }

    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    @Override
    public String toString() {
        return "Ghe{" + "maGhe='" + maGhe + '\'' + ", soGhe='" + soGhe + '\'' + ", loaiGhe=" + loaiGhe + ", phuPhi=" + phuPhi + '}';
    }
}