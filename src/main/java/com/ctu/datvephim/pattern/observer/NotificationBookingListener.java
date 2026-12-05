package com.ctu.datvephim.pattern.observer;

import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;

/**
 * Listener chuyển sự kiện đặt/hủy vé thành tác vụ thông báo và đưa vào dịch vụ nền.
 *
 * Phối hợp hai thành phần có sẵn:
 * - Factory Method (NotificationTaskCreator): tạo NotificationTask phù hợp với loại sự kiện.
 * - BackgroundNotificationService: nhận tác vụ vào hàng đợi để Worker gửi ở luồng nền.
 *
 * Mọi lỗi phát sinh khi tạo hoặc gửi tác vụ đều được xử lý tại đây (ghi log),
 * không ném ra ngoài, để không ảnh hưởng đến kết quả đặt/hủy vé đã thành công.
 * 
 * Listener sử dụng Creator phù hợp để tạo NotificationTask và chuyển tác vụ cho dịch vụ xử lý nền.
 *
 * Quá trình xử lý thông báo diễn ra trên Worker,
 * nhưng việc gửi tác vụ vào hàng đợi có thể phải chờ trong giới hạn thời gian cấu hình khi hàng đợi đầy.
 */
public class NotificationBookingListener implements BookingEventListener {

    private static final Logger LOGGER = Logger.getLogger(NotificationBookingListener.class.getName());

    private final BackgroundNotificationService notificationService;
    private final Map<NotificationType, NotificationTaskCreator> creators;

    /**
     * Khởi tạo Listener.
     *
     * Tiền điều kiện:
     * - Dịch vụ thông báo nền và bảng Creator không được null.
     * - Bảng Creator không chứa khóa hoặc giá trị null.
     *
     * Hậu điều kiện:
     * - Listener giữ một bản sao bất biến của bảng Creator, nên việc sửa bảng gốc
     *   từ bên ngoài không ảnh hưởng đến Listener.
     *
     * @param notificationService dịch vụ nhận tác vụ thông báo
     * @param creators bảng tra cứu: loại thông báo -> Creator tương ứng
     * @throws NullPointerException nếu một tham số (hoặc phần tử của bảng) là null
     */
    public NotificationBookingListener(BackgroundNotificationService notificationService,
                                       Map<NotificationType, NotificationTaskCreator> creators) {
        this.notificationService = Objects.requireNonNull(notificationService,
                "Dịch vụ thông báo không được null!");
        this.creators = Map.copyOf(Objects.requireNonNull(creators, "Bảng Creator không được null!"));
    }

    /**
     * Nhận sự kiện, tạo NotificationTask bằng Creator tương ứng rồi đưa vào dịch vụ nền.
     *
     * Tiền điều kiện:
     * - Sự kiện không được null.
     *
     * Hậu điều kiện:
     * - Nếu có Creator cho loại sự kiện và hàng đợi nhận được: một NotificationTask được gửi vào dịch vụ nền.
     * - Nếu chưa cấu hình Creator, hàng đợi đầy hoặc có lỗi khác: ghi log, không ném ngoại lệ.
     * - Nếu luồng bị ngắt: cờ ngắt được khôi phục để mã gọi phía trên còn biết.
     *
     * @param event sự kiện đặt/hủy vé
     * @throws NullPointerException nếu event là null
     */
    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(event, "Sự kiện không được null!");

        NotificationTaskCreator creator = creators.get(event.getLoaiSuKien());
        if (creator == null) {
            LOGGER.log(Level.WARNING, "Chưa cấu hình Creator cho sự kiện {0}, bỏ qua việc gửi thông báo.",
                    event.getLoaiSuKien());
            return;
        }

        try {
            NotificationTask task = creator.taoTask(event.getMaHoaDon(), event.getEmailNguoiNhan());
            notificationService.guiThongBao(task);
        } catch (InterruptedException e) {
            // Khôi phục cờ ngắt: không "nuốt" tín hiệu dừng của luồng hiện tại.
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Luồng bị gián đoạn khi gửi thông báo cho hóa đơn {0}.",
                    event.getMaHoaDon());
        } catch (RuntimeException e) {
            // Ví dụ: hàng đợi đầy, dịch vụ đã đóng, dữ liệu tạo tác vụ không hợp lệ.
            LOGGER.log(Level.WARNING, "Không thể tạo hoặc gửi thông báo cho hóa đơn: " + event.getMaHoaDon(), e);
        }
    }
}
