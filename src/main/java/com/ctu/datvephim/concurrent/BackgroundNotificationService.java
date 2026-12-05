package com.ctu.datvephim.concurrent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Dịch vụ xử lý thông báo chạy nền theo mô hình Producer - Consumer.
 *
 * Producer (ví dụ {@code NotificationBookingListener}) gọi {@link #guiThongBao(NotificationTask)}
 * để đưa tác vụ vào hàng đợi có giới hạn sức chứa. Nhiều Worker (Consumer) chạy trên Thread Pool
 * lấy tác vụ ra khỏi hàng đợi và giao cho {@link NotificationHandler}.
 *
 * Quản lý vòng đời an toàn đa luồng ({@link NotificationServiceState}):
 * - {@code NEW}: cho phép đưa sẵn tác vụ vào hàng đợi trước khi khởi chạy Worker, hoặc đóng trực tiếp.
 * - {@code RUNNING}: đúng {@code soLuongWorker} được gửi nguyên tử vào {@link ExecutorService}.
 * - {@code SHUTTING_DOWN}: ngừng nhận tác vụ mới, phối hợp với các Producer đang gửi dở,
 *   chờ Worker xử lý hết các tác vụ đã nhận trong thời gian cấu hình trước khi dừng cưỡng bức.
 * - {@code TERMINATED}: chỉ được xác lập khi toàn bộ Worker thực sự đã kết thúc.
 * 
 * Hàng đợi có sức chứa giới hạn. Producer có thể chờ trong khoảng thời gian cấu hình để đưa tác vụ vào hàng đợi.
 * Việc tiếp nhận tác vụ không đồng nghĩa tác vụ đã được Worker xử lý thành công.
 *
 * Dịch vụ thông báo hoạt động độc lập với kết quả nghiệp vụ đặt vé hoặc hủy vé đã hoàn tất. 
 * Lỗi xử lý thông báokhông được sử dụng để hoàn tác nghiệp vụ đã thành công.
 *
 * Hàng đợi nằm trong bộ nhớ, không bảo đảm lưu trữ tác vụ bền vững khi tiến trình Java bị dừng đột ngột.
 */
public class BackgroundNotificationService {

    private static final Logger LOGGER = Logger.getLogger(BackgroundNotificationService.class.getName());

    /** Thời gian chờ mặc định khi hàng đợi đầy trước khi từ chối tác vụ mới (1.000 ms). */
    public static final Duration THOI_GIAN_CHO_GUI_MAC_DINH = Duration.ofMillis(1000);

    /** Thời gian chờ mặc định để các Worker xử lý hết hàng đợi khi đóng dịch vụ (30 giây). */
    public static final Duration THOI_GIAN_CHO_DONG_MAC_DINH = Duration.ofSeconds(30);

    /** Thời gian chờ mặc định sau khi phát tín hiệu dừng cưỡng bức (shutdownNow). */
    static final Duration THOI_GIAN_CHO_SAU_NGAT_MAC_DINH = Duration.ofSeconds(5);

    /** Chu kỳ Worker thức dậy kiểm tra điều kiện thoát khi hàng đợi tạm rỗng. */
    private static final long CHU_KY_KIEM_TRA_MS = 50;

    private final BlockingQueue<NotificationTask> hangDoi;
    private final ExecutorService executor;
    private final NotificationHandler handler;
    private final int soLuongWorker;
    private final int sucChuaHangDoi;
    private final Duration thoiGianChoGuiTacVu;
    private final Duration thoiGianChoDongLai;
    private final Duration thoiGianChoSauNgat;

    /**
     * Khóa riêng chỉ bảo vệ trạng thái vòng đời dịch vụ và bộ đếm Producer đang gửi.
     * Không giữ khóa này khi chờ hàng đợi đầy, khi chờ awaitTermination hoặc khi thực thi handler.
     */
    private final ReentrantLock khoaVongDoi = new ReentrantLock();
    private final Condition khongConProducerDangGui = khoaVongDoi.newCondition();
    private final Condition dongHoanTat = khoaVongDoi.newCondition();

    private volatile NotificationServiceState trangThai = NotificationServiceState.NEW;
    private int soTacVuDangGui = 0;
    private boolean daDungWorker = false;
    private boolean dangThucHienDong = false;
    private long soLuotDong = 0;

    /**
     * Khởi tạo dịch vụ với thời gian chờ gửi (1.000 ms) và thời gian chờ đóng (30 giây) mặc định.
     *
     * Tiền điều kiện:
     * - {@code handler} không được null.
     * - {@code soLuongWorker} và {@code sucChuaHangDoi} phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Hàng đợi và Thread Pool được khởi tạo ở trạng thái {@link NotificationServiceState#NEW}.
     *
     * @param handler thành phần thực hiện xử lý một thông báo
     * @param soLuongWorker số Worker xử lý song song
     * @param sucChuaHangDoi sức chứa tối đa của hàng đợi
     * @throws NullPointerException nếu {@code handler} là null
     * @throws IllegalArgumentException nếu {@code soLuongWorker} hoặc {@code sucChuaHangDoi} không lớn hơn 0
     */
    public BackgroundNotificationService(NotificationHandler handler, int soLuongWorker, int sucChuaHangDoi) {
        this(handler, soLuongWorker, sucChuaHangDoi, THOI_GIAN_CHO_GUI_MAC_DINH, THOI_GIAN_CHO_DONG_MAC_DINH);
    }

    /**
     * Khởi tạo dịch vụ với thời gian chờ gửi mặc định (1.000 ms) và thời gian chờ đóng tùy chỉnh.
     *
     * @param handler thành phần thực hiện xử lý một thông báo
     * @param soLuongWorker số Worker xử lý song song
     * @param sucChuaHangDoi sức chứa tối đa của hàng đợi
     * @param thoiGianChoDongLai thời gian tối đa chờ xử lý hết tác vụ tồn khi đóng dịch vụ
     * @throws NullPointerException nếu {@code handler} hoặc {@code thoiGianChoDongLai} là null
     * @throws IllegalArgumentException nếu tham số số lượng hoặc thời gian không lớn hơn 0
     */
    public BackgroundNotificationService(
            NotificationHandler handler,
            int soLuongWorker,
            int sucChuaHangDoi,
            Duration thoiGianChoDongLai) {
        this(handler, soLuongWorker, sucChuaHangDoi, THOI_GIAN_CHO_GUI_MAC_DINH, thoiGianChoDongLai);
    }

    /**
     * Khởi tạo dịch vụ với đầy đủ thông số cấu hình thời gian chờ gửi tác vụ và thời gian chờ đóng.
     *
     * @param handler thành phần thực hiện xử lý một thông báo
     * @param soLuongWorker số Worker xử lý song song (lớn hơn 0)
     * @param sucChuaHangDoi sức chứa tối đa của hàng đợi (lớn hơn 0)
     * @param thoiGianChoGuiTacVu thời gian chờ tối đa khi hàng đợi đầy trước khi từ chối tác vụ (lớn hơn 0)
     * @param thoiGianChoDongLai thời gian tối đa chờ xử lý hết tác vụ tồn khi đóng dịch vụ (lớn hơn 0)
     * @throws NullPointerException nếu bất kỳ đối tượng cấu hình nào là null
     * @throws IllegalArgumentException nếu số Worker, sức chứa hoặc thời gian chờ không lớn hơn 0
     */
    public BackgroundNotificationService(
            NotificationHandler handler,
            int soLuongWorker,
            int sucChuaHangDoi,
            Duration thoiGianChoGuiTacVu,
            Duration thoiGianChoDongLai) {
        this(
                handler,
                soLuongWorker,
                sucChuaHangDoi,
                thoiGianChoGuiTacVu,
                thoiGianChoDongLai,
                THOI_GIAN_CHO_SAU_NGAT_MAC_DINH,
                null);
    }

    /**
     * Constructor nội bộ gói phục vụ kiểm thử đơn vị/đồng thời có kiểm soát với ExecutorService tùy chỉnh.
     */
    BackgroundNotificationService(
            NotificationHandler handler,
            int soLuongWorker,
            int sucChuaHangDoi,
            Duration thoiGianChoGuiTacVu,
            Duration thoiGianChoDongLai,
            Duration thoiGianChoSauNgat,
            ExecutorService customExecutor) {
        this.handler = Objects.requireNonNull(handler, "Handler xử lý thông báo không được null!");
        if (soLuongWorker <= 0) {
            throw new IllegalArgumentException("Số lượng Worker phải lớn hơn 0!");
        }
        if (sucChuaHangDoi <= 0) {
            throw new IllegalArgumentException("Sức chứa hàng đợi phải lớn hơn 0!");
        }
        Objects.requireNonNull(thoiGianChoGuiTacVu, "Thời gian chờ gửi tác vụ không được null!");
        if (thoiGianChoGuiTacVu.isZero() || thoiGianChoGuiTacVu.isNegative()) {
            throw new IllegalArgumentException("Thời gian chờ gửi tác vụ phải lớn hơn 0!");
        }
        Objects.requireNonNull(thoiGianChoDongLai, "Thời gian chờ đóng dịch vụ không được null!");
        if (thoiGianChoDongLai.isZero() || thoiGianChoDongLai.isNegative()) {
            throw new IllegalArgumentException("Thời gian chờ đóng dịch vụ phải lớn hơn 0!");
        }
        Objects.requireNonNull(thoiGianChoSauNgat, "Thời gian chờ sau ngắt không được null!");
        if (thoiGianChoSauNgat.isZero() || thoiGianChoSauNgat.isNegative()) {
            throw new IllegalArgumentException("Thời gian chờ sau ngắt phải lớn hơn 0!");
        }

        this.soLuongWorker = soLuongWorker;
        this.sucChuaHangDoi = sucChuaHangDoi;
        this.thoiGianChoGuiTacVu = thoiGianChoGuiTacVu;
        this.thoiGianChoDongLai = thoiGianChoDongLai;
        this.thoiGianChoSauNgat = thoiGianChoSauNgat;
        this.hangDoi = new ArrayBlockingQueue<>(sucChuaHangDoi);
        this.executor = customExecutor != null
                ? customExecutor
                : Executors.newFixedThreadPool(soLuongWorker, taoThreadFactory());
    }

    /** Tạo luồng có tên rõ ràng (notification-worker-N) để dễ theo dõi khi chạy và kiểm thử. */
    private static ThreadFactory taoThreadFactory() {
        AtomicInteger dem = new AtomicInteger(1);
        return runnable -> new Thread(runnable, "notification-worker-" + dem.getAndIncrement());
    }

    /**
     * 1. Khởi động dịch vụ xử lý nền một cách nguyên tử với khóa vòng đời.
     *
     * Tiền điều kiện:
     * - Dịch vụ chưa chuyển sang trạng thái đóng ({@code SHUTTING_DOWN} hoặc {@code TERMINATED}).
     *
     * Hậu điều kiện:
     * - Nếu đang ở {@code NEW}, gửi đúng {@code soLuongWorker} vào {@code ExecutorService}
     *   rồi mới công bố trạng thái {@code RUNNING}.
     * - Gọi lặp lại hoặc nhiều luồng gọi đồng thời khi đang {@code RUNNING} không tạo thêm Worker.
     * - Nếu việc gửi Worker phát sinh lỗi ngoài dự kiến, dừng các Worker đã gửi và không báo {@code RUNNING}.
     *
     * @throws IllegalStateException nếu dịch vụ đang đóng hoặc đã đóng
     */
    public void khoiDong() {
        khoaVongDoi.lock();
        try {
            if (trangThai == NotificationServiceState.SHUTTING_DOWN
                    || trangThai == NotificationServiceState.TERMINATED) {
                throw new IllegalStateException("Dịch vụ thông báo đã đóng, không thể khởi động lại!");
            }
            if (trangThai == NotificationServiceState.RUNNING) {
                return;
            }
            try {
                for (int i = 0; i < soLuongWorker; i++) {
                    executor.execute(this::xuLyHangDoi);
                }
                trangThai = NotificationServiceState.RUNNING;
            } catch (RuntimeException ex) {
                trangThai = NotificationServiceState.SHUTTING_DOWN;
                daDungWorker = true;
                executor.shutdownNow();
                if (executor.isTerminated()) {
                    trangThai = NotificationServiceState.TERMINATED;
                }
                throw ex;
            }
        } finally {
            khoaVongDoi.unlock();
        }
    }

    /**
     * 2. Đưa một tác vụ thông báo vào hàng đợi.
     *
     * Tiền điều kiện:
     * - {@code task} không được null.
     * - Dịch vụ còn tiếp nhận tác vụ ({@code NEW} hoặc {@code RUNNING}).
     *
     * Hậu điều kiện:
     * - Nếu hàng đợi còn chỗ hoặc có chỗ trống trong thời gian chờ cấu hình
     *   (mặc định {@code 1000 ms}), tác vụ được tiếp nhận.
     * - Không giữ khóa vòng đời trong thời gian chờ hàng đợi đầy.
     * - Nếu hàng đợi vẫn đầy sau thời gian chờ cấu hình (mặc định {@code 1000 ms})
     *   hoặc toàn bộ Worker đã dừng trước khi tác vụ kịp vào hàng đợi, phương thức ném {@link IllegalStateException}.
     * - Nếu luồng gọi bị gián đoạn khi đang chờ, phương thức ném {@link InterruptedException}.
     *
     * @param task tác vụ thông báo cần xử lý
     * @throws NullPointerException nếu {@code task} là null
     * @throws IllegalStateException nếu dịch vụ đã ngừng nhận tác vụ hoặc hàng đợi vẫn đầy
     *         sau thời gian chờ cấu hình (mặc định 1000 ms)
     * @throws InterruptedException nếu luồng gọi bị gián đoạn trong lúc chờ đưa tác vụ vào hàng đợi
     */
    public void guiThongBao(NotificationTask task) throws InterruptedException {
        Objects.requireNonNull(task, "Tác vụ thông báo không được null!");

        khoaVongDoi.lock();
        try {
            if (trangThai != NotificationServiceState.NEW
                    && trangThai != NotificationServiceState.RUNNING) {
                throw new IllegalStateException("Dịch vụ thông báo đã đóng, không nhận thêm tác vụ!");
            }
            soTacVuDangGui++;
        } finally {
            khoaVongDoi.unlock();
        }

        boolean daThem = false;
        try {
            daThem = hangDoi.offer(task, thoiGianChoGuiTacVu.toMillis(), TimeUnit.MILLISECONDS);
            if (!daThem) {
                throw new IllegalStateException("Hàng đợi thông báo đã đầy, không thể tiếp nhận tác vụ!");
            }
        } finally {
            boolean biTuChoiSauKhiWorkerDung = false;
            khoaVongDoi.lock();
            try {
                if (daThem && daDungWorker && hangDoi.remove(task)) {
                    biTuChoiSauKhiWorkerDung = true;
                }
                soTacVuDangGui--;
                if (soTacVuDangGui == 0) {
                    khongConProducerDangGui.signalAll();
                }
            } finally {
                khoaVongDoi.unlock();
            }
            if (biTuChoiSauKhiWorkerDung) {
                throw new IllegalStateException("Dịch vụ thông báo đã đóng, không nhận thêm tác vụ!");
            }
        }
    }

    /**
     * 3. Vòng lặp công việc của mỗi Worker.
     */
    private void xuLyHangDoi() {
        try {
            while (!nenThoat()) {
                NotificationTask task = hangDoi.poll(CHU_KY_KIEM_TRA_MS, TimeUnit.MILLISECONDS);
                if (task != null) {
                    xuLyMotTacVu(task);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean nenThoat() {
        khoaVongDoi.lock();
        try {
            return trangThai != NotificationServiceState.NEW
                    && trangThai != NotificationServiceState.RUNNING
                    && soTacVuDangGui == 0
                    && hangDoi.isEmpty();
        } finally {
            khoaVongDoi.unlock();
        }
    }

    private void xuLyMotTacVu(NotificationTask task) {
        try {
            handler.xuLy(task);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(
                    Level.WARNING,
                    "Worker bị ngắt khi đang xử lý tác vụ {0} (loại={1}, hóa đơn={2}).",
                    new Object[] { task.getMaTacVu(), task.getLoaiThongBao(), task.getMaHoaDon() });
        } catch (Exception e) {
            LOGGER.log(
                    Level.SEVERE,
                    "Lỗi khi xử lý tác vụ thông báo " + task.getMaTacVu()
                            + " (loại=" + task.getLoaiThongBao()
                            + ", hóa đơn=" + task.getMaHoaDon() + ")",
                    e);
        }
    }

    /**
     * 4. Đóng dịch vụ an toàn (Graceful Shutdown có thời hạn).
     *
     * Hậu điều kiện:
     * - Chuyển trạng thái sang {@link NotificationServiceState#SHUTTING_DOWN} và ngừng nhận tác vụ mới.
     * - Nếu nhiều luồng gọi {@code dongLai()} cùng lúc, một luồng điều phối quá trình đóng,
     *   các luồng còn lại chờ cùng lượt đóng hoàn tất mà không gây xung đột.
     * - Nếu các Worker đã kết thúc hoàn toàn, trạng thái chuyển sang {@link NotificationServiceState#TERMINATED}.
     * - Nếu quá thời gian chờ và Worker vẫn không phản hồi với tín hiệu ngắt, ghi log {@code SEVERE}
     *   và giữ trạng thái {@link NotificationServiceState#SHUTTING_DOWN} (không báo {@code TERMINATED} giả tạo).
     */
    public void dongLai() {
        final boolean chuaKhoiDongWorker;
        khoaVongDoi.lock();
        try {
            if (trangThai == NotificationServiceState.TERMINATED) {
                return;
            }
            if (dangThucHienDong) {
                long luotCho = soLuotDong;
                while (dangThucHienDong && soLuotDong == luotCho) {
                    try {
                        dongHoanTat.await();
                    } catch (InterruptedException e) {
                        executor.shutdownNow();
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                return;
            }
            chuaKhoiDongWorker = (trangThai == NotificationServiceState.NEW);
            dangThucHienDong = true;
            soLuotDong++;
            trangThai = NotificationServiceState.SHUTTING_DOWN;
            executor.shutdown();
        } finally {
            khoaVongDoi.unlock();
        }

        try {
            if (chuaKhoiDongWorker) {
                dongDichVuChuaKhoiDong();
            } else {
                dongDichVuDaKhoiDong();
            }
        } finally {
            khoaVongDoi.lock();
            try {
                dangThucHienDong = false;
                dongHoanTat.signalAll();
            } finally {
                khoaVongDoi.unlock();
            }
        }
    }

    private void dongDichVuChuaKhoiDong() {
        khoaVongDoi.lock();
        try {
            daDungWorker = true;
        } finally {
            khoaVongDoi.unlock();
        }

        int soDaLoaiBo = rutTacVuConTon();
        choProducerDangGuiKetThuc();
        soDaLoaiBo += rutTacVuConTon();

        if (soDaLoaiBo > 0) {
            LOGGER.log(Level.WARNING, "Loại bỏ {0} tác vụ chưa được xử lý khi đóng dịch vụ.", soDaLoaiBo);
        }

        boolean daKetThuc = executor.isTerminated();
        if (!daKetThuc) {
            try {
                daKetThuc = executor.awaitTermination(thoiGianChoSauNgat.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                executor.shutdownNow();
                daKetThuc = executor.isTerminated();
                Thread.currentThread().interrupt();
            }
        }

        if (daKetThuc) {
            khoaVongDoi.lock();
            try {
                trangThai = NotificationServiceState.TERMINATED;
            } finally {
                khoaVongDoi.unlock();
            }
        }
    }

    private void dongDichVuDaKhoiDong() {
        boolean biNgatKhiCho = false;
        boolean daKetThuc = false;
        try {
            daKetThuc = executor.awaitTermination(thoiGianChoDongLai.toMillis(), TimeUnit.MILLISECONDS);
            if (!daKetThuc) {
                LOGGER.warning("Quá thời gian chờ đóng dịch vụ thông báo, dừng cưỡng bức các Worker còn hoạt động.");
                executor.shutdownNow();
                daKetThuc = executor.awaitTermination(thoiGianChoSauNgat.toMillis(), TimeUnit.MILLISECONDS);
                if (!daKetThuc) {
                    LOGGER.severe("Một số Worker không dừng sau khi bị ngắt; dịch vụ giữ trạng thái SHUTTING_DOWN.");
                }
            }
        } catch (InterruptedException e) {
            biNgatKhiCho = true;
            executor.shutdownNow();
            daKetThuc = executor.isTerminated();
            Thread.currentThread().interrupt();
        }

        khoaVongDoi.lock();
        try {
            daDungWorker = true;
        } finally {
            khoaVongDoi.unlock();
        }

        int soDaLoaiBo = rutTacVuConTon();
        if (!biNgatKhiCho) {
            choProducerDangGuiKetThuc();
            soDaLoaiBo += rutTacVuConTon();
        }
        if (soDaLoaiBo > 0) {
            LOGGER.log(Level.WARNING, "Loại bỏ {0} tác vụ chưa được xử lý khi đóng dịch vụ.", soDaLoaiBo);
        }

        if (daKetThuc || executor.isTerminated()) {
            khoaVongDoi.lock();
            try {
                trangThai = NotificationServiceState.TERMINATED;
            } finally {
                khoaVongDoi.unlock();
            }
        }
    }

    private void choProducerDangGuiKetThuc() {
        khoaVongDoi.lock();
        try {
            long nanosConLai = thoiGianChoGuiTacVu.toNanos();
            while (soTacVuDangGui > 0 && nanosConLai > 0) {
                nanosConLai = khongConProducerDangGui.awaitNanos(nanosConLai);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            khoaVongDoi.unlock();
        }
    }

    private int rutTacVuConTon() {
        List<NotificationTask> biLoaiBo = new ArrayList<>();
        hangDoi.drainTo(biLoaiBo);
        return biLoaiBo.size();
    }

    /**
     * 5. Kiểm tra dịch vụ còn tiếp nhận tác vụ mới hay không.
     *
     * @return {@code true} khi dịch vụ đang ở {@code NEW} hoặc {@code RUNNING}
     */
    public boolean isDangNhanTacVu() {
        NotificationServiceState hienTai = trangThai;
        return hienTai == NotificationServiceState.NEW || hienTai == NotificationServiceState.RUNNING;
    }

    /**
     * Lấy trạng thái vòng đời hiện tại của dịch vụ thông báo.
     *
     * @return trạng thái {@link NotificationServiceState} hiện tại
     */
    public NotificationServiceState getTrangThai() {
        return trangThai;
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

    /**
     * Lấy sức chứa tối đa của hàng đợi đã cấu hình.
     *
     * @return sức chứa hàng đợi
     */
    public int getSucChuaHangDoi() {
        return sucChuaHangDoi;
    }

    /**
     * Lấy thời gian chờ tối đa khi đưa tác vụ vào hàng đợi đầy.
     *
     * @return thời gian chờ gửi tác vụ
     */
    public Duration getThoiGianChoGuiTacVu() {
        return thoiGianChoGuiTacVu;
    }

    /**
     * Lấy thời gian tối đa chờ xử lý hết hàng đợi khi đóng dịch vụ.
     *
     * @return thời gian chờ đóng dịch vụ
     */
    public Duration getThoiGianChoDongLai() {
        return thoiGianChoDongLai;
    }
}
