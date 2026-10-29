package com.ctu.datvephim.model;

/**
 * Liệt kê các trạng thái tài khoản có thể có trong hệ thống.
 *
 * Trạng thái được sử dụng để biểu thị tình trạng hoạt động của tài khoản người dùng.
 */
public enum TrangThaiTaiKhoan {
	
	/**
     * Tài khoản đang hoạt động.
     */
	HOAT_DONG,
	
	/**
     * Tài khoản đang bị tạm khóa.
     */
    TAM_KHOA,
    
    /**
     * Tài khoản đã ngừng hoạt động.
     */
    NGUNG_HOAT_DONG
}
