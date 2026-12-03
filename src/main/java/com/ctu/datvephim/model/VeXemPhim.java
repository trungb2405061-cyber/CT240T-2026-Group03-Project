package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

/**
 * Biểu diễn một vé xem phim gắn với suất chiếu, ghế và khách hàng.
 *
 * Bất biến:
 * - Mã vé, suất chiếu, ghế, thời gian đặt, khách hàng và giá vé được xác định khi khởi tạo.
 * - Giá vé lớn hơn 0.
 * - Trạng thái vé là đã đặt hoặc đã hủy.
 */
public class VeXemPhim {
    private final String maVe;
    private final SuatChieu suatChieu;
    private final Ghe ghe;
    private final LocalDateTime thoiGianDat;
    private final KhachHang khachHang;
    private final BigDecimal giaVe;
    private TrangThaiVe trangThai;

    /**
     * Khởi tạo vé mới với trạng thái đã đặt.
     *
     * Tiền điều kiện:
     * - Mã vé hợp lệ; các đối tượng bắt buộc khác null.
     * - Ghế thuộc phòng của suất chiếu và giá vé lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Vé được tạo với trạng thái DA_DAT.
     *
     * @param maVe mã vé
     * @param suatChieu suất chiếu
     * @param ghe ghế được đặt
     * @param thoiGianDat thời điểm đặt
     * @param khachHang khách hàng
     * @param giaVe giá vé
     * @throws NullPointerException nếu tham số bắt buộc là null
     * @throws IllegalArgumentException nếu mã, ghế hoặc giá vé không hợp lệ
     */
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
    /**
     * Lấy mã vé.
     *
     * @return mã vé
     */
    public String getMaVe() {
        return maVe;
    }

    /**
     * Lấy suất chiếu của vé.
     *
     * @return suất chiếu
     */
    public SuatChieu getSuatChieu() {
        return suatChieu;
    }

    /**
     * Lấy ghế của vé.
     *
     * @return ghế
     */
    public Ghe getGhe() {
        return ghe;
    }

    /**
     * Lấy thời điểm đặt vé.
     *
     * @return thời điểm đặt
     */
    public LocalDateTime getThoiGianDat() {
        return thoiGianDat;
    }

    /**
     * Lấy khách hàng sở hữu vé.
     *
     * @return khách hàng
     */
    public KhachHang getKhachHang() {
        return khachHang;
    }

    /**
     * Lấy giá vé.
     *
     * @return giá vé
     */
    public BigDecimal getGiaVe() {
        return giaVe;
    }

    /**
     * Lấy trạng thái vé.
     *
     * @return trạng thái hiện tại
     */
    public TrangThaiVe getTrangThai() {
        return trangThai;
    }

    // Kiểm tra trạng thái vé
    /**
     * Kiểm tra vé còn ở trạng thái đã đặt.
     *
     * @return true nếu vé đã đặt, ngược lại false
     */
    public boolean kiemTraVeDaDat() {
        return trangThai == TrangThaiVe.DA_DAT;
    }

    /**
     * Kiểm tra vé đã bị hủy.
     *
     * @return true nếu vé đã hủy, ngược lại false
     */
    public boolean kiemTraVeDaHuy() {
        return trangThai == TrangThaiVe.DA_HUY;
    }

    // Hủy vé
    /**
     * Chuyển trạng thái vé sang đã hủy.
     *
     * Tiền điều kiện:
     * - Vé chưa bị hủy.
     *
     * Hậu điều kiện:
     * - Trạng thái vé là DA_HUY.
     *
     * @throws IllegalStateException nếu vé đã bị hủy trước đó
     */
    public void huyVe() {
        if (trangThai == TrangThaiVe.DA_HUY) 
            throw new IllegalStateException("Vé đã bị hủy trước đó!");       
        this.trangThai = TrangThaiVe.DA_HUY;
    }
    /**
     * Token cấp quyền khôi phục cho đúng một thao tác hủy vé.
     * Không thể tự tạo token từ bên ngoài lớp VeXemPhim.
     */
    public static final class RollbackToken {

        private final VeXemPhim veSoHuu;
        private boolean daSuDung;

        private RollbackToken(VeXemPhim veSoHuu) {
            this.veSoHuu = veSoHuu;
            this.daSuDung = false;
        }
    }

    /**
     * Hủy vé và cấp token cho phép rollback nếu thao tác nghiệp vụ thất bại.
     *
     * @return token khôi phục gắn với chính vé này
     */
    public RollbackToken huyVeVaTaoRollbackToken() {
        huyVe();
        return new RollbackToken(this);
    }

    /**
     * Khôi phục vé bằng token của chính thao tác hủy vừa thực hiện.
     *
     * @param token token khôi phục
     */
    public void khoiPhucTrangThaiSauRollback(RollbackToken token) {
        Objects.requireNonNull(token, "Rollback token không được null!");
        if (token.veSoHuu != this) {
            throw new IllegalArgumentException("Rollback token không thuộc vé này!");
        }
        if (token.daSuDung) {
            throw new IllegalStateException( "Rollback token đã được sử dụng!");
        }
        if (trangThai != TrangThaiVe.DA_HUY) {
            throw new IllegalStateException( "Vé không ở trạng thái DA_HUY!");
        }
        this.trangThai = TrangThaiVe.DA_DAT;
        token.daSuDung = true;
    }

    // Kiểm tra giá vé
    /**
     * Kiểm tra giá vé có lớn hơn 0 hay không.
     *
     * Tiền điều kiện:
     * - Giá vé khác null và lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Trả về giá vé nếu hợp lệ.
     *
     * @param giaVe giá vé cần kiểm tra
     * @return giá vé hợp lệ
     * @throws NullPointerException nếu giá vé là null
     * @throws IllegalArgumentException nếu giá vé không dương
     */
    private static BigDecimal kiemTraGiaVe(BigDecimal giaVe) {
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        if (giaVe.compareTo(BigDecimal.ZERO) <= 0) 
            throw new IllegalArgumentException("Giá vé phải lớn hơn 0!");        
        return giaVe;
    }

    // So sánh vé theo mã vé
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
        VeXemPhim other = (VeXemPhim) obj;
        return maVe.equals(other.maVe);
    }

    @Override
    /**
     * Tính mã băm dựa trên mã định danh.
     *
     * @return giá trị băm của mã định danh
     */
    public int hashCode() {
        return Objects.hash(maVe);
    }

    @Override
    /**
     * Tạo chuỗi mô tả thông tin chính của đối tượng.
     *
     * @return chuỗi biểu diễn đối tượng
     */
    public String toString() {
        return "VeXemPhim{" + "maVe='" + maVe + '\'' + ", thoiGianDat=" + thoiGianDat + ", giaVe=" + giaVe + ", trangThai=" + trangThai + '}';
    }
}