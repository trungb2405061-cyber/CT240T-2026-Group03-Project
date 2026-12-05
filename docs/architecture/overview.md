# Kiến trúc hệ thống đặt vé xem phim

## 1. Tổng quan

Hệ thống sử dụng kiến trúc Monolithic phân tầng, trong đó frontend và backend được phục vụ từ cùng một ứng dụng Spring Boot.

Nghiệp vụ cốt lõi được xây dựng bằng Java Core. Spring Boot đảm nhiệm việc tích hợp các thành phần, cung cấp REST API, xác thực và phân quyền.

Dữ liệu được lưu trong bộ nhớ thông qua Generic Repository. Toàn bộ ứng dụng được thiết kế để hoạt động trong một JVM.

## 2. Sơ đồ kiến trúc tổng thể

```mermaid
flowchart TD
    UI["Frontend - HTML / CSS / JavaScript"]
    SEC["Spring Security"]
    CTRL["REST Controller / DTO"]
    SVC["Java Core - Service"]
    REPO["IGenericRepository / InMemoryRepository"]
    MODEL["Domain Model"]

    UI <-->|"HTTP / JSON / Bearer Token"| SEC
    SEC --> CTRL
    CTRL --> SVC
    SVC --> REPO
    REPO --> MODEL

    SVC --> LOCK["Coordinator / Lock Managers"]
    SVC --> SNAP["Snapshot / Rollback"]
    SVC --> STR["Strategy"]
    SVC --> OBS["Observer"]
    OBS --> FACT["Factory Method"]
    FACT --> Q["ArrayBlockingQueue"]
    Q --> W["Notification Workers"]
    W --> LOG["ConsoleNotificationHandler"]
```

## 3. Các thành phần nghiệp vụ

### Model

Biểu diễn các đối tượng người dùng, phim, thể loại, phòng chiếu, ghế, suất chiếu, hóa đơn, vé và đánh giá.

### Repository

IGenericRepository<T, ID> định nghĩa hợp đồng lưu trữ và truy xuất dữ liệu.

InMemoryRepository triển khai hợp đồng bằng ConcurrentHashMap. Các thao tác trên từng mã định danh sử dụng các phương thức đồng thời của Collection.

Repository không cung cấp giao dịch nguyên tử cho một nghiệp vụ gồm nhiều thao tác trên nhiều đối tượng.

### Service

- AuthService: quản lý tài khoản và xác thực.
- MovieService: quản lý và tra cứu phim.
- PhongChieuService: quản lý phòng chiếu và ghế.
- SuatChieuService: quản lý và tra cứu suất chiếu.
- BookingService: xử lý đặt vé, hủy đơn và truy xuất lịch sử.
- DanhGiaService: quản lý đánh giá và thống kê điểm phim.

### Controller và DTO

Controller tiếp nhận yêu cầu HTTP, kiểm tra dữ liệu, gọi Service và chuyển đổi kết quả thành Response DTO.

DTO giúp tách cấu trúc dữ liệu trao đổi qua REST API khỏi các Model nghiệp vụ.

GlobalExceptionHandler chuẩn hóa phản hồi lỗi của hệ thống.

## 4. Bảo mật

Ứng dụng sử dụng Spring Security với cơ chế Bearer Token và cấu hình stateless.

Mật khẩu được bảo vệ bằng PBKDF2. Token phiên có thời hạn và gắn với phiên bản xác thực của tài khoản.

Quyền truy cập được phân chia theo hai vai trò:

- KHACH_HANG: đặt vé, quản lý đơn và đánh giá.
- QUAN_LY: quản lý phim, phòng, ghế và suất chiếu.

Các API hồ sơ yêu cầu xác thực. Các API tra cứu công khai không bắt buộc đăng nhập.

Kiểm tra quyền sở hữu được thực hiện đối với đơn đặt vé và đánh giá.

## 5. Xử lý đồng thời

### 5.1. Điều phối nghiệp vụ

BookingOperationCoordinator sử dụng ReentrantReadWriteLock.

