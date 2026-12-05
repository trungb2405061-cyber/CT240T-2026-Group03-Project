# Tổng hợp kiểm thử hệ thống đặt vé xem phim

## 1. Mục tiêu kiểm thử

Bảo đảm hệ thống hoạt động đúng yêu cầu nghiệp vụ, xử lý được các tình huống lỗi, duy trì tính nhất quán dữ liệu và đáp ứng yêu cầu chất lượng của học phần CT240T.

## 2. Phạm vi kiểm thử

| Nhóm kiểm thử | Phạm vi |
| --- | --- |
| Unit Test | Model, Repository, Service và các lớp hỗ trợ |
| Mockito | Giả lập Repository, Service và các dependency |
| Controller Test | Kiểm tra hợp đồng HTTP Request và Response |
| Integration Test | Kiểm tra sự phối hợp giữa các thành phần |
| Security Test | Xác thực, phân quyền và quyền sở hữu |
| Concurrency Test | Tranh chấp ghế, quản lý khóa và thao tác đồng thời |
| Rollback Test | Tính nhất quán khi phát sinh lỗi |
| Design Pattern Test | Strategy, Observer và Factory Method |
| Worker Test | Hàng đợi, xử lý tác vụ và vòng đời dịch vụ |
| Runtime Test | Khả năng sử dụng sản phẩm đã đóng gói |

## 3. Đặc tả Test Cases

Bảng kiểm thử được lưu tại:

[CT240T-Group03-TestCases.xlsx](CT240T-Group03-TestCases.xlsx)

Các nhóm Test Cases:

| Nhóm | Mã |
| --- | --- |
| Xác thực và bảo mật | G01–G25 |
| Đặt vé và xử lý đồng thời | H01–H43 |
| Worker và Design Patterns | J01–J39 |
| Kiểm thử tích hợp | K01–K38 |
| Ảnh bìa phim | IMG01–IMG12 |
| Kiểm thử sản phẩm | R01–R60 |

Các bảng kiểm thử nghiệp vụ chi tiết của từng Service tiếp tục được lưu trong file Excel.

## 4. Các lớp kiểm thử tiêu biểu

| Lớp kiểm thử | Mục đích |
| --- | --- |
| AuthServiceTest | Nghiệp vụ tài khoản |
| AuthConcurrencyTest | Cạnh tranh trong xác thực |
| SessionTokenServiceTest | Hiệu lực và thu hồi phiên |
| BookingServiceTest | Nghiệp vụ đặt vé và hủy vé |
| BookingConcurrencyIntegrationTest | Đặt vé đồng thời |
| BookingSnapshotConcurrencyTest | Tính nhất quán của snapshot |
| StripedLockManagerTest | Cơ chế quản lý khóa |
| BookingOperationCoordinatorTest | Điều phối thao tác đọc và ghi |
| CrossBusinessConcurrencyIntegrationTest | Cạnh tranh liên nghiệp vụ |
| DanhGiaRollbackIntegrationTest | Rollback đánh giá |
| NotificationQueueConcurrencyTest | Xử lý hàng đợi |
| NotificationLifecycleConcurrencyTest | Vòng đời Worker |
| MovieReviewIntegrationTest | Tích hợp nghiệp vụ đánh giá |
| AdminMovieIntegrationTest | Tích hợp quản lý phim |
| SystemRegressionIntegrationTest | Kiểm thử hồi quy |

## 5. Tiêu chí chất lượng

- Toàn bộ kiểm thử bắt buộc thành công.
- Failures = 0.
- Errors = 0.
- Không bỏ qua kiểm thử bắt buộc.
- Line Coverage đạt tối thiểu 85%.
- Branch Coverage đạt tối thiểu 75%.
- Branch Coverage phấn đấu đạt 80%.
- JaCoCo Quality Gate được kiểm tra tại giai đoạn Maven verify.
- Smoke Test trên Executable JAR thành công.
- Không còn lỗi nghiêm trọng ảnh hưởng đến phát hành.

## 6. Hướng dẫn chạy kiểm thử

Chạy toàn bộ kiểm thử:

```powershell
mvn clean test
```

Build và kiểm tra chất lượng:

```powershell
mvn clean verify
```

Chạy kiểm thử đồng thời:

```powershell
mvn "-Dtest=BookingConcurrencyIntegrationTest" test
```

Chạy kiểm thử tích hợp cạnh tranh:

```powershell
mvn "-Dtest=CrossBusinessConcurrencyIntegrationTest" test
```

Chạy kiểm thử vòng đời Worker:

```powershell
mvn "-Dtest=NotificationLifecycleConcurrencyTest" test
```

## 7. Báo cáo kiểm thử

Surefire:

```text
target/surefire-reports/
```

JaCoCo:

```text
target/site/jacoco/index.html
target/site/jacoco/jacoco.xml
```

## 8. Kết quả nghiệm thu

| Thuộc tính | Kết quả |
| --- | --- |
| Phiên bản | Chưa nghiệm thu |
| Commit | Chưa nghiệm thu |
| Môi trường kiểm thử | Chưa nghiệm thu |
| Tests run | Chưa nghiệm thu |
| Failures | Chưa nghiệm thu |
| Errors | Chưa nghiệm thu |
| Skipped | Chưa nghiệm thu |
| Line Coverage | Chưa nghiệm thu |
| Branch Coverage | Chưa nghiệm thu |
| Smoke Test | Chưa nghiệm thu |
| Kiểm thử giao diện | Chưa nghiệm thu |

Kết quả chính thức được cập nhật sau khi toàn bộ thay đổi được tích hợp và sản phẩm được kiểm thử trên phiên bản cuối cùng.

## 9. Nguyên tắc ghi nhận kết quả

- Không ghi Pass khi chưa thực hiện kiểm thử hoặc chưa có minh chứng phù hợp.
- Ghi nhận chính xác Expected Result và Actual Result.
- Liên kết kết quả với commit hoặc workflow được kiểm thử.
- Không sử dụng số liệu coverage của phiên bản cũ để mô tả phiên bản phát hành mới.
- Khi phát hiện lỗi, ghi nhận nguyên nhân và kiểm thử lại sau khi khắc phục.