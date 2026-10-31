package com.ctu.datvephim.model;

/**
 * Các trạng thái hoạt động của phòng chiếu.
 */
public enum TrangThaiPhongChieu {
    /**
     * Phòng chiếu đang hoạt động và có thể xếp suất chiếu.
     */
    HOAT_DONG,
    /**
     * Phòng chiếu đang được bảo trì.
     */
    BAO_TRI,
    /**
     * Phòng chiếu đã ngừng hoạt động.
     */
    NGUNG_HOAT_DONG
}