Các nghiệp vụ đặt và hủy vé sử dụng Read Lock kết hợp khóa hóa đơn và khóa ghế. Các thao tác ghi quản lý có liên quan được điều phối bằng Write Lock.

### 5.2. Quản lý khóa

StripedLockManager quản lý một tập khóa cố định.

- Khóa ghế: 256 stripe.
- Khóa hóa đơn: 128 stripe.

Các định danh nghiệp vụ được ánh xạ đến stripe tương ứng. Nhiều định danh có thể sử dụng chung một stripe.

Thứ tự chiếm khóa:

1. Coordinator.
2. Khóa hóa đơn nếu cần.
3. Khóa ghế theo thứ tự stripe tăng dần.

Các khóa được giải phóng theo thứ tự ngược lại.

### 5.3. Tính nhất quán

Bất biến nghiệp vụ: một ghế trong cùng một suất chiếu chỉ có tối đa một vé còn hiệu lực.

Trạng thái ghế được kiểm tra lại trong vùng khóa trước khi lưu dữ liệu.

Snapshot được tạo trong vùng đồng bộ để cung cấp dữ liệu phản hồi nhất quán.

Rollback được thực hiện khi thao tác lưu trữ hoặc cập nhật thất bại, trong phạm vi mà các Repository hiện có hỗ trợ.

### 5.4. Giới hạn

Tính an toàn luồng phụ thuộc vào việc các thành phần liên quan tuân thủ cùng cơ chế điều phối khóa.

Cơ chế hiện tại không cung cấp khóa phân tán cho nhiều tiến trình hoặc nhiều máy chủ.

## 6. Design Patterns

### Strategy

SapXepSuatChieuStrategy định nghĩa hợp đồng sắp xếp suất chiếu.

SapXepTheoGiaVe và SapXepTheoThoiGian triển khai các thuật toán cụ thể.

### Observer

BookingEventPublisher phát sự kiện đặt hoặc hủy vé thành công.

Các BookingEventListener thực hiện những trách nhiệm độc lập như ghi log và tạo tác vụ thông báo.

Publisher gọi Listener đồng bộ. Việc xử lý thông báo thực tế được chuyển sang Worker.

### Factory Method

NotificationTaskCreator định nghĩa cơ chế tạo NotificationTask.

DatVeNotificationCreator và HuyVeNotificationCreator tạo các loại tác vụ tương ứng.

## 7. Producer–Consumer

```mermaid
flowchart LR
    A["BookingService"] --> B["BookingEventPublisher"]
    B --> C["NotificationBookingListener"]
    C --> D["NotificationTaskCreator"]
    D --> E["ArrayBlockingQueue"]
    E --> F["Worker 1"]
    E --> G["Worker 2"]
    F --> H["NotificationHandler"]
    G --> H
```

BackgroundNotificationService quản lý hàng đợi và các Worker xử lý tác vụ nền.

Cấu hình mặc định:

| Thuộc tính | Giá trị |
| --- | --- |
| Số Worker | 2 |
| Sức chứa hàng đợi | 100 |
| Timeout gửi tác vụ | 1000 ms |
| Timeout shutdown | 30 giây |

Tác vụ được tiếp nhận không đồng nghĩa với tác vụ đã xử lý thành công.

Lỗi xử lý thông báo không được sử dụng để hoàn tác nghiệp vụ đặt vé hoặc hủy vé đã hoàn tất.

## 8. Đóng gói và triển khai

Toàn bộ backend, frontend và runtime dependencies được đóng gói bằng Spring Boot Maven Plugin.

Ứng dụng chạy thông qua một Executable Fat JAR và phục vụ giao diện cùng REST API từ Embedded Tomcat.

## 9. Tài liệu liên quan

- [Sơ đồ lớp StarUML](DatVePhim_ClassDiagram.mdj)
- [Đặc tả REST API](../api/rest-api.md)
- [Bảng Test Cases](../testing/CT240T-Group03-TestCases.xlsx)
- [README dự án](../../README.md)
- [Kết quả nghiệm thu](../release/validation.md)