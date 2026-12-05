package com.ctu.datvephim.concurrent;

import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

/**
 * Thành phần điều phối xử lý đồng thời dùng chung giữa các nghiệp vụ quản lý, đặt vé và đánh giá phim.
 *
 * Sử dụng một {@link ReentrantReadWriteLock} công bằng (fair) dùng chung trong phạm vi ứng dụng:
 * - Read Lock: dùng cho đặt vé, hủy đơn/hủy vé và các thao tác đọc cấu hình/DTO để giữ cấu hình
 *   ổn định trong khi nhiều luồng khách hàng vẫn có thể thực hiện song song (kết hợp khóa hóa đơn
 *   và khóa ghế theo đúng thứ tự).
 * - Write Lock: dùng cho các thao tác thay đổi cấu hình (quản lý phim, phòng chiếu, ghế, suất chiếu)
 *   và ghi đánh giá/cập nhật thống kê phim để bảo đảm tính nhất quán dữ liệu.
 *
 * Quy ước thứ tự khóa bắt buộc:
 * 1. BookingOperationCoordinator (Read/Write Lock)
 * 2. Khóa hóa đơn (nếu nghiệp vụ cần)
 * 3. Khóa ghế theo chỉ số stripe tăng dần
 * 4. Giải phóng khóa theo thứ tự ngược lại trong khối finally
 * 5. Phát sự kiện Observer sau khi toàn bộ khóa đã được giải phóng
 */
public class BookingOperationCoordinator {

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock(true);

    /**
     * Chiếm Read Lock và trả về {@link LockLease} để tự động giải phóng bằng try-with-resources.
     *
     * @return LockLease tự động gọi unlock() khi đóng
     */
    public LockLease chiemKhoaDoc() {
        Lock readLock = rwLock.readLock();
        readLock.lock();
        return new LockLease(readLock);
    }

    /**
     * Chiếm Write Lock và trả về {@link LockLease} để tự động giải phóng bằng try-with-resources.
     *
     * Chặn việc nâng cấp trực tiếp từ Read Lock lên Write Lock trên cùng một luồng
     * (vốn gây deadlock vĩnh viễn trên {@link ReentrantReadWriteLock}).
     *
     * @return LockLease tự động gọi unlock() khi đóng
     * @throws IllegalStateException nếu luồng hiện tại đang giữ Read Lock nhưng yêu cầu Write Lock
     */
    public LockLease chiemKhoaGhi() {
        if (rwLock.getReadHoldCount() > 0) {
            throw new IllegalStateException(
                    "Không được nâng cấp trực tiếp từ read lock lên write lock!");
        }
        Lock writeLock = rwLock.writeLock();
        writeLock.lock();
        return new LockLease(writeLock);
    }

