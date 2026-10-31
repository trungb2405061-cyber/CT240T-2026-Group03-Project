package com.ctu.datvephim.model;

/**
 * Các trạng thái xử lý của hóa đơn đặt vé.
 */
public enum TrangThaiHoaDon {
	/**
	 * Hóa đơn đã thanh toán.
	 */
	DA_THANH_TOAN,
	/**
	 * Hóa đơn chưa thanh toán.
	 */
	CHUA_THANH_TOAN,
	/**
	 * Hóa đơn đã bị hủy.
	 */
	DA_HUY
}
