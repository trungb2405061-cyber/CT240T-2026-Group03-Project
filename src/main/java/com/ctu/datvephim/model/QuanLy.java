package com.ctu.datvephim.model;

import java.time.LocalDate;

/**
 * Đại diện cho người quản lý trong hệ thống đặt vé xem phim.
 *
 * QuanLy kế thừa các thuộc tính và hành vi chung từ NguoiDung, bao gồm thông tin cá nhân, thông tin đăng nhập và trạng thái tài khoản.
 *
 * Lớp triển khai phương thức getVaiTro() để xác định vai trò của người dùng là QUAN_LY.
 */
public class QuanLy extends NguoiDung{

	/**
     * Khởi tạo người quản lý với các thông tin cơ bản.
     *
     * Các thuộc tính chung được khởi tạo thông qua constructor của lớp cha NguoiDung.
     *
     * @param id mã định danh của người quản lý
     * @param matKhauHash giá trị băm mật khẩu
     * @param trangThaiTaiKhoan trạng thái tài khoản
     * @param hoTen họ tên người quản lý
     * @param email địa chỉ email của người quản lý
     * @param soDienThoai số điện thoại của người quản lý
     * @param ngaySinh ngày sinh của người quản lý
     * @param diaChi địa chỉ của người quản lý
     * @param gioiTinh giới tính của người quản lý
     * @throws IllegalArgumentException nếu một trong các chuỗi bắt buộc không hợp lệ
     * @throws NullPointerException nếu trạng thái tài khoản là null
     */
    public QuanLy(String id, String matKhauHash, TrangThaiTaiKhoan trangThaiTaiKhoan, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
        super(id, matKhauHash, trangThaiTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getVaiTro() {
        return "QUAN_LY";
    }
}
