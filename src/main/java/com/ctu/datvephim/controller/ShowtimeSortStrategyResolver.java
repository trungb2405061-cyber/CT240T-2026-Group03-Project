package com.ctu.datvephim.controller;

import java.util.Locale;

import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.pattern.strategy.SapXepTheoGiaVe;
import com.ctu.datvephim.pattern.strategy.SapXepTheoThoiGian;

/**
 * Lớp hỗ trợ dùng chung cho các Controller suất chiếu để chuẩn hóa tham số query {@code sort}
 * và lựa chọn chiến lược sắp xếp (Strategy Pattern) tương ứng.
 */
final class ShowtimeSortStrategyResolver {

    private static final String SORT_TIME = "time";
    private static final String SORT_PRICE = "price";
    private static final String INVALID_SORT_MESSAGE = "Tham số sort chỉ chấp nhận time hoặc price";

    private static final SapXepSuatChieuStrategy SAP_XEP_THEO_THOI_GIAN = new SapXepTheoThoiGian();
    private static final SapXepSuatChieuStrategy SAP_XEP_THEO_GIA_VE = new SapXepTheoGiaVe();

    private ShowtimeSortStrategyResolver() {
    }

    /**
     * Chuẩn hóa tham số {@code sort} từ HTTP Request và trả về Strategy tương ứng.
     *
     * Quy tắc:
     * - Không truyền {@code sort} (null): mặc định dùng {@link SapXepTheoThoiGian}.
     * - {@code time} (không phân biệt hoa/thường, bỏ khoảng trắng hai đầu): {@link SapXepTheoThoiGian}.
     * - {@code price} (không phân biệt hoa/thường, bỏ khoảng trắng hai đầu): {@link SapXepTheoGiaVe}.
     * - Chuỗi rỗng, chỉ chứa khoảng trắng hoặc giá trị khác: ném {@link InvalidRequestParameterException}.
     *
     * @param sort giá trị tham số query {@code sort}, có thể null
     * @return chiến lược sắp xếp suất chiếu phù hợp
     * @throws InvalidRequestParameterException nếu {@code sort} không hợp lệ
     */
    static SapXepSuatChieuStrategy chonStrategy(String sort) {
        String sortValue = sort == null
                ? SORT_TIME
                : sort.trim().toLowerCase(Locale.ROOT);

        if (SORT_TIME.equals(sortValue)) {
            return SAP_XEP_THEO_THOI_GIAN;
        }
        if (SORT_PRICE.equals(sortValue)) {
            return SAP_XEP_THEO_GIA_VE;
        }

        throw new InvalidRequestParameterException(INVALID_SORT_MESSAGE);
    }
}
