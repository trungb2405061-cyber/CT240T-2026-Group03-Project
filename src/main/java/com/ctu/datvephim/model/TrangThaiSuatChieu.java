package com.ctu.datvephim.model;

/**
 * Các trạng thái của suất chiếu.
 */
public enum TrangThaiSuatChieu {
    /**
     * Suất chiếu sắp diễn ra.
     */
    SAP_CHIEU,
    /**
     * Suất chiếu đang diễn ra.
     */
    DANG_CHIEU,
    /**
     * Suất chiếu đã kết thúc.
     */
    DA_KET_THUC,
    /**
     * Suất chiếu đã bị hủy.
     */
    DA_HUY
}
