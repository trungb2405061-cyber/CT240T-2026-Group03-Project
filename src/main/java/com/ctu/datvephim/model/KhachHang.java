package com.ctu.datvephim.model;

import java.time.LocalDate;

/**
 * Đại diện cho khách hàng trong hệ thống đặt vé xem phim.
 *
 * KhachHang kế thừa các thông tin và hành vi chung từ NguoiDung, đồng thời quản lý điểm tích lũy của khách hàng.
 *
 * Điểm tích lũy được khởi tạo bằng 0 nếu không được cung cấp.
 * Số điểm tích lũy không được âm.
 */
public class KhachHang extends NguoiDung{
	// Thuộc tính riêng
    private int diemTichLuy;

    /**
     * Khởi tạo khách hàng mới với các thông tin cơ bản.
     *
     * Điểm tích lũy ban đầu được đặt bằng 0.
     * Các thông tin dùng chung được khởi tạo thông qua constructor của lớp NguoiDung.
     *
     * @param id mã định danh của khách hàng
     * @param matKhauHash giá trị băm mật khẩu
     * @param trangThaiTaiKhoan trạng thái tài khoản
     * @param hoTen họ tên khách hàng
     * @param email địa chỉ email của khách hàng
     * @param soDienThoai số điện thoại của khách hàng
     * @param ngaySinh ngày sinh của khách hàng
     * @param diaChi địa chỉ của khách hàng
     * @param gioiTinh giới tính của khách hàng
     * @throws IllegalArgumentException nếu một trong các chuỗi bắt buộc không hợp lệ
     * @throws NullPointerException nếu trạng thái tài khoản là null
     */
    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        super(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);
        this.diemTichLuy = 0;
    }

    /**
     * Khởi tạo khách hàng với thông tin cơ bản và số điểm tích lũy có sẵn.
     *
     * Constructor này phù hợp khi cần khởi tạo lại thông tin khách hàng đã có điểm tích lũy.
     *
     * @param id mã định danh của khách hàng
     * @param matKhauHash giá trị băm mật khẩu
     * @param trangThaiTaiKhoan trạng thái tài khoản
     * @param hoTen họ tên khách hàng
     * @param email địa chỉ email của khách hàng
     * @param soDienThoai số điện thoại của khách hàng
     * @param ngaySinh ngày sinh của khách hàng
     * @param diaChi địa chỉ của khách hàng
     * @param gioiTinh giới tính của khách hàng
     * @param diemTichLuy số điểm tích lũy ban đầu
     * @throws IllegalArgumentException nếu điểm tích lũy âm hoặc một trong các chuỗi bắt buộc không hợp lệ
     * @throws NullPointerException nếu trạng thái tài khoản là null
     */
    public KhachHang(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh, int diemTichLuy) {
        this(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);

        if (diemTichLuy < 0) {
            throw new IllegalArgumentException("Diem tich luy khong duoc am.");
        }
        this.diemTichLuy = diemTichLuy;
    }

    /**
     * Lấy số điểm tích lũy hiện tại của khách hàng.
     *
     * @return số điểm tích lũy hiện tại
     */
    public synchronized int getDiemTichLuy() {
        return diemTichLuy;
    }

 // ==================== CÁC PHƯƠNG THỨC NGHIỆP VỤ ====================
    
    /**
     * Cộng điểm tích lũy cho khách hàng.
     *
     * Tiền điều kiện:
     * - Số điểm cần cộng phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Điểm tích lũy được tăng thêm đúng bằng số điểm hợp lệ được cung cấp.
     *
     * @param diem số điểm cần cộng
     * @throws IllegalArgumentException nếu số điểm cần cộng nhỏ hơn hoặc bằng 0
     * @throws ArithmeticException nếu phép cộng làm số điểm vượt quá giới hạn của kiểu int
     */
    public synchronized void congDiemTichLuy(int diem) {
        if (diem <= 0)
            throw new IllegalArgumentException("So diem cong phai lon hon 0!");
        this.diemTichLuy = Math.addExact(this.diemTichLuy, diem);
    }

    /**
     * Sử dụng điểm tích lũy của khách hàng.
     *
     * Tiền điều kiện:
     * - Số điểm cần sử dụng phải lớn hơn 0 và không vượt quá số điểm tích lũy hiện có.
     *
     * Hậu điều kiện:
     * - Điểm tích lũy giảm đi đúng bằng số điểm đã sử dụng.
     *
     * @param diem số điểm cần sử dụng
     * @throws IllegalArgumentException nếu số điểm cần sử dụng nhỏ hơn hoặc bằng 0, hoặc vượt quá số điểm hiện có
     */
    public synchronized void suDungDiemTichLuy(int diem) {
        if (diem <= 0)
            throw new IllegalArgumentException("So diem su dung phai lon hon 0!");
        if (diem > this.diemTichLuy)
            throw new IllegalArgumentException("Khong du diem tich luy!");
        this.diemTichLuy -= diem;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getVaiTro() {
        return "KHACH_HANG";
    }
}
