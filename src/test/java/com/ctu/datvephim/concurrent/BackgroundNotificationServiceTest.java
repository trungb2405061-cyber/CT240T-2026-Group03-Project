package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Kiểm thử BackgroundNotificationService (32 tình huống theo sheet BackgroundNotificationService).
 *
 * Các bài kiểm thử đa luồng không dùng Thread.sleep() để chờ kết quả: dùng CountDownLatch,
 * Future.get(timeout) và các cơ chế chờ có thời hạn để tránh test bị treo.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BackgroundNotificationService Unit Test")
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class BackgroundNotificationServiceTest {

    private static final int GIAY_CHO = 10;

    @Mock
    private NotificationHandler handlerGia;

    private final List<BackgroundNotificationService> dichVuDaTao = new ArrayList<>();
    private final List<GhiNhanHandler> handlerDaTao = new ArrayList<>();

    /** Nhả mọi handler đang bị chặn rồi đóng các dịch vụ đã tạo để không rò rỉ luồng giữa các test. */
    @AfterEach
    void donDep() {
        handlerDaTao.forEach(GhiNhanHandler::moCong);
        dichVuDaTao.forEach(BackgroundNotificationService::dongLai);
        dichVuDaTao.clear();
        handlerDaTao.clear();
    }

    // ===================== HÀM HỖ TRỢ =====================

    private NotificationTask taoTask(String ma) {
        return new NotificationTask(ma, NotificationType.DAT_VE_THANH_CONG, "HD-" + ma,
                "khachhang@gmail.com", "Bạn đã đặt vé thành công!");
    }

    private GhiNhanHandler taoHandler(int soTacVuCanHoanTat) {
        GhiNhanHandler h = new GhiNhanHandler(soTacVuCanHoanTat);
        handlerDaTao.add(h);
        return h;
    }

    private BackgroundNotificationService taoDichVu(NotificationHandler h, int soWorker, int sucChua) {
        return taoDichVu(h, soWorker, sucChua, Duration.ofSeconds(GIAY_CHO));
    }

    private BackgroundNotificationService taoDichVu(NotificationHandler h, int soWorker, int sucChua,
            Duration thoiGianCho) {
        BackgroundNotificationService s = new BackgroundNotificationService(h, soWorker, sucChua, thoiGianCho);
        dichVuDaTao.add(s);
        return s;
    }

    private void choHoanTat(GhiNhanHandler h) throws InterruptedException {
        assertTrue(h.hoanTat.await(GIAY_CHO, TimeUnit.SECONDS), "Quá thời gian chờ các tác vụ được xử lý");
    }

    /**
     * Handler ghi nhận việc xử lý: mã tác vụ đã xử lý, tên luồng, số lần xử lý, số lần trùng.
     * Có thể cấu hình chặn Worker, bắt các Worker phải gặp nhau (chứng minh chạy đồng thời) hoặc giả lập lỗi.
     */
    private static class GhiNhanHandler implements NotificationHandler {
        final Set<String> daXuLy = ConcurrentHashMap.newKeySet();
        final Set<String> tenLuong = ConcurrentHashMap.newKeySet();
        final Set<String> maLoiRuntime = ConcurrentHashMap.newKeySet();
        final Set<String> maLoiKiemTra = ConcurrentHashMap.newKeySet();
        final AtomicInteger tongLanXuLy = new AtomicInteger();
        final AtomicInteger soLanTrung = new AtomicInteger();
        final AtomicInteger soLanDen = new AtomicInteger();
        final AtomicInteger loiGapNhau = new AtomicInteger();
        final CountDownLatch hoanTat;
        final CountDownLatch daBatDau = new CountDownLatch(1);
        final CountDownLatch biNgat = new CountDownLatch(1);
        final CountDownLatch cong = new CountDownLatch(1);
        volatile boolean chanCong = false;
        volatile int soCanGap = 0;
        volatile CountDownLatch gapNhau = new CountDownLatch(0);

        GhiNhanHandler(int soTacVuCanHoanTat) {
            this.hoanTat = new CountDownLatch(soTacVuCanHoanTat);
        }

        GhiNhanHandler chan() {
            chanCong = true;
            return this;
        }

        void moCong() {
            cong.countDown();
        }

        /** Các tác vụ đầu tiên phải đồng thời có mặt trong handler thì mới vượt qua được điểm hẹn. */
        GhiNhanHandler yeuCauGapNhau(int soLuong) {
            soCanGap = soLuong;
            gapNhau = new CountDownLatch(soLuong);
            return this;
        }

        @Override
        public void xuLy(NotificationTask task) throws Exception {
            tenLuong.add(Thread.currentThread().getName());
            daBatDau.countDown();
            try {
                if (soLanDen.incrementAndGet() <= soCanGap) {
                    gapNhau.countDown();
                    if (!gapNhau.await(GIAY_CHO, TimeUnit.SECONDS))
                        loiGapNhau.incrementAndGet();
                }
                if (chanCong)
                    cong.await();
                String ma = task.getMaTacVu();
                if (maLoiRuntime.contains(ma))
                    throw new IllegalStateException("Lỗi giả lập khi xử lý " + ma);
                if (maLoiKiemTra.contains(ma))
                    throw new IOException("Lỗi kiểm tra giả lập khi xử lý " + ma);
                if (!daXuLy.add(ma))
                    soLanTrung.incrementAndGet();
                tongLanXuLy.incrementAndGet();
                hoanTat.countDown();
            } catch (InterruptedException e) {
                biNgat.countDown();
                throw e;
            }
        }
    }

    // ===================== 0. CONSTRUCTOR =====================

    @Test
    @DisplayName("0.1 Khởi tạo với số Worker và sức chứa hợp lệ")
    void testConstructor_HopLe_KhoiTaoThanhCong() {
        // Arrange: handlerGia là mock được Mockito tạo sẵn

        // Act
        BackgroundNotificationService service = taoDichVu(handlerGia, 3, 100);

        // Assert
        assertEquals(3, service.getSoLuongWorker());
        assertTrue(service.isDangNhanTacVu());
        assertEquals(0, service.demSoTacVuDangCho());
    }

    @Test
    @DisplayName("0.2 Handler null")
    void testConstructor_HandlerNull_NemNullPointerException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(NullPointerException.class, () -> new BackgroundNotificationService(null, 3, 100));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    @DisplayName("0.3 Số Worker bằng 0 hoặc âm")
    void testConstructor_SoWorkerKhongHopLe_NemIllegalArgumentException(int soWorker) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> new BackgroundNotificationService(handlerGia, soWorker, 100));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    @DisplayName("0.4 Sức chứa hàng đợi bằng 0 hoặc âm")
    void testConstructor_SucChuaKhongHopLe_NemIllegalArgumentException(int sucChua) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> new BackgroundNotificationService(handlerGia, 3, sucChua));
    }

    @Test
    @DisplayName("0.5 Số Worker và sức chứa nhỏ nhất hợp lệ (dữ liệu biên)")
    void testConstructor_GiaTriNhoNhat_KhoiTaoThanhCong() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 1);

        // Assert
        assertEquals(1, service.getSoLuongWorker());
        assertTrue(service.isDangNhanTacVu());
    }

    @Test
    @DisplayName("0.6 Thời gian chờ đóng dịch vụ null")
    void testConstructor_ThoiGianChoNull_NemNullPointerException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(NullPointerException.class, () -> new BackgroundNotificationService(handlerGia, 3, 100, null));
    }

    @Test
    @DisplayName("0.7 Thời gian chờ đóng dịch vụ bằng 0 hoặc âm")
    void testConstructor_ThoiGianChoKhongHopLe_NemIllegalArgumentException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> new BackgroundNotificationService(handlerGia, 3, 100, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new BackgroundNotificationService(handlerGia, 3, 100, Duration.ofSeconds(-1)));
    }

    // ===================== 1. khoiDong() =====================

    @Test
    @DisplayName("1.1 Khởi động dịch vụ, Worker xử lý được tác vụ")
    void testKhoiDong_HopLe_WorkerXuLyTacVu() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(1);
        BackgroundNotificationService service = taoDichVu(handler, 2, 10);

        // Act
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        choHoanTat(handler);

        // Assert
        assertTrue(service.isDangNhanTacVu());
        assertTrue(handler.daXuLy.contains("T1"));
        handler.tenLuong.forEach(ten -> assertTrue(ten.startsWith("notification-worker-")));
    }

    @Test
    @DisplayName("1.2 Gọi khoiDong() nhiều lần không tạo thêm Worker")
    void testKhoiDong_GoiNhieuLan_KhongTaoThemWorker() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(30);
        BackgroundNotificationService service = taoDichVu(handler, 2, 50);

        // Act
        service.khoiDong();
        service.khoiDong();
        service.khoiDong();
        for (int i = 1; i <= 30; i++)
            service.guiThongBao(taoTask("T" + i));
        choHoanTat(handler);

        // Assert
        assertEquals(30, handler.tongLanXuLy.get());
        assertTrue(handler.tenLuong.size() <= 2, "Chỉ được có tối đa 2 Worker, thực tế: " + handler.tenLuong);
    }

    @Test
    @DisplayName("1.3 Khởi động lại sau khi đã đóng")
    void testKhoiDong_SauKhiDongLai_NemIllegalStateException() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 2, 10);
        service.khoiDong();
        service.dongLai();

        // Act & Assert
        assertThrows(IllegalStateException.class, service::khoiDong);
    }

    @Test
    @DisplayName("1.4 Tác vụ gửi trước khi khởi động được xử lý sau khi khởi động")
    void testKhoiDong_TacVuGuiTruoc_DuocXuLySau() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(3);
        BackgroundNotificationService service = taoDichVu(handler, 2, 10);
        service.guiThongBao(taoTask("T1"));
        service.guiThongBao(taoTask("T2"));
        service.guiThongBao(taoTask("T3"));
        assertEquals(3, service.demSoTacVuDangCho());
        assertEquals(0, handler.tongLanXuLy.get());

        // Act
        service.khoiDong();
        choHoanTat(handler);

        // Assert
        assertEquals(3, handler.tongLanXuLy.get());
        assertEquals(0, service.demSoTacVuDangCho());
    }

    // ===================== 2. guiThongBao() =====================

    @Test
    @DisplayName("2.1 Đưa một tác vụ vào hàng đợi (TC04)")
    void testGuiThongBao_MotTacVu_DuocXuLy() throws Exception {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 10);
        NotificationTask task = taoTask("T1");
        service.khoiDong();

        // Act
        service.guiThongBao(task);

        // Assert
        verify(handlerGia, timeout(GIAY_CHO * 1000L)).xuLy(task);
    }

    @Test
    @DisplayName("2.2 Đưa nhiều tác vụ vào hàng đợi (TC05)")
    void testGuiThongBao_NhieuTacVu_TatCaDuocXuLy() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(10);
        BackgroundNotificationService service = taoDichVu(handler, 2, 20);
        service.khoiDong();

        // Act
        for (int i = 1; i <= 10; i++)
            service.guiThongBao(taoTask("T" + i));
        choHoanTat(handler);

        // Assert
        assertEquals(10, handler.tongLanXuLy.get());
        assertEquals(10, handler.daXuLy.size());
        assertEquals(0, handler.soLanTrung.get());
    }

    @Test
    @DisplayName("2.3 Nhiều Producer cùng đưa tác vụ vào hàng đợi (TC06)")
    void testGuiThongBao_NhieuProducer_KhongMatTacVu() throws Exception {
        // Arrange
        int soProducer = 5;
        int soTacVuMoiProducer = 20;
        GhiNhanHandler handler = taoHandler(soProducer * soTacVuMoiProducer);
        BackgroundNotificationService service = taoDichVu(handler, 3, 10);
        service.khoiDong();
        ExecutorService producers = Executors.newFixedThreadPool(soProducer);
        CountDownLatch batDauCung = new CountDownLatch(1);
        List<Future<Void>> ketQuaGui = new ArrayList<>();

        try {
            // Act
            for (int p = 1; p <= soProducer; p++) {
                final int maProducer = p;
                Callable<Void> viecGui = () -> {
                    batDauCung.await();
                    for (int i = 1; i <= soTacVuMoiProducer; i++)
                        service.guiThongBao(taoTask("P" + maProducer + "-" + i));
                    return null;
                };
                ketQuaGui.add(producers.submit(viecGui));
            }
            batDauCung.countDown();
            for (Future<Void> f : ketQuaGui)
                f.get(GIAY_CHO, TimeUnit.SECONDS);
            choHoanTat(handler);

            // Assert
            assertEquals(soProducer * soTacVuMoiProducer, handler.tongLanXuLy.get());
            assertEquals(soProducer * soTacVuMoiProducer, handler.daXuLy.size());
            assertEquals(0, handler.soLanTrung.get());
        } finally {
            producers.shutdownNow();
        }
    }

    @Test
    @DisplayName("2.4 Tác vụ null")
    void testGuiThongBao_TacVuNull_NemNullPointerException() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 10);

        // Act & Assert
        assertThrows(NullPointerException.class, () -> service.guiThongBao(null));
        assertEquals(0, service.demSoTacVuDangCho());
    }

    @Test
    @DisplayName("2.5 Gửi tác vụ sau khi dịch vụ đã đóng")
    void testGuiThongBao_SauKhiDongLai_NemIllegalStateException() {
        // Arrange
        GhiNhanHandler handler = taoHandler(1);
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();
        service.dongLai();

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> service.guiThongBao(taoTask("T1")));
        assertEquals(0, service.demSoTacVuDangCho());
        assertEquals(0, handler.tongLanXuLy.get());
    }

    @Test
    @DisplayName("2.6 Hàng đợi đầy thì put() chờ đến khi có chỗ trống")
    void testGuiThongBao_HangDoiDay_ChoDenKhiCoCho() throws Exception {
        // Arrange: 1 Worker bị chặn ở T1, hàng đợi (sức chứa 1) chứa T2
        GhiNhanHandler handler = taoHandler(3).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 1);
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));
        service.guiThongBao(taoTask("T2"));
        ExecutorService producer = Executors.newSingleThreadExecutor();

        try {
            // Act: T3 phải chờ vì hàng đợi đã đầy
            Future<?> viecGuiT3 = producer.submit(() -> {
                service.guiThongBao(taoTask("T3"));
                return null;
            });

            // Assert: còn bị chặn, sau khi Worker được nhả thì hoàn tất
            assertThrows(TimeoutException.class, () -> viecGuiT3.get(300, TimeUnit.MILLISECONDS));
            assertEquals(1, service.demSoTacVuDangCho());
            handler.moCong();
            viecGuiT3.get(GIAY_CHO, TimeUnit.SECONDS);
            choHoanTat(handler);
            assertEquals(3, handler.tongLanXuLy.get());
        } finally {
            producer.shutdownNow();
        }
    }

    @Test
    @DisplayName("2.7 Producer bị ngắt khi đang chờ hàng đợi, dịch vụ vẫn đóng được")
    void testGuiThongBao_ProducerBiNgat_NemInterruptedExceptionVaDongDuoc() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(2).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 1);
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));
        service.guiThongBao(taoTask("T2"));
        CountDownLatch biNgatKhiGui = new CountDownLatch(1);
        Thread producer = new Thread(() -> {
            try {
                service.guiThongBao(taoTask("T3"));
            } catch (InterruptedException e) {
                biNgatKhiGui.countDown();
            }
        });

        // Act
        producer.start();
        producer.interrupt();
        producer.join(GIAY_CHO * 1000L);
        handler.moCong();

        // Assert: Producer nhận InterruptedException; đóng dịch vụ không bị treo vì bộ đếm "đang gửi" đã giảm
        assertTrue(biNgatKhiGui.await(GIAY_CHO, TimeUnit.SECONDS));
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> service.dongLai());
        assertEquals(2, handler.tongLanXuLy.get());
        assertFalse(handler.daXuLy.contains("T3"));
    }

    @Test
    @DisplayName("2.8 100 tác vụ với 3 Worker: không mất, không trùng, xử lý đồng thời")
    void testGuiThongBao_100TacVu3Worker_DuVaKhongTrung() throws Exception {
        // Arrange: 3 tác vụ đầu phải đồng thời có mặt trong handler mới vượt qua điểm hẹn
        GhiNhanHandler handler = taoHandler(100).yeuCauGapNhau(3);
        BackgroundNotificationService service = taoDichVu(handler, 3, 10);
        service.khoiDong();

        // Act
        for (int i = 1; i <= 100; i++)
            service.guiThongBao(taoTask("TASK" + i));
        choHoanTat(handler);

        // Assert
        assertEquals(100, handler.tongLanXuLy.get(), "Tổng số tác vụ được xử lý");
        assertEquals(100, handler.daXuLy.size(), "Không bị mất tác vụ");
        assertEquals(0, handler.soLanTrung.get(), "Không bị xử lý trùng tác vụ");
        assertEquals(0, handler.loiGapNhau.get(), "3 Worker phải xử lý đồng thời");
        assertEquals(3, handler.tenLuong.size(), "Cả 3 Worker đều tham gia: " + handler.tenLuong);
    }

    // ===================== 3. xuLyHangDoi() (private, kiểm thử gián tiếp) =====================

    @Test
    @DisplayName("3.1 Nhiều Worker cùng xử lý tác vụ (TC07)")
    void testXuLyHangDoi_NhieuWorker_XuLyDongThoi() throws Exception {
        // Arrange: cả 3 tác vụ phải ở trong handler cùng lúc mới qua được điểm hẹn
        GhiNhanHandler handler = taoHandler(3).yeuCauGapNhau(3);
        BackgroundNotificationService service = taoDichVu(handler, 3, 10);
        service.khoiDong();

        // Act
        service.guiThongBao(taoTask("T1"));
        service.guiThongBao(taoTask("T2"));
        service.guiThongBao(taoTask("T3"));
        choHoanTat(handler);

        // Assert
        assertEquals(0, handler.loiGapNhau.get());
        assertEquals(3, handler.tenLuong.size());
        assertEquals(3, handler.tongLanXuLy.get());
    }

    @Test
    @DisplayName("3.2 Một tác vụ ném RuntimeException, Worker vẫn xử lý tác vụ tiếp theo (TC08)")
    void testXuLyHangDoi_TacVuLoiRuntime_WorkerVanHoatDong() throws Exception {
        // Arrange: chỉ 1 Worker để chứng minh chính Worker đó tiếp tục sau lỗi
        GhiNhanHandler handler = taoHandler(2);
        handler.maLoiRuntime.add("LOI");
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();

        // Act
        service.guiThongBao(taoTask("LOI"));
        service.guiThongBao(taoTask("OK1"));
        service.guiThongBao(taoTask("OK2"));
        choHoanTat(handler);

        // Assert
        assertTrue(handler.daXuLy.contains("OK1"));
        assertTrue(handler.daXuLy.contains("OK2"));
        assertFalse(handler.daXuLy.contains("LOI"));
        assertEquals(1, handler.tenLuong.size());
    }

    @Test
    @DisplayName("3.3 Một tác vụ ném Exception kiểm tra (checked), Worker vẫn xử lý tác vụ tiếp theo")
    void testXuLyHangDoi_TacVuLoiChecked_WorkerVanHoatDong() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(2);
        handler.maLoiKiemTra.add("LOI");
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();

        // Act
        service.guiThongBao(taoTask("LOI"));
        service.guiThongBao(taoTask("OK1"));
        service.guiThongBao(taoTask("OK2"));
        choHoanTat(handler);

        // Assert
        assertTrue(handler.daXuLy.contains("OK1"));
        assertTrue(handler.daXuLy.contains("OK2"));
        assertFalse(handler.daXuLy.contains("LOI"));
    }

    // ===================== 4. dongLai() =====================

    @Test
    @DisplayName("4.1 Đóng dịch vụ khi còn tác vụ chờ: ngừng nhận mới, xử lý hết tác vụ đã nhận (TC09)")
    void testDongLai_ConTacVuCho_XuLyHetTacVuDaNhan() throws Exception {
        // Arrange: Worker bị chặn ở T1, 4 tác vụ còn lại nằm trong hàng đợi
        GhiNhanHandler handler = taoHandler(5).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));
        for (int i = 2; i <= 5; i++)
            service.guiThongBao(taoTask("T" + i));
        assertEquals(4, service.demSoTacVuDangCho());
        ExecutorService nguoiDong = Executors.newSingleThreadExecutor();

        try {
            // Act: đóng dịch vụ ở luồng khác (dongLai() chờ Worker xử lý hết nên sẽ bị chặn)
            CompletableFuture<Void> viecDong = CompletableFuture.runAsync(service::dongLai, nguoiDong);
            long hanChot = System.nanoTime() + TimeUnit.SECONDS.toNanos(GIAY_CHO);
            while (service.isDangNhanTacVu() && System.nanoTime() < hanChot)
                Thread.yield();

            // Assert: đã ngừng nhận tác vụ mới, nhưng 5 tác vụ đã nhận vẫn được xử lý
            assertFalse(service.isDangNhanTacVu());
            assertThrows(IllegalStateException.class, () -> service.guiThongBao(taoTask("MOI")));
            handler.moCong();
            viecDong.get(GIAY_CHO, TimeUnit.SECONDS);
            assertEquals(5, handler.tongLanXuLy.get());
            assertEquals(5, handler.daXuLy.size());
            assertEquals(0, service.demSoTacVuDangCho());
        } finally {
            nguoiDong.shutdownNow();
        }
    }

    @Test
    @DisplayName("4.2 Đóng dịch vụ khi không còn tác vụ nào")
    void testDongLai_KhongConTacVu_DongNhanh() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 3, 10);
        service.khoiDong();

        // Act
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> service.dongLai());

        // Assert
        assertFalse(service.isDangNhanTacVu());
        assertEquals(0, service.demSoTacVuDangCho());
    }

    @Test
    @DisplayName("4.3 Gọi dongLai() nhiều lần")
    void testDongLai_GoiNhieuLan_KhongPhatSinhLoi() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 2, 10);
        service.khoiDong();

        // Act & Assert
        assertDoesNotThrow(() -> {
            service.dongLai();
            service.dongLai();
            service.dongLai();
        });
        assertFalse(service.isDangNhanTacVu());
    }

    @Test
    @DisplayName("4.4 Quá thời gian chờ thì dừng cưỡng bức các Worker còn hoạt động")
    void testDongLai_QuaThoiGianCho_NgatWorker() throws Exception {
        // Arrange: handler chặn mãi, thời gian chờ đóng chỉ 200ms
        GhiNhanHandler handler = taoHandler(1).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 10, Duration.ofMillis(200));
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));

        // Act: dongLai() phải trả về (không treo) nhờ shutdownNow()
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> service.dongLai());

        // Assert
        assertTrue(handler.biNgat.await(GIAY_CHO, TimeUnit.SECONDS), "Worker phải bị ngắt");
        assertEquals(0, handler.tongLanXuLy.get());
        assertFalse(service.isDangNhanTacVu());
    }

    @Test
    @DisplayName("4.5 Luồng gọi dongLai() bị ngắt: dừng Worker và khôi phục cờ ngắt")
    void testDongLai_LuongGoiBiNgat_KhoiPhucCoNgat() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(1).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));
        Thread.currentThread().interrupt();

        // Act
        service.dongLai();

        // Assert: Thread.interrupted() đồng thời xóa cờ ngắt để không ảnh hưởng test khác
        assertTrue(Thread.interrupted(), "Cờ ngắt của luồng gọi phải được khôi phục");
        assertTrue(handler.biNgat.await(GIAY_CHO, TimeUnit.SECONDS), "Worker phải bị dừng ngay");
    }

    @Test
    @DisplayName("4.6 Đóng khi chưa khởi động: tác vụ đang chờ bị loại bỏ")
    void testDongLai_ChuaKhoiDong_LoaiBoTacVuCho() throws Exception {
        // Arrange
        GhiNhanHandler handler = taoHandler(3);
        BackgroundNotificationService service = taoDichVu(handler, 2, 10);
        service.guiThongBao(taoTask("T1"));
        service.guiThongBao(taoTask("T2"));
        service.guiThongBao(taoTask("T3"));

        // Act
        service.dongLai();

        // Assert
        assertFalse(service.isDangNhanTacVu());
        assertEquals(0, service.demSoTacVuDangCho());
        assertEquals(0, handler.tongLanXuLy.get());
    }

    // ===================== 5. isDangNhanTacVu() =====================

    @Test
    @DisplayName("5.1 Dịch vụ mới tạo đang nhận tác vụ")
    void testIsDangNhanTacVu_MoiTao_TraVeTrue() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 10);

        // Act
        boolean ketQua = service.isDangNhanTacVu();

        // Assert
        assertTrue(ketQua);
    }

    @Test
    @DisplayName("5.2 Dịch vụ đã đóng không nhận tác vụ")
    void testIsDangNhanTacVu_SauKhiDongLai_TraVeFalse() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 10);
        service.dongLai();

        // Act
        boolean ketQua = service.isDangNhanTacVu();

        // Assert
        assertFalse(ketQua);
    }

    // ===================== 6. demSoTacVuDangCho() =====================

    @Test
    @DisplayName("6.1 Hàng đợi rỗng khi mới tạo")
    void testDemSoTacVuDangCho_MoiTao_TraVe0() {
        // Arrange
        BackgroundNotificationService service = taoDichVu(handlerGia, 1, 10);

        // Act
        int soTacVu = service.demSoTacVuDangCho();

        // Assert
        assertEquals(0, soTacVu);
    }

    @Test
    @DisplayName("6.2 Đếm đúng số tác vụ đang chờ khi Worker bị chặn")
    void testDemSoTacVuDangCho_WorkerBiChan_DemDungTacVuCho() throws Exception {
        // Arrange: Worker bị chặn ở T1 nên T2, T3 nằm lại trong hàng đợi
        GhiNhanHandler handler = taoHandler(3).chan();
        BackgroundNotificationService service = taoDichVu(handler, 1, 10);
        service.khoiDong();
        service.guiThongBao(taoTask("T1"));
        assertTrue(handler.daBatDau.await(GIAY_CHO, TimeUnit.SECONDS));
        service.guiThongBao(taoTask("T2"));
        service.guiThongBao(taoTask("T3"));

        // Act
        int soTacVu = service.demSoTacVuDangCho();

        // Assert
        assertEquals(2, soTacVu);
    }
}
