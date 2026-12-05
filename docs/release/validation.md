# KẾT QUẢ KIỂM THỬ NGHIỆM THU SẢN PHẨM

## 1. Thông tin sản phẩm

| Thuộc tính | Giá trị |
| --- | --- |
| Tên sản phẩm | Hệ thống đặt vé xem phim |
| Học phần | CT240 - Nguyên lý xây dựng phần mềm |
| Nhóm thực hiện | Nhóm 03 |
| Maven Version | 1.0.0 |
| Tag phát hành dự kiến | v1.0.0 |
| Artifact | dat-ve-phim-1.0.0.jar |
| Commit được kiểm thử | `7cc31ae8d8725ede9510a4be5a8a0b4211dcd689` |
| Ngày kiểm thử | 05/12/2026 |
| Thời điểm hoàn thành Maven Verify | 13:28:24 GMT+7 |

## 2. Phạm vi nghiệm thu

Nghiệm thu phiên bản tích hợp của hệ thống đặt vé xem phim,
bao gồm chức năng khách hàng, quản lý, REST API, xác thực,
phân quyền, xử lý đồng thời và dịch vụ thông báo nền.

Sản phẩm giữ nguyên phạm vi chức năng đã thống nhất.
Quá trình nghiệm thu tập trung vào tính đúng đắn,
chất lượng mã nguồn, khả năng đóng gói, khởi chạy,
tài liệu kỹ thuật và phân phối sản phẩm.

## 3. Môi trường kiểm thử

| Thành phần | Môi trường |
| --- | --- |
| Hệ điều hành | Windows 11 - amd64 |
| JDK | Eclipse Temurin 21.0.10 LTS |
| Java mục tiêu | Java 17 |
| Maven | Apache Maven 3.10.1 |
| Spring Boot | 4.1.2 |
| JaCoCo | 0.8.11 |
| Lưu trữ | InMemoryRepository |
| Cổng mặc định | 8080 |
| Cổng Smoke Test | 18080 |
| Profile Smoke Test | dev |
| Môi trường build | Bản clone sạch |
| Môi trường CI được cấu hình | Ubuntu - Temurin JDK 17 |

## 4. Quy trình nghiệm thu

1. Clone Repository sang thư mục mới.
2. Xác nhận commit được kiểm thử.
3. Chạy Maven Clean Verify.
4. Kiểm tra báo cáo Surefire và JaCoCo.
5. Kiểm tra sản phẩm Executable Fat JAR.
6. Thực hiện Smoke Test.
7. Kiểm tra tài liệu JavaDoc.
8. Xác nhận các luồng nghiệp vụ và giao diện.
9. Tổng hợp kết quả kiểm thử và các minh chứng.
10. Review và xác nhận điều kiện phát hành.

## 5. Kết quả kiểm thử tự động

| Chỉ số | Kết quả | Đánh giá |
| --- | ---: | --- |
| Tests run | 899 | Đạt |
| Passed | 899 | Đạt |
| Failures | 0 | Đạt |
| Errors | 0 | Đạt |
| Skipped | 0 | Đạt |
| Tỷ lệ thành công | 100% | Đạt |

- Maven Verify: **BUILD SUCCESS**.
- Thời gian build: 1 phút 12 giây.
- Spring Boot Repackage: thành công.
- Số lớp được JaCoCo phân tích: 128.

Báo cáo kiểm thử được sinh tại:

- `target/surefire-reports/`
- `target/site/jacoco/index.html`
- `target/site/jacoco/jacoco.xml`

## 6. Kết quả JaCoCo

| Counter | Covered | Missed | Coverage | Yêu cầu |
| --- | ---: | ---: | ---: | --- |
| Instruction | 14285 | 1438 | 90.85% | Ghi nhận |
| Branch | 1020 | 308 | 76.81% | Tối thiểu 75% |
| Line | 3266 | 283 | 92.03% | Tối thiểu 85% |
| Complexity | 1148 | 333 | 77.52% | Ghi nhận |
| Method | 757 | 59 | 92.77% | Ghi nhận |
| Class | 128 | 0 | 100% | Ghi nhận |

**JaCoCo Quality Gate: Pass.**

Line Coverage và Branch Coverage đều vượt ngưỡng bắt buộc
được cấu hình trong Maven Project.

Branch Coverage chưa đạt mục tiêu nâng cao 80%,
nhưng đã đáp ứng ngưỡng chất lượng bắt buộc 75%.

## 7. Kiểm thử sản phẩm đóng gói

### 7.1. Thông tin artifact

File sản phẩm:

`dat-ve-phim-1.0.0.jar`

SHA-256 của JAR được kiểm thử cục bộ:

`B78AAD6E653867C2275FA8C1E14FDCFC0EA2E6A137241F59555B6398E75540A1`

Ứng dụng được đóng gói bằng Spring Boot Maven Plugin,
bao gồm backend, frontend, cấu hình và runtime dependencies.

### 7.2. Kết quả Smoke Test

