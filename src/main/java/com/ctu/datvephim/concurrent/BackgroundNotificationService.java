package com.ctu.datvephim.concurrent;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Dịch vụ xử lý thông báo chạy nền theo mô hình Producer - Consumer.
 *
 * Producer (ví dụ BookingService) gọi {@link #guiThongBao(NotificationTask)} để đưa tác vụ vào hàng đợi.
 * Nhiều Worker (Consumer) chạy trên Thread Pool lấy tác vụ ra khỏi hàng đợi và giao cho {@link NotificationHandler}.
 *
 * Chính sách đóng dịch vụ: ngừng nhận tác vụ mới, cho Worker xử lý hết các tác vụ đã tiếp nhận,
 * chờ tối đa một khoảng thời gian rồi mới dừng cưỡng bức các Worker còn hoạt động.
 */
public class BackgroundNotificationService {

    private static final Logger LOGGER = Logger.getLogger(BackgroundNotificationService.class.getName());

    /** Thời gian chờ mặc định để các Worker xử lý hết hàng đợi khi đóng dịch vụ. */
    public static final Duration THOI_GIAN_CHO_DONG_MAC_DINH = Duration.ofSeconds(30);

    /** Chu kỳ Worker thức dậy để kiểm tra điều kiện thoát khi hàng đợi đang rỗng. */
    private static final long CHU_KY_KIEM_TRA_MS = 100;

    /** Thời gian chờ thêm sau khi dừng cưỡng bức (shutdownNow). */
    private static final long THOI_GIAN_CHO_SAU_NGAT_GIAY = 5;

    private final BlockingQueue<NotificationTask> hangDoi;
    private final ExecutorService executor;
    private final NotificationHandler handler;
    private final int soLuongWorker;
    private final Duration thoiGianChoDongLai;

    /** true khi dịch vụ còn tiếp nhận tác vụ mới. */
    private final AtomicBoolean dangNhanTacVu = new AtomicBoolean(true);
    /** true sau khi khoiDong() được gọi lần đầu, tránh khởi chạy Worker nhiều lần. */
    private final AtomicBoolean daKhoiDong = new AtomicBoolean(false);
    /** Số Producer đang ở trong guiThongBao(); Worker chỉ thoát khi không còn Producer nào đang gửi. */
    private final AtomicInteger soTacVuDangGui = new AtomicInteger(0);

    /**
     * Khởi tạo dịch vụ với thời gian chờ đóng mặc định.
     *
     * Tiền điều kiện:
     * - Handler không được null.
     * - Số Worker và sức chứa hàng đợi phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Hàng đợi và Thread Pool được khởi tạo, các Worker chưa chạy cho đến khi gọi khoiDong().
     *
     * @param handler thành phần thực hiện xử lý một thông báo
     * @param soLuongWorker số Worker xử lý song song
     * @param sucChuaHangDoi sức chứa tối đa của hàng đợi
     * @throws NullPointerException nếu handler là null
     * @throws IllegalArgumentException nếu số Worker hoặc sức chứa hàng đợi không lớn hơn 0
     */
    public BackgroundNotificationService(NotificationHandler handler, int soLuongWorker, int sucChuaHangDoi) {
        this(handler, soLuongWorker, sucChuaHangDoi, THOI_GIAN_CHO_DONG_MAC_DINH);
    }

    /**
     * Khởi tạo dịch vụ và chỉ định thời gian tối đa chờ các Worker xử lý hết hàng đợi khi đóng.
     *
     * Tiền điều kiện:
     * - Handler không được null.
     * - Số Worker, sức chứa hàng đợi và thời gian chờ phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Dịch vụ được khởi tạo, chưa chạy Worker nào.
     *
     * @param handler thành phần thực hiện xử lý một thông báo
     * @param soLuongWorker số Worker xử lý song song
     * @param sucChuaHangDoi sức chứa tối đa của hàng đợi
     * @param thoiGianChoDongLai thời gian tối đa chờ xử lý hết tác vụ tồn khi đóng dịch vụ
     * @throws NullPointerException nếu handler hoặc thời gian chờ là null
     * @throws IllegalArgumentException nếu số Worker, sức chứa hoặc thời gian chờ không lớn hơn 0
     */
    public BackgroundNotificationService(NotificationHandler handler, int soLuongWorker, int sucChuaHangDoi,
            Duration thoiGianChoDongLai) {
        this.handler = Objects.requireNonNull(handler, "Handler xử lý thông báo không được null!");
        if (soLuongWorker <= 0)
            throw new IllegalArgumentException("Số lượng Worker phải lớn hơn 0!");
        if (sucChuaHangDoi <= 0)
            throw new IllegalArgumentException("Sức chứa hàng đợi phải lớn hơn 0!");
        Objects.requireNonNull(thoiGianChoDongLai, "Thời gian chờ đóng dịch vụ không được null!");
        if (thoiGianChoDongLai.isZero() || thoiGianChoDongLai.isNegative())
            throw new IllegalArgumentException("Thời gian chờ đóng dịch vụ phải lớn hơn 0!");

        this.soLuongWorker = soLuongWorker;
        this.thoiGianChoDongLai = thoiGianChoDongLai;
        this.hangDoi = new ArrayBlockingQueue<>(sucChuaHangDoi);
        this.executor = Executors.newFixedThreadPool(soLuongWorker, taoThreadFactory());
    }

    /** Tạo luồng có tên rõ ràng (notification-worker-N) để dễ theo dõi khi chạy và kiểm thử. */
    private static ThreadFactory taoThreadFactory() {
        AtomicInteger dem = new AtomicInteger(1);
        return runnable -> new Thread(runnable, "notification-worker-" + dem.getAndIncrement());
    }

    /**
     * 1. Khởi động dịch vụ xử lý nền.
     *
     * Tiền điều kiện:
     * - Dịch vụ chưa bị đóng.
     *
     * Hậu điều kiện:
     * - Đúng số lượng Worker được gửi vào ExecutorService, mỗi Worker chạy vòng lặp xử lý hàng đợi.
     * - Gọi lại khoiDong() khi dịch vụ đang chạy không tạo thêm Worker (không có tác dụng).
     *
     * @throws IllegalStateException nếu dịch vụ đã bị đóng
     */
    public void khoiDong() {
        if (!dangNhanTacVu.get())
            throw new IllegalStateException("Dịch vụ thông báo đã đóng, không thể khởi động lại!");
        if (!daKhoiDong.compareAndSet(false, true))
            return;
        for (int i = 0; i < soLuongWorker; i++)
            executor.execute(this::xuLyHangDoi);
    }

    /**
     * 2. Đưa một tác vụ thông báo vào hàng đợi.
     *
     * Tiền điều kiện:
     * - Tác vụ không được null.
     * - Dịch vụ còn đang tiếp nhận tác vụ (chưa gọi dongLai()).
     *
     * Hậu điều kiện:
     * - Nếu hàng đợi còn chỗ hoặc có chỗ trống trong thời gian chờ tối đa 1000 ms, tác vụ được đưa vào hàng đợi thành công.
     * - Nếu hàng đợi vẫn đầy sau 1000 ms, tác vụ không được tiếp nhận và phương thức phát sinh IllegalStateException.
     * - Nếu luồng gọi bị gián đoạn trong quá trình chờ, phương thức phát sinh InterruptedException.
     *
     * @param task tác vụ thông báo cần xử lý
     * @throws NullPointerException nếu tác vụ là null
     * @throws IllegalStateException nếu dịch vụ đã đóng hoặc hàng đợi vẫn đầy sau thời gian chờ tối đa 500 ms
     * @throws InterruptedException nếu luồng gọi bị gián đoạn trong quá trình chờ đua tác vụ vào hàng đợi
     */
    public void guiThongBao(NotificationTask task) throws InterruptedException {
        Objects.requireNonNull(task, "Tác vụ thông báo không được null!");
        // Đăng ký "đang gửi" trước khi kiểm tra cờ để Worker không thoát sớm làm mất tác vụ
        soTacVuDangGui.incrementAndGet();
        try {
            if (!dangNhanTacVu.get())
                throw new IllegalStateException("Dịch vụ thông báo đã đóng, không nhận thêm tác vụ!");
            boolean daThem = hangDoi.offer(task, 1000, TimeUnit.MILLISECONDS);
            if(!daThem)
            		throw new IllegalStateException("Hàng đợi thông báo đã đầy, không thể tiếp nhận tác vụ!");
        } finally {
            soTacVuDangGui.decrementAndGet();
        }
    }

    /**
     * 3. Vòng lặp công việc của mỗi Worker (private, được kiểm thử gián tiếp).
     *
     * Hậu điều kiện:
     * - Worker lấy tác vụ từ hàng đợi và gọi handler.xuLy(task); khi hàng đợi rỗng thì chờ tác vụ mới.
     * - Lỗi của một tác vụ được ghi log, không làm Worker dừng.
     * - Worker thoát khi dịch vụ đã đóng, không còn Producer đang gửi và hàng đợi đã rỗng,
     *   hoặc khi bị ngắt (dừng cưỡng bức).
     */
    private void xuLyHangDoi() {
        try {
            while (!nenThoat()) {
                NotificationTask task = hangDoi.poll(CHU_KY_KIEM_TRA_MS, TimeUnit.MILLISECONDS);
                if (task != null)
                    xuLyMotTacVu(task);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean nenThoat() {
        return !dangNhanTacVu.get() && soTacVuDangGui.get() == 0 && hangDoi.isEmpty();
    }

    private void xuLyMotTacVu(NotificationTask task) {
        try {
            handler.xuLy(task);
        } catch (InterruptedException e) {
            // Bị dừng cưỡng bức: giữ cờ ngắt để vòng lặp thoát ở lần poll kế tiếp
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Worker bị ngắt khi đang xử lý tác vụ: {0}", task);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Lỗi khi xử lý tác vụ thông báo: " + task, e);
        }
    }

    /**
     * 4. Đóng dịch vụ an toàn.
     *
     * Hậu điều kiện:
     * - Ngừng tiếp nhận tác vụ mới.
     * - Các Worker xử lý hết tác vụ còn trong hàng đợi, rồi ExecutorService được đóng.
     * - Nếu quá thời gian chờ, các Worker còn hoạt động bị ngắt (shutdownNow).
     * - Nếu luồng gọi bị ngắt khi đang chờ, các Worker bị dừng ngay và cờ ngắt của luồng gọi được khôi phục.
     * - Nếu dịch vụ chưa từng khởi động, các tác vụ đang chờ bị loại bỏ (có ghi log).
     * - Gọi nhiều lần là an toàn.
     */
    public void dongLai() {
        dangNhanTacVu.set(false);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(thoiGianChoDongLai.toMillis(), TimeUnit.MILLISECONDS)) {
                LOGGER.warning("Quá thời gian chờ đóng dịch vụ thông báo, dừng cưỡng bức các Worker còn hoạt động.");
                executor.shutdownNow();
                if (!executor.awaitTermination(THOI_GIAN_CHO_SAU_NGAT_GIAY, TimeUnit.SECONDS))
                    LOGGER.severe("Một số Worker không dừng sau khi bị ngắt.");
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        int conTon = hangDoi.size();
        if (conTon > 0) {
            LOGGER.log(Level.WARNING, "Loại bỏ {0} tác vụ chưa được xử lý khi đóng dịch vụ.", conTon);
            hangDoi.clear();
        }
    }

    /**
     * 5. Kiểm tra dịch vụ còn tiếp nhận tác vụ mới hay không.
     *
     * @return true nếu chưa gọi dongLai()
     */
    public boolean isDangNhanTacVu() {
        return dangNhanTacVu.get();
    }

    /**
     * 6. Đếm số tác vụ đang chờ trong hàng đợi (chưa được Worker lấy ra).
     *
     * @return số tác vụ đang chờ
     */
    public int demSoTacVuDangCho() {
        return hangDoi.size();
    }

    /**
     * Lấy số lượng Worker đã cấu hình.
     *
     * @return số Worker
     */
    public int getSoLuongWorker() {
        return soLuongWorker;
    }
}
