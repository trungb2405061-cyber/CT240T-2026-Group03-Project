package com.ctu.datvephim.testutil;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;

/**
 * Đồng hồ có thể dịch chuyển thời gian để kiểm thử hết hạn token mà không cần {@code Thread.sleep()}.
 * Chỉ sử dụng trong {@code src/test/java}.
 */
public final class MutableClock extends Clock {

    private Instant hienTai;

    public MutableClock(Instant khoiDau) {
        this.hienTai = Objects.requireNonNull(khoiDau, "Thời điểm khởi đầu không được null!");
    }

    /** Dịch chuyển thời gian hiện tại tiến về phía trước một khoảng {@code khoangThoiGian}. */
    public void tien(Duration khoangThoiGian) {
        this.hienTai = this.hienTai.plus(khoangThoiGian);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return hienTai;
    }
}
