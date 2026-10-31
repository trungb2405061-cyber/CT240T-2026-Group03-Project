package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một suất chiếu của một phim tại một phòng chiếu.
 *
 * Bất biến:
 * - Mã suất chiếu được xác định khi khởi tạo và không thay đổi.
 * - Mã suất chiếu không rỗng.
 * - Thời gian bắt đầu và thời gian kết thúc khác null; thời gian kết thúc sau thời gian bắt đầu.
 * - Giá vé cơ bản khác null và lớn hơn 0.
 * - Phòng chiếu, trạng thái và phim luôn khác null.
 */
public class SuatChieu {
    private final String maSuatChieu;
    private LocalDateTime thoiGianBatDau;
    private LocalDateTime thoiGianKetThuc;
    private BigDecimal giaVeCoBan;
    private PhongChieu phongChieu;
    private TrangThaiSuatChieu trangThai;
    private Phim phim;

    /**
     * Khởi tạo một suất chiếu mới.
     *
     * Tiền điều kiện:
     * - Mã suất chiếu là chuỗi bắt buộc, không null và không chỉ chứa khoảng trắng.
     * - Thời gian bắt đầu và thời gian kết thúc khác null; thời gian kết thúc sau thời gian bắt đầu.
     * - Giá vé cơ bản khác null và lớn hơn 0.
     * - Phòng chiếu, trạng thái và phim khác null.
     *
     * Hậu điều kiện:
     * - Suất chiếu được tạo với đầy đủ thông tin đã kiểm tra.
     * - Mã suất chiếu được lưu sau khi loại bỏ khoảng trắng ở hai đầu.
     * - Phương thức không kiểm tra trạng thái phòng chiếu hay xung đột lịch chiếu; các quy tắc này do tầng dịch vụ xử lý.
     *
     * @param maSuatChieu mã suất chiếu
     * @param thoiGianBatDau thời điểm bắt đầu chiếu
     * @param thoiGianKetThuc thời điểm kết thúc chiếu
     * @param giaVeCoBan giá vé cơ bản
     * @param phongChieu phòng chiếu của suất chiếu
     * @param trangThai trạng thái suất chiếu
     * @param phim phim được chiếu
     * @throws NullPointerException nếu một tham số đối tượng bắt buộc là null
     * @throws IllegalArgumentException nếu mã rỗng, khoảng thời gian không hợp lệ hoặc giá vé không dương
     */
    public SuatChieu(String maSuatChieu, LocalDateTime thoiGianBatDau, LocalDateTime thoiGianKetThuc, BigDecimal giaVeCoBan, PhongChieu phongChieu, TrangThaiSuatChieu trangThai, Phim phim) {
        this.maSuatChieu = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        kiemTraKhoangThoiGian(thoiGianBatDau, thoiGianKetThuc);
        this.thoiGianBatDau = thoiGianBatDau;
        this.thoiGianKetThuc = thoiGianKetThuc;
        this.giaVeCoBan = kiemTraGiaVe(giaVeCoBan);
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái không được null!");
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
    }

    // Getters
    /**
     * Lấy mã suất chiếu.
     *
     * @return mã suất chiếu
     */
    public String getMaSuatChieu() {
        return maSuatChieu;
    }

    /**
     * Lấy thời điểm bắt đầu chiếu.
     *
     * @return thời gian bắt đầu
     */
    public LocalDateTime getThoiGianBatDau() {
        return thoiGianBatDau;
    }

    /**
     * Lấy thời điểm kết thúc chiếu.
     *
     * @return thời gian kết thúc
     */
    public LocalDateTime getThoiGianKetThuc() {
        return thoiGianKetThuc;
    }

    /**
     * Lấy giá vé cơ bản của suất chiếu.
     *
     * @return giá vé cơ bản, lớn hơn 0
     */
    public BigDecimal getGiaVe() {
        return giaVeCoBan;
    }

    /**
     * Lấy phòng chiếu của suất chiếu.
     *
     * @return phòng chiếu
     */
    public PhongChieu getPhongChieu() {
        return phongChieu;
    }

    /**
     * Lấy trạng thái suất chiếu hiện tại.
     *
     * @return trạng thái suất chiếu
     */
    public TrangThaiSuatChieu getTrangThai() {
        return trangThai;
    }

    /**
     * Lấy phim được chiếu trong suất chiếu.
     *
     * @return phim
     */
    public Phim getPhim() {
        return phim;
    }

    // Cập nhật thời gian
    /**
     * Cập nhật thời gian bắt đầu và kết thúc của suất chiếu.
     *
     * Tiền điều kiện:
     * - Thời gian bắt đầu và thời gian kết thúc khác null.
     * - Thời gian kết thúc sau thời gian bắt đầu.
     *
     * Hậu điều kiện:
     * - Cả hai mốc thời gian được cập nhật cùng lúc nếu hợp lệ.
     * - Nếu không hợp lệ, thời gian hiện tại không bị thay đổi.
     *
     * @param thoiGianBatDau thời gian bắt đầu mới
     * @param thoiGianKetThuc thời gian kết thúc mới
     * @throws NullPointerException nếu một trong hai mốc thời gian là null
     * @throws IllegalArgumentException nếu thời gian kết thúc không sau thời gian bắt đầu
     */
    public void capNhatThoiGian(LocalDateTime thoiGianBatDau, LocalDateTime thoiGianKetThuc) {
        kiemTraKhoangThoiGian(thoiGianBatDau, thoiGianKetThuc);
        this.thoiGianBatDau = thoiGianBatDau;
        this.thoiGianKetThuc = thoiGianKetThuc;
    }

