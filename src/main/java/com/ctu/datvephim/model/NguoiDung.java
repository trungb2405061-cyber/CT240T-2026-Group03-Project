package com.ctu.datvephim.model;

import java.time.LocalDate;
import java.util.Objects;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Lớp trừu tượng đại diện cho người dùng trong hệ thống đặt vé xem phim.
 *
 * Lớp lưu trữ các thông tin chung của người dùng như mã định danh, thông tin đăng nhập, họ tên, email, số điện thoại và trạng thái tài khoản.
 *
 * Các lớp con kế thừa NguoiDung để đại diện cho từng vai trò cụ thể trong hệ thống, chẳng hạn KhachHang và QuanLy.
 *
 * Mã định danh của người dùng không thay đổi sau khi khởi tạo.
 * Các thông tin bắt buộc phải khác null và không được để trống.
 * 
 * Các thao tác đọc và cập nhật trạng thái tài khoản sử dụng Monitor Lock của đối tượng khi cần đồng bộ.
 *
 * Phiên bản xác thực được sử dụng để phát hiện những kết quả đăng nhập và token không còn hợp lệ khi thông tin xác thực hoặc trạng thái tài khoản thay đổi.
 *
 * Đồng bộ từng phương thức không thay thế việc phối hợp nhiều thao tác liên tiếp tại tầng Service.
 */
public abstract class NguoiDung {
	// Thuộc tính 
    private final String id;
    private String matKhauHash;
    private TrangThaiTaiKhoan trangThaiTaiKhoan;
    private String hoTen;
    private String email;
    private String soDienThoai;
    private LocalDate ngaySinh;
    private String diaChi;
    private String gioiTinh;
    
    private static final AtomicLong BO_DEM_PHIEN_BAN = new AtomicLong();
    private long phienBanXacThuc = BO_DEM_PHIEN_BAN.incrementAndGet();

    /**
     * Khởi tạo người dùng với các thông tin cơ bản.
     *
     * Các chuỗi bắt buộc gồm mã định danh, giá trị băm mật khẩu, họ tên và email sẽ được kiểm tra và loại bỏ khoảng trắng ở hai đầu.
     *
     * @param id mã định danh của người dùng
     * @param matKhauHash giá trị băm mật khẩu
     * @param trangThaiTaiKhoan trạng thái tài khoản
     * @param hoTen họ tên người dùng
     * @param email địa chỉ email của người dùng
     * @param soDienThoai số điện thoại của người dùng
     * @param ngaySinh ngày sinh của người dùng
     * @param diaChi địa chỉ của người dùng
     * @param gioiTinh giới tính của người dùng
     * @throws IllegalArgumentException nếu mã định danh, giá trị băm mật khẩu, họ tên hoặc email là null hoặc chỉ chứa khoảng trắng
     * @throws NullPointerException nếu trạng thái tài khoản là null
     */
    protected NguoiDung(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        this.id = kiemTraChuoiBatBuoc(id, "ID");
        this.matKhauHash = kiemTraChuoiBatBuoc(matKhauHash, "Mat khau hash");
        this.trangThaiTaiKhoan = Objects.requireNonNull(trangThaiTaiKhoan, "Trang thai tai khoan khong duoc null!");
        this.hoTen = kiemTraChuoiBatBuoc(hoTen, "Ho ten");
        this.email = kiemTraChuoiBatBuoc(email, "Email");
        this.soDienThoai = soDienThoai;
        this.ngaySinh = ngaySinh;
        this.diaChi = diaChi;
        this.gioiTinh = gioiTinh;
    }

    // Hàm kiểm tra dữ liệu hợp lệ
    private static String kiemTraChuoiBatBuoc(String giaTri, String tenThuocTinh) {
        if (giaTri == null || giaTri.isBlank())
            throw new IllegalArgumentException(tenThuocTinh + " khong duoc de trong!");
        return giaTri.trim();
    }

    // Getters
    public String getId() {
        return id;
    }

    public synchronized String getMatKhauHash() {
        return matKhauHash;
    }

    public synchronized TrangThaiTaiKhoan getTrangThaiTaiKhoan() {
        return trangThaiTaiKhoan;
    }

