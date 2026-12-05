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

### 8.1. Thông tin kiểm thử

| Thuộc tính | Kết quả |
| --- | --- |
| Phiên bản | 1.0.0 |
| Commit | `7cc31ae8d8725ede9510a4be5a8a0b4211dcd689` |
| Ngày kiểm thử | 05/12/2026 |
| Hệ điều hành | Windows 11 - amd64 |
| Java | Eclipse Temurin 21.0.10 LTS |
| Maven | Apache Maven 3.10.1 |
| Spring Boot | 4.1.2 |
| JaCoCo | 0.8.11 |
| Môi trường build | Bản clone sạch |

### 8.2. Kết quả kiểm thử tự động

| Chỉ số | Kết quả |
| --- | --- |
| Tests run | 899 |
| Passed | 899 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Tỷ lệ thành công | 100% |
| Maven Verify | BUILD SUCCESS |
| Thời gian build | 1 phút 12 giây |

### 8.3. Kết quả độ bao phủ

| Counter | Covered | Missed | Coverage |
| --- | ---: | ---: | ---: |
| Instruction | 14285 | 1438 | 90.85% |
| Branch | 1020 | 308 | 76.81% |
| Line | 3266 | 283 | 92.03% |
| Complexity | 1148 | 333 | 77.52% |
| Method | 757 | 59 | 92.77% |
| Class | 128 | 0 | 100% |

JaCoCo Quality Gate: **Pass**.

Line Coverage đạt 92.03%, vượt ngưỡng bắt buộc 85%.

Branch Coverage đạt 76.81%, vượt ngưỡng bắt buộc 75%,
nhưng chưa đạt mục tiêu nâng cao 80%.

### 8.4. Kết quả Smoke Test

Smoke Test được thực hiện trên file
`dat-ve-phim-1.0.0.jar` với profile `dev`
tại cổng 18080.

| Nội dung kiểm tra | Kết quả |
| --- | --- |
| Khởi động ứng dụng | Pass |
| Trang chủ | HTTP 200 |
| Trang danh sách phim | HTTP 200 |
| Tài nguyên CSS | HTTP 200 |
| Tài nguyên JavaScript | HTTP 200 |
| API danh sách phim | HTTP 200 |
| Dữ liệu phim mẫu | Có dữ liệu |
| API suất chiếu khả dụng | HTTP 200 |
| Dữ liệu suất chiếu mẫu | Có dữ liệu |
| API tài khoản không có token | HTTP 401 |
| API lịch sử đặt vé không có token | HTTP 401 |
| Dừng tiến trình Java | Pass |
| Kết quả chung | SMOKE TEST PASSED |

### 8.5. Kiểm thử nghiệp vụ và giao diện

Kết quả kiểm thử từng tình huống nghiệp vụ,
kiểm thử giao diện và kiểm thử vận hành được ghi nhận
trong bảng Test Cases.

Các trường hợp kiểm thử thủ công được xác nhận dựa trên
kết quả thực hiện và minh chứng của từng thành viên.

### 8.6. Kết luận

Phiên bản đã được xác nhận vượt qua toàn bộ kiểm thử
tự động, JaCoCo Quality Gate và Smoke Test.

Kết quả nghiệm thu tổng thể và điều kiện bàn giao
phát hành được trình bày tại:

[Release Validation](../release/validation.md).

## 9. Nguyên tắc ghi nhận kết quả

- Không ghi Pass khi chưa thực hiện kiểm thử hoặc chưa có minh chứng phù hợp.
- Ghi nhận chính xác Expected Result và Actual Result.
- Liên kết kết quả với commit hoặc workflow được kiểm thử.
- Không sử dụng số liệu coverage của phiên bản cũ để mô tả phiên bản phát hành mới.
- Khi phát hiện lỗi, ghi nhận nguyên nhân và kiểm thử lại sau khi khắc phục.