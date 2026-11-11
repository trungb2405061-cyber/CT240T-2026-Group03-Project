
package com.ctu.datvephim.concurrent;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public final class SeatLockManager {

    private static final ConcurrentHashMap<String, ReentrantLock>
            LOCKS = new ConcurrentHashMap<>();

    private SeatLockManager() {
        // Không cho phép tạo đối tượng.
    }

    public static ReentrantLock layKhoa(
            String maSuatChieu, String maGhe) {

        Objects.requireNonNull(
                maSuatChieu, "Mã suất chiếu không được null!");

        Objects.requireNonNull(
                maGhe, "Mã ghế không được null!");

        String khoa = maSuatChieu.length() + ":"
                + maSuatChieu + ":" + maGhe;

        return LOCKS.computeIfAbsent(
                khoa, key -> new ReentrantLock());
    }
}