    public synchronized String getHoTen() {
        return hoTen;
    }

    public synchronized String getEmail() {
        return email;
    }

    public synchronized String getSoDienThoai() {
        return soDienThoai;
    }

    public synchronized LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public synchronized String getDiaChi() {
        return diaChi;
    }

    public synchronized String getGioiTinh() {
        return gioiTinh;
    }

    // Setters
    public synchronized void setTrangThaiTaiKhoan(TrangThaiTaiKhoan trangThaiTaiKhoan) {
        Objects.requireNonNull(trangThaiTaiKhoan, "Trang thai tai khoan khong duoc null");
        if (this.trangThaiTaiKhoan != trangThaiTaiKhoan) {
            this.trangThaiTaiKhoan = trangThaiTaiKhoan;
            voHieuHoaPhien();
        }
    }

    public synchronized void setHoTen(String hoTen) {
        this.hoTen = kiemTraChuoiBatBuoc(hoTen, "Ho ten");
    }

    public synchronized void setEmail(String email) {
        this.email = kiemTraChuoiBatBuoc(email, "Email");
    }

    public synchronized void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public synchronized void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public synchronized void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public synchronized void setGioiTinh(String gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    // ==================== CÁC PHƯƠNG THỨC NGHIỆP VỤ ====================
    
    /**
     * Kiểm tra tài khoản có đang ở trạng thái hoạt động hay không.
     *
     * @return true nếu tài khoản có trạng thái HOAT_DONG, ngược lại trả về false
     */
    public synchronized boolean isTaiKhoanHoatDong() {
        return trangThaiTaiKhoan == TrangThaiTaiKhoan.HOAT_DONG;
    }

    /**
     * Chuyển trạng thái tài khoản sang tạm khóa.
     *
     * Hậu điều kiện:
     * - Trạng thái tài khoản được đặt thành TAM_KHOA.
     */
    public synchronized void khoaTaiKhoan() {
        setTrangThaiTaiKhoan(TrangThaiTaiKhoan.TAM_KHOA);
    }

    /**
     * Chuyển trạng thái tài khoản sang hoạt động.
     *
     * Hậu điều kiện:
     * - Trạng thái tài khoản được đặt thành HOAT_DONG.
     */
    public synchronized void kichHoatTaiKhoan() {
        setTrangThaiTaiKhoan(TrangThaiTaiKhoan.HOAT_DONG);
    }

    /**
     * Cập nhật giá trị băm mật khẩu của người dùng.
     *
     * @param matKhauHash giá trị băm mật khẩu mới
     * @throws IllegalArgumentException nếu giá trị truyền vào là null hoặc chỉ chứa khoảng trắng
     */
    public synchronized void capNhatMatKhauHash(String matKhauHash) {
        String hashHopLe = kiemTraChuoiBatBuoc(matKhauHash, "Mat khau hash");
        if (!this.matKhauHash.equals(hashHopLe)) {
            this.matKhauHash = hashHopLe;
            voHieuHoaPhien();
        }
    }

    /**
     * Lấy vai trò của người dùng trong hệ thống.
     *
     * Các lớp con phải triển khai phương thức này để xác định vai trò tương ứng với loại người dùng.
     *
     * @return tên hoặc mã vai trò của người dùng theo quy ước được triển khai trong lớp con
     */
    public abstract String getVaiTro();
    
    /**
     * Lấy phiên bản xác thực hiện tại của tài khoản.
     */
    public synchronized long getPhienBanXacThuc() {
        return phienBanXacThuc;
    }

    /**
     * Vô hiệu hóa các phiên đã được cấp từ phiên bản xác thực cũ.
     */
    public synchronized void voHieuHoaPhien() {
        phienBanXacThuc = BO_DEM_PHIEN_BAN.incrementAndGet();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        NguoiDung nguoiDung = (NguoiDung) obj;
        return id.equals(nguoiDung.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
    
    @Override
    public synchronized String toString() {
        return "NguoiDung{" + "id='" + id + '\'' + ", trangThaiTaiKhoan=" + trangThaiTaiKhoan + ", hoTen='" + hoTen + '\'' + ", email='" + email + '\'' + '}';
    }
}