    /**
     * Thực thi tác vụ có kết quả dưới Read Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <T> kiểu giá trị trả về
     * @return kết quả của tác vụ
     */
    public <T> T thucThiDoc(Supplier<T> tacVu) {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaDoc()) {
            return tacVu.get();
        }
    }

    /**
     * Thực thi tác vụ không trả về giá trị dưới Read Lock.
     *
     * @param tacVu tác vụ cần thực thi
     */
    public void thucThiDoc(Runnable tacVu) {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaDoc()) {
            tacVu.run();
        }
    }

    /**
     * Thực thi tác vụ có thể ném checked exception dưới Read Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <T> kiểu giá trị trả về
     * @param <E> kiểu checked exception
     * @return kết quả của tác vụ
     * @throws E ngoại lệ do tác vụ phát sinh
     */
    public <T, E extends Exception> T thucThiDocCoNgoaiLe(CheckedSupplier<T, E> tacVu) throws E {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaDoc()) {
            return tacVu.get();
        }
    }

    /**
     * Thực thi tác vụ không trả về giá trị và có thể ném checked exception dưới Read Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <E> kiểu checked exception
     * @throws E ngoại lệ do tác vụ phát sinh
     */
    public <E extends Exception> void thucThiDocCoNgoaiLe(CheckedRunnable<E> tacVu) throws E {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaDoc()) {
            tacVu.run();
        }
    }

    /**
     * Thực thi tác vụ có kết quả dưới Write Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <T> kiểu giá trị trả về
     * @return kết quả của tác vụ
     */
    public <T> T thucThiGhi(Supplier<T> tacVu) {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaGhi()) {
            return tacVu.get();
        }
    }

    /**
     * Thực thi tác vụ không trả về giá trị dưới Write Lock.
     *
     * @param tacVu tác vụ cần thực thi
     */
    public void thucThiGhi(Runnable tacVu) {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaGhi()) {
            tacVu.run();
        }
    }

    /**
     * Thực thi tác vụ có thể ném checked exception dưới Write Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <T> kiểu giá trị trả về
     * @param <E> kiểu checked exception
     * @return kết quả của tác vụ
     * @throws E ngoại lệ do tác vụ phát sinh
     */
    public <T, E extends Exception> T thucThiGhiCoNgoaiLe(CheckedSupplier<T, E> tacVu) throws E {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaGhi()) {
            return tacVu.get();
        }
    }

    /**
     * Thực thi tác vụ không trả về giá trị và có thể ném checked exception dưới Write Lock.
     *
     * @param tacVu tác vụ cần thực thi
     * @param <E> kiểu checked exception
     * @throws E ngoại lệ do tác vụ phát sinh
     */
    public <E extends Exception> void thucThiGhiCoNgoaiLe(CheckedRunnable<E> tacVu) throws E {
        Objects.requireNonNull(tacVu, "Tác vụ không được null!");
        try (LockLease ignored = chiemKhoaGhi()) {
            tacVu.run();
        }
    }

    /**
     * Lấy tổng số Read Lock đang được giữ trên tất cả các luồng (phục vụ kiểm thử và giám sát).
     *
     * @return số lượng read lock hiện đang giữ
     */
    public int getReadLockCount() {
        return rwLock.getReadLockCount();
    }

    /**
     * Lấy số Read Lock do luồng hiện tại đang giữ (phục vụ kiểm thử).
     *
     * @return số read lock của luồng hiện tại
     */
    public int getReadHoldCount() {
        return rwLock.getReadHoldCount();
    }

    /**
     * Kiểm tra Write Lock có đang bị một luồng nào đó giữ hay không.
     *
     * @return true nếu write lock đang được giữ
     */
    public boolean isWriteLocked() {
        return rwLock.isWriteLocked();
    }

    /**
     * Kiểm tra Write Lock có đang do luồng hiện tại giữ hay không.
     *
     * @return true nếu luồng hiện tại đang giữ write lock
     */
    public boolean isWriteLockedByCurrentThread() {
        return rwLock.isWriteLockedByCurrentThread();
    }

    /**
     * Giao diện hàm có kết quả và có thể ném checked exception.
     *
     * @param <T> kiểu kết quả
     * @param <E> kiểu ngoại lệ
     */
    @FunctionalInterface
    public interface CheckedSupplier<T, E extends Exception> {
        T get() throws E;
    }

    /**
     * Giao diện hàm không trả kết quả và có thể ném checked exception.
     *
     * @param <E> kiểu ngoại lệ
     */
    @FunctionalInterface
    public interface CheckedRunnable<E extends Exception> {
        void run() throws E;
    }

    /**
     * Đại diện cho một lần chiếm khóa của Coordinator.
     *
     * Hỗ trợ try-with-resources để giải phóng khóa khi kết thúc phạm vi sử dụng, kể cả khi tác vụ phát sinh ngoại lệ.
     *
     * Đối tượng phải được đóng bởi luồng đã chiếm khóa.
     * Việc đóng lặp lại hợp lệ trên cùng luồng không giải phóng khóa thêm lần nữa.
     */
    public static final class LockLease implements AutoCloseable {

        private final Lock lock;
        private boolean released;

        private LockLease(Lock lock) {
            this.lock = lock;
        }

        @Override
        public void close() {
            if (!released) {
                released = true;
                lock.unlock();
            }
        }
    }
}