| Nội dung | Kết quả |
| --- | --- |
| Khởi động ứng dụng | Pass |
| GET / | HTTP 200 |
| GET /pages/movies.html | HTTP 200 |
| GET /css/global.css | HTTP 200 |
| GET /js/api/httpClient.js | HTTP 200 |
| GET /api/movies | HTTP 200 |
| Dữ liệu phim mẫu | Có dữ liệu |
| GET /api/showtimes/available | HTTP 200 |
| Dữ liệu suất chiếu mẫu | Có dữ liệu |
| GET /api/users/me không token | HTTP 401 |
| GET /api/bookings/me không token | HTTP 401 |
| Dừng tiến trình Java | Pass |

**Kết quả chung: SMOKE TEST PASSED.**

### 7.3. Kiểm thử khả năng vận hành

| Hạng mục | Kết quả |
| --- | --- | 
| Build từ bản clone sạch | Pass |
| Khởi chạy JAR độc lập | Pass |
| Profile mặc định | Pass |
| Profile dev | Pass |
| Profile dev,review-demo | Pass |
| Chạy trên máy khác | Pass |
| Chạy khi không có Internet | Pass |
| Smoke Test | Pass |

## 8. Kết quả kiểm thử nghiệp vụ

| Phạm vi | Kết quả |
| --- | --- |
| Xác thực và quản lý tài khoản | Pass |
| Tra cứu phim và suất chiếu | Pass |
| Đặt vé và quản lý đơn | Pass |
| Quản lý phim và ảnh bìa | Pass |
| Quản lý phòng và ghế | Pass |
| Quản lý suất chiếu | Pass |
| Đánh giá phim | Pass |
| Phân quyền và quyền sở hữu | Pass |
| Xử lý tranh chấp ghế | Pass |
| Snapshot và Rollback | Pass |
| Design Patterns | Pass |
| Producer-Consumer | Pass |

Kết quả kiểm thử từng trường hợp được ghi nhận trong
bảng Test Cases, bao gồm kết quả thực tế, trạng thái
và minh chứng tương ứng.

Toàn bộ bộ kiểm thử tự động đã chạy thành công.

## 9. Đặc tả và truy vết kiểm thử

Các tài liệu liên quan:

- [Bảng Test Cases](../testing/CT240T-Group03-TestCases.xlsx)
- [Tổng hợp kiểm thử](../testing/test-summary.md)
- [Đặc tả REST API](../api/rest-api.md)
- [Kiến trúc hệ thống](../architecture/overview.md)

Bảng kiểm thử ghi nhận các trường hợp nghiệp vụ,
bảo mật, xử lý đồng thời, rollback, Design Patterns,
Worker và khả năng vận hành sản phẩm đóng gói.

Kết quả Pass được xác nhận dựa trên kiểm thử thực tế
và minh chứng tương ứng.

## 10. Tài liệu kỹ thuật

| Tài liệu | Kết quả |
| --- | --- |
| README.md | Pass |
| JavaDoc HTML | Pass |
| Sơ đồ lớp UML StarUML | Pass |
| Tài liệu kiến trúc Mermaid | Pass |
| Đặc tả 43 REST API | Pass |
| Bảng Test Cases | Pass |

## 11. Giới hạn sản phẩm

- Dữ liệu được lưu trong bộ nhớ và không được lưu bền vững sau khi ứng dụng dừng.
- Cơ chế đồng bộ hoạt động trong phạm vi một JVM.
- Hệ thống không tích hợp thanh toán trực tuyến.
- Thông báo được xử lý bằng Worker và Console, không gửi email thật.
- Sản phẩm phục vụ phạm vi đồ án học phần.
- Tính đúng đắn được xác nhận trong phạm vi các kịch bản kiểm thử đã thực hiện.

## 12. Vấn đề còn tồn tại

Branch Coverage đạt 76.81%, vượt ngưỡng bắt buộc 75%, nhưng chưa đạt mục tiêu nâng cao 80%.

Không phát hiện lỗi trong 899 lượt kiểm thử tự động và các bước Smoke Test đã thực hiện.

Các vấn đề phát sinh từ kiểm thử nghiệp vụ và giao diện được ghi nhận trong bảng Test Cases nếu có.

Không ghi nhận lỗi nghiêm trọng cản trở việc phát hành trong phạm vi các kịch bản kiểm thử đã thực hiện.

## 13. Kết luận nghiệm thu

Kết quả kiểm thử tự động: **Đạt**.

JaCoCo Quality Gate: **Đạt**.

Đóng gói Executable Fat JAR: **Đạt**.

Smoke Test: **Đạt**.

Trạng thái nghiệm thu tổng thể: **ĐẠT**.

Hệ thống đáp ứng các điều kiện kiểm thử, chất lượng, đóng gói, vận hành và tài liệu kỹ thuật.

Phiên bản 1.0.0 đủ điều kiện bàn giao để thực hiện quy trình phát hành sau khi PR nghiệm thu được merge và GitHub Actions trên main thành công.