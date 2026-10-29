package com.ctu.datvephim.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Lớp trừu tượng đại diện cho người dùng trong hệ thống đặt vé xem phim.
 *
 * Lớp lưu trữ các thông tin chung của người dùng như mã định danh, thông tin đăng nhập, họ tên, email, số điện thoại và trạng thái tài khoản.
 *
 * Các lớp con kế thừa NguoiDung để đại diện cho từng vai trò cụ thể trong hệ thống, chẳng hạn KhachHang và QuanLy.
 *
 * Mã định danh của người dùng không thay đổi sau khi khởi tạo.
 * Các thông tin bắt buộc phải khác null và không được để trống.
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

    public String getMatKhauHash() {
        return matKhauHash;
    }

    public TrangThaiTaiKhoan getTrangThaiTaiKhoan() {
        return trangThaiTaiKhoan;
    }

    public String getHoTen() {
        return hoTen;
    }

    public String getEmail() {
        return email;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public String getGioiTinh() {
        return gioiTinh;
    }

    // Setters
    public void setTrangThaiTaiKhoan(TrangThaiTaiKhoan trangThaiTaiKhoan) {
        this.trangThaiTaiKhoan = Objects.requireNonNull(trangThaiTaiKhoan, "Trang thai tai khoan khong duoc null");
    }

    public void setHoTen(String hoTen) {
        this.hoTen = kiemTraChuoiBatBuoc(hoTen, "Ho ten");
    }

    public void setEmail(String email) {
        this.email = kiemTraChuoiBatBuoc(email, "Email");
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public void setGioiTinh(String gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    // ==================== CÁC PHƯƠNG THỨC NGHIỆP VỤ ====================
    
    /**
     * Kiểm tra tài khoản có đang ở trạng thái hoạt động hay không.
     *
     * @return true nếu tài khoản có trạng thái HOAT_DONG, ngược lại trả về false
     */
    public boolean isTaiKhoanHoatDong() {
        return trangThaiTaiKhoan == TrangThaiTaiKhoan.HOAT_DONG;
    }

    /**
     * Chuyển trạng thái tài khoản sang tạm khóa.
     *
     * Hậu điều kiện:
     * - Trạng thái tài khoản được đặt thành TAM_KHOA.
     */
    public void khoaTaiKhoan() {
        this.trangThaiTaiKhoan = TrangThaiTaiKhoan.TAM_KHOA;
    }

    /**
     * Chuyển trạng thái tài khoản sang hoạt động.
     *
     * Hậu điều kiện:
     * - Trạng thái tài khoản được đặt thành HOAT_DONG.
     */
    public void kichHoatTaiKhoan() {
        this.trangThaiTaiKhoan = TrangThaiTaiKhoan.HOAT_DONG;
    }

    /**
     * Cập nhật giá trị băm mật khẩu của người dùng.
     *
     * @param matKhauHash giá trị băm mật khẩu mới
     * @throws IllegalArgumentException nếu giá trị truyền vào là null hoặc chỉ chứa khoảng trắng
     */
    public void capNhatMatKhauHash(String matKhauHash) {
        this.matKhauHash = kiemTraChuoiBatBuoc(matKhauHash, "Mat khau hash");
    }

    /**
     * Lấy vai trò của người dùng trong hệ thống.
     *
     * Các lớp con phải triển khai phương thức này để xác định vai trò tương ứng với loại người dùng.
     *
     * @return tên hoặc mã vai trò của người dùng theo quy ước được triển khai trong lớp con
     */
    public abstract String getVaiTro();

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
    public String toString() {
        return "NguoiDung{" + "id='" + id + '\'' + ", trangThaiTaiKhoan=" + trangThaiTaiKhoan + ", hoTen='" + hoTen + '\'' + ", email='" + email + '\'' + '}';
    }
}
