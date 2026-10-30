package com.ctu.datvephim.model;

import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn đánh giá của một khách hàng đối với một phim.
 *
 * Bất biến:
 * - Mã đánh giá, khách hàng, phim và ngày đánh giá được xác định khi khởi tạo.
 * - Điểm đánh giá luôn nằm trong khoảng từ 1 đến 5.
 */
public class DanhGiaPhim {
    private final String maDanhGia;
    private final KhachHang khachHang;
    private final Phim phim;
    private final LocalDateTime ngayDanhGia;
    private int diem;
    private String noiDung;

    /**
     * Khởi tạo một đánh giá phim.
     *
     * Tiền điều kiện:
     * - Mã đánh giá là chuỗi bắt buộc; khách hàng, phim và ngày đánh giá khác null.
     * - Điểm đánh giá từ 1 đến 5.
     *
     * Hậu điều kiện:
     * - Lưu thông tin đánh giá và chuẩn hóa nội dung nhận xét.
     *
     * @param maDanhGia mã đánh giá
     * @param khachHang khách hàng đánh giá
     * @param phim phim được đánh giá
     * @param diem điểm từ 1 đến 5
     * @param noiDung nội dung nhận xét
     * @param ngayDanhGia thời điểm đánh giá
     * @throws NullPointerException nếu đối tượng bắt buộc là null
     * @throws IllegalArgumentException nếu mã hoặc điểm không hợp lệ
     */
    public DanhGiaPhim(String maDanhGia, KhachHang khachHang, Phim phim, int diem, String noiDung, LocalDateTime ngayDanhGia) {
        this.maDanhGia = ValidationUtils.kiemTraChuoiBatBuoc(maDanhGia, "Mã đánh giá");
        this.khachHang = Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
        this.diem = kiemTraDiem(diem);
        this.noiDung = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
        this.ngayDanhGia = Objects.requireNonNull(ngayDanhGia, "Ngày đánh giá không được null!");
    }

    // Getters
    /**
     * Lấy mã đánh giá.
     *
     * @return mã đánh giá
     */
    public String getMaDanhGia() {
        return maDanhGia;
    }

    /**
     * Lấy khách hàng đã đánh giá.
     *
     * @return khách hàng
     */
    public KhachHang getKhachHang() {
        return khachHang;
    }

    /**
     * Lấy phim được đánh giá.
     *
     * @return phim
     */
    public Phim getPhim() {
        return phim;
    }

    /**
     * Lấy điểm đánh giá hiện tại.
     *
     * @return điểm từ 1 đến 5
     */
    public int getDiem() {
        return diem;
    }

    /**
     * Lấy nội dung nhận xét.
     *
     * @return nội dung đã chuẩn hóa
     */
    public String getNoiDung() {
        return noiDung;
    }

    /**
     * Lấy thời điểm đánh giá.
     *
     * @return thời điểm đánh giá
     */
    public LocalDateTime getNgayDanhGia() {
        return ngayDanhGia;
    }

    // Cập nhật điểm đánh giá
    /**
     * Cập nhật điểm đánh giá.
     *
     * Tiền điều kiện:
     * - Điểm mới từ 1 đến 5.
     *
     * Hậu điều kiện:
     * - Điểm đánh giá được thay bằng giá trị hợp lệ.
     *
     * @param diem điểm mới
     * @throws IllegalArgumentException nếu điểm ngoài khoảng từ 1 đến 5
     */
    public void capNhatDiem(int diem) {
        this.diem = kiemTraDiem(diem);
    }

    // Cập nhật nội dung đánh giá
    /**
     * Cập nhật nội dung nhận xét.
     *
     * Hậu điều kiện:
     * - Nội dung được chuẩn hóa và lưu lại.
     *
     * @param noiDung nội dung mới
     */
    public void capNhatNoiDung(String noiDung) {
        this.noiDung = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
    }

    // Cập nhật cả điểm và nội dung
    /**
     * Cập nhật đồng thời điểm và nội dung nhận xét.
     *
     * Tiền điều kiện:
     * - Điểm mới từ 1 đến 5.
     *
     * Hậu điều kiện:
     * - Điểm và nội dung đều được cập nhật sau khi dữ liệu được kiểm tra.
     *
     * @param diem điểm mới
     * @param noiDung nội dung mới
     * @throws IllegalArgumentException nếu điểm không hợp lệ
     */
    public void capNhatDanhGia(int diem, String noiDung) {
        int diemMoi = kiemTraDiem(diem);
        String noiDungMoi = ValidationUtils.chuanHoaChuoiTuyChon(noiDung);
        this.diem = diemMoi;
        this.noiDung = noiDungMoi;
    }

    // Kiểm tra điểm đánh giá từ 1 đến 5
    /**
     * Kiểm tra điểm có thuộc khoảng hợp lệ hay không.
     *
     * Tiền điều kiện:
     * - Điểm phải từ 1 đến 5.
     *
     * Hậu điều kiện:
     * - Trả lại điểm nếu hợp lệ.
     *
     * @param diem điểm cần kiểm tra
     * @return điểm hợp lệ
     * @throws IllegalArgumentException nếu điểm ngoài khoảng từ 1 đến 5
     */
    private static int kiemTraDiem(int diem) {
        if (diem < 1 || diem > 5) 
            throw new IllegalArgumentException("Điểm đánh giá phải nằm trong khoảng từ 1 đến 5!");      
        return diem;
    }

    // So sánh đánh giá theo mã đánh giá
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
        DanhGiaPhim other = (DanhGiaPhim) obj;
        return maDanhGia.equals(other.maDanhGia);
    }

    @Override
    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    public int hashCode() {
        return Objects.hash(maDanhGia);
    }

    @Override
    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    public String toString() {
        return "DanhGiaPhim{" + "maDanhGia='" + maDanhGia + '\'' + ", diem=" + diem + ", noiDung='" + noiDung + '\'' + ", ngayDanhGia=" + ngayDanhGia + '}';
    }
}