    // Cập nhật giá vé cơ bản
    /**
     * Cập nhật giá vé cơ bản của suất chiếu.
     *
     * Tiền điều kiện:
     * - Giá vé mới khác null và lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Giá vé cơ bản được thay bằng giá trị hợp lệ.
     *
     * @param giaVeCoBan giá vé cơ bản mới
     * @throws NullPointerException nếu giaVeCoBan là null
     * @throws IllegalArgumentException nếu giaVeCoBan không lớn hơn 0
     */
    public void capNhatGiaVeCoBan(BigDecimal giaVeCoBan) {
        this.giaVeCoBan = kiemTraGiaVe(giaVeCoBan);
    }

    // Cập nhật phòng chiếu
    /**
     * Cập nhật phòng chiếu của suất chiếu.
     *
     * Tiền điều kiện:
     * - Phòng chiếu mới khác null.
     *
     * Hậu điều kiện:
     * - Phòng chiếu được thay bằng giá trị mới.
     * - Phương thức không kiểm tra trạng thái phòng chiếu hay xung đột lịch chiếu.
     *
     * @param phongChieu phòng chiếu mới
     * @throws NullPointerException nếu phongChieu là null
     */
    public void capNhatPhongChieu(PhongChieu phongChieu) {
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
    }

    // Cập nhật trạng thái
    /**
     * Cập nhật trạng thái suất chiếu.
     *
     * Tiền điều kiện:
     * - Trạng thái mới khác null.
     *
     * Hậu điều kiện:
     * - Trạng thái suất chiếu được thay bằng giá trị mới.
     *
     * @param trangThai trạng thái mới
     * @throws NullPointerException nếu trangThai là null
     */
    public void capNhatTrangThai(TrangThaiSuatChieu trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái không được null!");
    }

    // Cập nhật phim
    /**
     * Cập nhật phim được chiếu.
     *
     * Tiền điều kiện:
     * - Phim mới khác null.
     *
     * Hậu điều kiện:
     * - Phim của suất chiếu được thay bằng giá trị mới.
     *
     * @param phim phim mới
     * @throws NullPointerException nếu phim là null
     */
    public void capNhatPhim(Phim phim) {
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
    }

    // Kiểm tra thời gian
    /**
     * Kiểm tra khoảng thời gian chiếu có hợp lệ hay không.
     *
     * Tiền điều kiện:
     * - Thời gian bắt đầu và thời gian kết thúc khác null.
     * - Thời gian kết thúc sau thời gian bắt đầu.
     *
     * Hậu điều kiện:
     * - Phương thức kết thúc bình thường nếu khoảng thời gian hợp lệ.
     *
     * @param batDau thời gian bắt đầu cần kiểm tra
     * @param ketThuc thời gian kết thúc cần kiểm tra
     * @throws NullPointerException nếu batDau hoặc ketThuc là null
     * @throws IllegalArgumentException nếu ketThuc không sau batDau
     */
    private static void kiemTraKhoangThoiGian(LocalDateTime batDau, LocalDateTime ketThuc) {
        Objects.requireNonNull(batDau, "Thời gian bắt đầu không được null!");
        Objects.requireNonNull(ketThuc, "Thời gian kết thúc không được null!");
        if (!ketThuc.isAfter(batDau)) 
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu!");
    }

    // Kiểm tra giá vé cơ bản
    /**
     * Kiểm tra giá vé cơ bản có lớn hơn 0 hay không.
     *
     * Tiền điều kiện:
     * - Giá vé khác null và lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Trả về giá vé nếu hợp lệ.
     *
     * @param giaVe giá vé cần kiểm tra
     * @return giá vé hợp lệ
     * @throws NullPointerException nếu giaVe là null
     * @throws IllegalArgumentException nếu giaVe không lớn hơn 0
     */
    private static BigDecimal kiemTraGiaVe(BigDecimal giaVe) {
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        if (giaVe.compareTo(BigDecimal.ZERO) <= 0) 
            throw new IllegalArgumentException("Giá vé phải lớn hơn 0!");
        return giaVe;
    }

    // So sánh suất chiếu theo mã chiếu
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
        SuatChieu other = (SuatChieu) obj;
        return maSuatChieu.equals(other.maSuatChieu);
    }

    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    @Override
    public int hashCode() {
        return Objects.hash(maSuatChieu);
    }

    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    @Override
    public String toString() {
        return "SuatChieu{" + "maSuatChieu='" + maSuatChieu + '\'' + ", thoiGianBatDau=" + thoiGianBatDau + ", thoiGianKetThuc=" + thoiGianKetThuc + ", giaVeCoBan=" + giaVeCoBan + ", trangThai=" + trangThai + '}';
    }
}