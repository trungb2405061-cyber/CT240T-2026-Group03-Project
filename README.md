# 🎬 HỆ THỐNG ĐẶT VÉ XEM PHIM – NHÓM 03

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)
[![Java CI/CD Pipeline](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/actions/workflows/ci.yml)
![Tests](https://img.shields.io/badge/Tests-899%20passed-brightgreen)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-92.03%25-brightgreen)
![Branch Coverage](https://img.shields.io/badge/Branch%20Coverage-76.81%25-brightgreen)
[![Version](https://img.shields.io/badge/Version-1.0.0-blue)](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/releases)

> **Học phần:** CT240 - Nguyên lý xây dựng phần mềm 
>
> **Học kỳ:** I – Năm học 2026–2027
>
> **Đơn vị:** Khoa Công nghệ Phần mềm – Trường CNTT & TT – Đại học Cần Thơ
>
> **Giảng viên hướng dẫn:** ThS. Trương Phúc Vĩnh, TS. Hồ Quang Thái
>
> **Nhóm thực hiện:** Nhóm 03

## 📌 1. Giới thiệu dự án

Hệ thống đặt vé xem phim hỗ trợ khách hàng tra cứu phim, lựa chọn suất chiếu, chọn ghế, đặt vé, quản lý đơn đặt vé và đánh giá phim. Hệ thống đồng thời cung cấp phân hệ quản lý phim, phòng chiếu, ghế và suất chiếu.

Dự án được xây dựng nhằm vận dụng các nguyên lý và kỹ thuật xây dựng phần mềm, bao gồm lập trình hướng đối tượng, tái sử dụng thiết kế, xử lý ngoại lệ, lập trình đa luồng, Design Patterns, kiểm thử tự động và tích hợp hệ thống.

Một trong những bài toán kỹ thuật trọng tâm của dự án là bảo đảm tính nhất quán khi nhiều khách hàng đồng thời đặt vé cho cùng một suất chiếu, đặc biệt là ngăn chặn tình trạng đặt trùng ghế.

Ứng dụng sử dụng Java Core kết hợp Spring Boot REST API và giao diện HTML/CSS/JavaScript thuần. Toàn bộ hệ thống được thiết kế để phân phối dưới dạng một Executable Fat JAR.

## 🎟️ 2. Chức năng hệ thống

### 2.1. Khách hàng

- Đăng ký, đăng nhập và đăng xuất.
- Xem, cập nhật thông tin cá nhân và đổi mật khẩu.
- Xem danh sách, tìm kiếm và xem chi tiết phim.
- Tra cứu suất chiếu, sắp xếp theo thời gian hoặc giá vé.
- Xem sơ đồ ghế và giá vé dự kiến.
- Lựa chọn một hoặc nhiều ghế để đặt vé.
- Xem lịch sử và chi tiết đơn đặt vé.
- Hủy đơn đặt vé khi đáp ứng điều kiện nghiệp vụ.
- Xem, tạo, cập nhật và xóa đánh giá phim của mình.

### 2.2. Quản lý

- Đăng nhập và quản lý thông tin tài khoản.
- Thêm, cập nhật thông tin và ảnh bìa phim.
- Ngừng và mở lại kinh doanh phim.
- Thêm, cập nhật thông tin và trạng thái phòng chiếu.
- Thêm, cập nhật và xóa ghế theo điều kiện nghiệp vụ.
- Tạo, cập nhật thời gian, giá vé, phòng và trạng thái suất chiếu.
- Hủy suất chiếu theo các ràng buộc nghiệp vụ.

### 2.3. Các cơ chế hỗ trợ

- Xác thực bằng Bearer Token và phân quyền theo vai trò.
- Kiểm tra tính hợp lệ của dữ liệu đầu vào.
- Bảo vệ quyền sở hữu đơn đặt vé và đánh giá.
- Xử lý tranh chấp khi nhiều khách hàng đặt cùng một ghế.
- Xử lý sự kiện và thông báo trên các luồng nền.
- Khởi tạo dữ liệu mẫu phục vụ sử dụng và trình diễn.

## 🏗️ 3. Kiến trúc hệ thống

Hệ thống sử dụng kiến trúc Layered Monolithic Architecture, tổ chức các thành phần theo trách nhiệm riêng biệt.

```mermaid
flowchart TD
    KH["Khách hàng"]
    QL["Quản lý"]
    FE["Web Browser - HTML / CSS / JavaScript"]

    KH --> FE
    QL --> FE

    FE <-->|"HTTP / JSON / Bearer Token"| SEC

    subgraph APP["Spring Boot Application - Một JVM"]
        SEC["Spring Security"]
        CTRL["REST Controller / DTO"]
        SERVICE["Service Layer - Java Core"]
        REPO["Generic Repository / InMemoryRepository"]
        MODEL["Domain Model"]

        SEC --> CTRL
        CTRL --> SERVICE
        SERVICE --> REPO
        REPO --> MODEL

        SERVICE --> LOCK["Coordinator / Striped Lock"]
        SERVICE --> SNAP["Snapshot / Rollback"]
        SERVICE --> STRATEGY["Strategy - Sắp xếp suất chiếu"]
        SERVICE -->|Sự kiện đặt và hủy vé| OBS["Observer - Event Publisher"]
        OBS --> FACTORY["Factory Method"]
        FACTORY --> QUEUE["BlockingQueue"]
        QUEUE --> W1["Notification Worker 1"]
        QUEUE --> W2["Notification Worker 2"]
        W1 --> CONSOLE["Console Notification Handler"]
        W2 --> CONSOLE
    end
```

### Trách nhiệm của các tầng

| **Tầng** | **Trách nhiệm** |
| --- | --- |
| **Presentation** | Hiển thị giao diện và tiếp nhận thao tác người dùng |
| **Security** | Xác thực, kiểm tra token và phân quyền |
| **Controller** | Tiếp nhận HTTP Request, kiểm tra dữ liệu và tạo Response DTO |
| **Service** | Thực thi nghiệp vụ và điều phối các thao tác |
| **Repository** | Lưu trữ, truy vấn và quản lý đối tượng trong bộ nhớ |
| **Domain Model** | Biểu diễn các thực thể và trạng thái nghiệp vụ |
| **Concurrency** | Điều phối khóa, bảo vệ tính nhất quán và xử lý tác vụ nền |

## 🛠️ 4. Công nghệ sử dụng

| **Thành phần** | **Công nghệ** |
| --- | --- |
| **Ngôn ngữ lập trình** | Java 17 |
| **Backend** | Spring Boot 4.1.2, Spring MVC |
| **Frontend** | HTML5, CSS3, JavaScript |
| **Web Server** | Embedded Tomcat |
| **Bảo mật** | Spring Security, Bearer Token, PBKDF2 |
| **Lưu trữ** | InMemoryRepository, ConcurrentHashMap |
| **Trao đổi dữ liệu** | REST API, JSON, Jackson |
| **Quản lý dự án** | Apache Maven |
| **Kiểm thử tự động** | JUnit Jupiter, Mockito, MockMvc |
| **Độ bao phủ kiểm thử** | JaCoCo |
| **Thiết kế UML** | StarUML |
| **Quản lý mã nguồn** | Git, GitHub |
| **Tự động hóa build** | GitHub Actions |
| **Đóng gói** | Spring Boot Maven Plugin |

## 🧩 5. Các kỹ thuật xây dựng phần mềm

### 5.1. Lập trình hướng đối tượng và tái sử dụng

- **Encapsulation:** bảo vệ trạng thái của các đối tượng nghiệp vụ.
- **Abstraction:** định nghĩa các hợp đồng thông qua Interface và Abstract Class.
- **Inheritance:** xây dựng KhachHang và QuanLy từ NguoiDung.
- **Polymorphism:** sử dụng nhiều lớp triển khai thông qua hợp đồng chung.
- **Generics:** tái sử dụng IGenericRepository<T, ID> cho nhiều thực thể.
- **Composition và Delegation:** các Service sử dụng Repository và những thành phần hỗ trợ.
- **Dependency Injection:** quản lý sự phụ thuộc giữa các thành phần bằng Spring.

### 5.2. Đặc tả nghiệp vụ và xử lý ngoại lệ

Các lớp Service chịu trách nhiệm kiểm tra tiền điều kiện, hậu điều kiện và bất biến nghiệp vụ.

Hệ thống sử dụng Custom Exception và GlobalExceptionHandler để chuyển lỗi thành phản hồi REST API thống nhất.

### 5.3. Lập trình đa luồng và xử lý đồng thời

- **BookingOperationCoordinator:** điều phối các thao tác đọc và ghi bằng ReentrantReadWriteLock.
- **SeatLockManager và StripedLockManager:** giới hạn số lượng khóa và bảo vệ thao tác trên ghế.
- **Lock Ordering:** thống nhất thứ tự chiếm khóa để phòng tránh deadlock.
- **Snapshot:** tạo dữ liệu phản hồi nhất quán trong vùng khóa.
- **Rollback:** hoàn tác các thay đổi cần thiết khi lưu trữ thất bại.
- **ExecutorService và BlockingQueue:** quản lý các tác vụ xử lý nền.

Bất biến quan trọng của hệ thống là mỗi ghế trong một suất chiếu chỉ có tối đa một vé còn hiệu lực.

### 5.4. Design Patterns

| Mẫu thiết kế | Thành phần áp dụng | Mục đích |
| --- | --- | --- |
| **Strategy** | SapXepSuatChieuStrategy | Thay đổi thuật toán sắp xếp suất chiếu |
| **Observer** | BookingEventPublisher, BookingEventListener | Tách nghiệp vụ đặt vé khỏi xử lý sự kiện |
| **Factory Method** | NotificationTaskCreator | Khởi tạo tác vụ thông báo tương ứng |
| **Producer–Consumer** | BackgroundNotificationService | Tiếp nhận và xử lý tác vụ thông báo trên Worker |

Producer–Consumer là mẫu xử lý đồng thời, được sử dụng kết hợp với các mẫu thiết kế GoF trong hệ thống.

## 💻 6. Yêu cầu môi trường

### Đối với người sử dụng sản phẩm

- Java Runtime 17 trở lên tương thích với ứng dụng.
- Trình duyệt web hiện đại như Chrome hoặc Edge.
- File Executable JAR của sản phẩm.

Không cần cài Maven, Node.js, IDE hoặc hệ quản trị cơ sở dữ liệu để chạy file JAR.

### Đối với người phát triển

- JDK 17 hoặc 21.
- Apache Maven 3.8 trở lên, tương thích với cấu hình dự án.
- Git.
- Eclipse, IntelliJ IDEA hoặc VS Code.
- StarUML nếu cần chỉnh sửa sơ đồ lớp.

## 🚀 7. Tải và khởi chạy sản phẩm

### 7.1. Tải bản phát hành

Truy cập [GitHub Releases](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/releases) và tải file JAR của phiên bản chính thức sau khi bản phát hành được công bố.

Tên file: **dat-ve-phim-1.0.0.jar**

### 7.2. Khởi chạy với cấu hình mặc định

Mở Terminal tại thư mục chứa file JAR:

```powershell
java -jar dat-ve-phim-1.0.0.jar
```

Truy cập:

http://localhost:8080

Chế độ mặc định không tự khởi tạo dữ liệu demo. Danh sách phim và suất chiếu có thể rỗng.

### 7.3. Khởi chạy với dữ liệu demo

Trên Windows PowerShell:

```powershell
$env:CT240_DEMO_MANAGER_PASSWORD = Read-Host "Nhap mat khau quan ly demo"
$env:CT240_DEMO_REVIEW_PASSWORD = Read-Host "Nhap mat khau khach hang demo"

java -jar dat-ve-phim-1.0.0.jar --spring.profiles.active=dev,review-demo
```

Sử dụng mật khẩu thử nghiệm có ít nhất 8 ký tự, không sử dụng mật khẩu cá nhân.

Các tài khoản mẫu:

| Vai trò | Email | Mật khẩu |
| --- | --- | --- |
| Quản lý | manager.demo@example.com | Giá trị CT240_DEMO_MANAGER_PASSWORD |
| Khách hàng có dữ liệu đánh giá | review.demo@example.com | Giá trị CT240_DEMO_REVIEW_PASSWORD |
| Khách hàng thông thường | Đăng ký trực tiếp trên giao diện | Do người dùng lựa chọn |

### 7.4. Các chế độ khởi chạy

| Profile | Mục đích |
| --- | --- |
| Mặc định | Chạy ứng dụng không có dữ liệu mẫu |
| dev | Khởi tạo phim, phòng, ghế, suất chiếu và tài khoản quản lý nếu có cấu hình mật khẩu |
| dev,review-demo | Bổ sung tài khoản và dữ liệu lịch sử phục vụ đánh giá phim nếu có cấu hình mật khẩu |

### 7.5. Thay đổi cổng

```powershell
java -jar dat-ve-phim-1.0.0.jar --server.port=8081 --spring.profiles.active=dev,review-demo
```

Truy cập http://localhost:8081.

### 7.6. Dừng và khởi động lại

Nhấn Ctrl+C trong Terminal để dừng ứng dụng.

Do sử dụng InMemoryRepository, dữ liệu phát sinh trong phiên chạy không được lưu bền vững. Khởi động lại với profile demo sẽ tạo lại dữ liệu mẫu.

Sau khi sử dụng tài khoản demo, có thể xóa các biến môi trường khỏi phiên PowerShell:

```powershell
Remove-Item Env:CT240_DEMO_MANAGER_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:CT240_DEMO_REVIEW_PASSWORD -ErrorAction SilentlyContinue
```

## ⚙️ 8. Build từ mã nguồn

### 8.1. Clone Repository

```powershell
git clone https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project.git
cd CT240T-2026-Group03-Project
```

### 8.2. Kiểm tra môi trường

```powershell
java -version
mvn -version
```

### 8.3. Kiểm thử và đóng gói

```powershell
mvn clean verify
```

Câu lệnh thực hiện biên dịch mã nguồn, chạy toàn bộ kiểm thử, đóng gói ứng dụng và kiểm tra JaCoCo Quality Gate.

File Executable Fat JAR được tạo tại:

```text
target/dat-ve-phim-1.0.0.jar
```

File JAR chứa backend, frontend, cấu hình và các thư viện runtime cần thiết để ứng dụng hoạt động độc lập.

Không sử dụng file `.jar.original` làm sản phẩm phân phối.

### 8.4. Khởi chạy trong quá trình phát triển

```powershell
$env:CT240_DEMO_MANAGER_PASSWORD = Read-Host "Nhap mat khau quan ly demo"
$env:CT240_DEMO_REVIEW_PASSWORD = Read-Host "Nhap mat khau khach hang demo"

mvn spring-boot:run "-Dspring-boot.run.profiles=dev,review-demo"
```

Frontend và backend được phục vụ từ cùng một địa chỉ ứng dụng, không cần khởi động frontend server riêng.

### 8.5. Kiểm tra sản phẩm đóng gói

Sau khi chạy `mvn clean verify`, thực hiện Smoke Test bằng Bash trên Linux hoặc Git Bash trên Windows:

```bash
bash scripts/smoke-test.sh target/dat-ve-phim-1.0.0.jar
```

Môi trường chạy script cần có Java, Bash, curl và Python 3.

Smoke Test tự động:

- Khởi động file JAR với profile dev.
- Chờ ứng dụng sẵn sàng trong thời gian giới hạn.
- Kiểm tra trang chủ và tài nguyên frontend.
- Kiểm tra dữ liệu phim và suất chiếu mẫu.
- Kiểm tra API yêu cầu xác thực trả HTTP 401.
- Dừng tiến trình Java sau khi kiểm thử.

Kết quả thành công được thể hiện bằng `SMOKE TEST PASSED`
và exit code 0.

Smoke Test cũng được thực thi tự động trong GitHub Actions.

## 🧪 9. Kiểm thử và bảo đảm chất lượng

### 9.1. Các hình thức kiểm thử

- Unit Test cho các Model, Service và thành phần hỗ trợ.
- Mockito để giả lập các thành phần phụ thuộc.
- Controller Test và Integration Test cho REST API.
- Security Test cho xác thực và phân quyền.
- Concurrency Test cho xử lý tranh chấp và quản lý khóa.
- Rollback Test cho tính nhất quán dữ liệu.
- Kiểm thử Design Patterns và vòng đời Worker.
- Kiểm thử khả năng hoạt động của sản phẩm đóng gói.

### 9.2. Chạy kiểm thử tự động

```powershell
mvn clean test
```

Báo cáo kiểm thử:

```text
target/surefire-reports/
```

Báo cáo JaCoCo:

```text
target/site/jacoco/index.html
target/site/jacoco/jacoco.xml
```

### 9.3. Tiêu chí chất lượng

| **Chỉ số** | **Yêu cầu** |
| --- | --- |
| **Kiểm thử bắt buộc** | 100% thành công |
| **Failures** | 0 |
| **Errors** | 0 |
| **Skipped** | Không bỏ qua kiểm thử bắt buộc |
| **Line Coverage** | Tối thiểu 85% |
| **Branch Coverage** | Tối thiểu 75% |
| **Branch Coverage nâng cao** | Mục tiêu 80% |
| **Smoke Test** | Pass |

JaCoCo Quality Gate được cấu hình trong pom.xml và thực thi tại giai đoạn verify của Maven.

Quá trình build không đạt yêu cầu nếu kiểm thử thất bại hoặc độ bao phủ thấp hơn ngưỡng bắt buộc.

Sử dụng `mvn clean verify` để kiểm tra đầy đủ các điều kiện chất lượng và đóng gói sản phẩm.

### 9.4. Kết quả kiểm thử phiên bản nghiệm thu

Kết quả được ghi nhận từ quá trình kiểm thử trên bản clone sạch
của phiên bản 1.0.0 ngày 05/12/2026.

| **Chỉ số** | **Kết quả nghiệm thu** |
| --- | --- |
| Commit đã kiểm thử | `7cc31ae8d8725ede9510a4be5a8a0b4211dcd689` |
| Maven Verify | BUILD SUCCESS |
| Tests run | 899 |
| Passed | 899 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Tỷ lệ kiểm thử thành công | 100% |
| Line Coverage | 92.03% |
| Branch Coverage | 76.81% |
| Instruction Coverage | 90.85% |
| Method Coverage | 92.77% |
| Class Coverage | 100% |
| JaCoCo Quality Gate | Pass |
| Executable Fat JAR | Đóng gói thành công |
| Smoke Test | Pass |
| Thời gian Maven Verify | 1 phút 12 giây |

Line Coverage và Branch Coverage đều đạt ngưỡng chất lượng
được cấu hình trong Maven Project.

Các số liệu trên phản ánh commit đã được kiểm thử.
Phiên bản phát hành được xác nhận lại thông qua GitHub Actions.

Chi tiết kết quả:

- [Bảng Test Cases](docs/testing/CT240T-Group03-TestCases.xlsx)
- [Tổng hợp kiểm thử](docs/testing/test-summary.md)
- [Kết quả nghiệm thu](docs/release/validation.md)
- [GitHub Actions](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/actions)

## 🔄 10. Quy trình CI/CD

Quy trình CI/CD sử dụng GitHub Actions để tự động hóa quá trình biên dịch, kiểm thử, kiểm soát chất lượng và đóng gói sản phẩm.

1. Checkout mã nguồn.
2. Thiết lập môi trường Java và Maven.
3. Thực thi Maven Verify.
4. Kiểm tra kết quả kiểm thử và JaCoCo Quality Gate.
5. Đóng gói Executable Fat JAR.
6. Thực hiện Smoke Test trên sản phẩm đóng gói.
7. Lưu JAR và báo cáo kiểm thử dưới dạng Build Artifacts.

```mermaid
flowchart LR
    A["Push / Pull Request"] --> B["Checkout"]
    B --> C["Maven Verify"]
    C --> D{"Tests và Coverage đạt?"}
    D -->|Không| E["Build Failure"]
    D -->|Có| F["Executable JAR"]
    F --> G["Smoke Test"]
    G --> H["Upload Artifacts"]
    H --> I["Review / Release"]
```

### Sự kiện kích hoạt

| **Sự kiện** | **Mục đích** |
| --- | --- |
| **Push lên main** | Kiểm tra mã nguồn đã tích hợp |
| **Pull Request vào main** | Kiểm tra trước khi merge |
| Push tag v* | Kiểm tra phiên bản phát hành |
| **Workflow Dispatch** | Cho phép chạy thủ công |

### Build Artifacts

| **Artifact** | **Nội dung** |
| --- | --- |
| runnable-application-jar | Executable Fat JAR |
| test-reports | Báo cáo Maven Surefire |
| jacoco-coverage-report | Báo cáo JaCoCo HTML/XML |
| runtime-smoke-test-report | Kết quả Smoke Test và SHA-256 của JAR |

Workflow sử dụng JDK 17 trên môi trường Ubuntu của GitHub
Actions, thực hiện Maven Verify và gọi script Smoke Test.

File JAR được upload khi toàn bộ các bước bắt buộc thành công.

Theo dõi tại [GitHub Actions](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/actions).

## 📁 11. Cấu trúc dự án

```text
CT240T-2026-Group03-Project/
├── .github/
│   └── workflows/
│       └── ci.yml
├── docs/
│   ├── architecture/
│   │   ├── overview.md
│   │   └── DatVePhim_ClassDiagram.mdj
│   ├── api/
│   │   └── rest-api.md
│   ├── testing/
│   │   ├── CT240T-Group03-TestCases.xlsx
│   │   └── test-summary.md
│   └── release/
│       └── validation.md
├── scripts/
│   └── smoke-test.sh
├── src/
│   ├── main/
│   │   ├── java/com/ctu/datvephim/
│   │   │   ├── concurrent/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── exception/
│   │   │   ├── model/
│   │   │   ├── pattern/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   ├── util/
│   │   │   ├── Main.java
│   │   │   └── DatVePhimApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── css/
│   │           ├── images/
│   │           ├── js/
│   │           ├── pages/
│   │           └── index.html
│   └── test/
│       └── java/com/ctu/datvephim/
├── .gitignore
├── pom.xml
└── README.md
```

## 📚 12. Tài liệu kỹ thuật

| **Tài liệu** | **Đường dẫn** |
| --- | --- |
| **Kiến trúc hệ thống** | [Architecture Overview](docs/architecture/overview.md) |
| **Sơ đồ lớp UML** | [StarUML Class Diagram](docs/architecture/DatVePhim_ClassDiagram.mdj) |
| **Đặc tả REST API** | [REST API Documentation](docs/api/rest-api.md) |
| **Đặc tả kiểm thử** | [Test Cases](docs/testing/CT240T-Group03-TestCases.xlsx) |
| **Tổng hợp kiểm thử** | [Test Summary](docs/testing/test-summary.md) |
| **Kết quả nghiệm thu** | [Release Validation](docs/release/validation.md) |

### Sinh tài liệu JavaDoc

```powershell
mvn javadoc:javadoc "-Dencoding=UTF-8" "-Ddocencoding=UTF-8" "-Dcharset=UTF-8"
```

Với Maven Javadoc Plugin 3.12.0, tài liệu được sinh tại:

```text
target/reports/apidocs/index.html
```

Nếu phiên bản plugin thay đổi, kiểm tra đường dẫn thực tế trong kết quả Maven.

JavaDoc cung cấp thông tin về các lớp, Interface, phương thức, tham số, ngoại lệ và hợp đồng nghiệp vụ của hệ thống.

## 👥 13. Thành viên và đóng góp

| **STT** | **MSSV** | **Họ và tên** | **Vai trò Scrum** | **Nhiệm vụ tiêu biểu** | **Mức độ hoàn thành** |
| --- | --- | --- | --- | --- | --- |
| 1 | B2405061 | Trần Huỳnh Đức Trung | Product Owner | Repository, xác thực, quản lý phiên, giao diện chung, đánh giá phim, kiểm thử tích hợp và tài liệu | 100% |
| 2 | B2405059 | Nguyễn Thị Thuỳ Trang | Scrum Master | Mô hình nghiệp vụ, đặt vé, quản lý phòng và suất chiếu, sơ đồ lớp, xử lý đồng thời | 100% |
| 3 | B2405043 | Nguyễn Minh Luân | Development Team | Quản lý phim, API tài khoản, quản lý đơn, thông báo nền, ảnh bìa phim và kiểm thử hồi quy | 100% |

### Pull Requests đã merge tiêu biểu

| Thành viên | Nội dung | Pull Requests |
| --- | --- | --- |
| Trần Huỳnh Đức Trung | API Catalog, hợp đồng lỗi đặt vé, frontend, đánh giá phim, bảo mật và tài liệu kỹ thuật | [#127](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/127), [#128](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/128), [#134](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/134), [#138](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/138), [#141](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/141), [#142](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/142), [#170](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/170) |
| Nguyễn Thị Thuỳ Trang | Tra cứu phim, API đặt vé, chọn ghế, quản lý phòng và lịch, đồng thời, UML và kiểm thử sản phẩm đóng gói | [#125](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/125), [#130](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/130), [#135](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/135), [#139](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/139), [#163](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/163), [#167](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/167), [#169](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/169) |
| Nguyễn Minh Luân | Xác thực API, quản lý đơn, phim, Worker, hồi quy, poster, đóng gói và CI/CD | [#129](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/129), [#136](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/136), [#137](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/137), [#140](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/140), [#162](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/162), [#164](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/164), [#165](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/165), [#166](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/166), [#168](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pull/168) |

[Xem toàn bộ Pull Requests đã merge](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pulls?q=is%3Apr+is%3Amerged)

## 🌿 14. Quy trình quản lý mã nguồn

Nhóm sử dụng Git và GitHub để phối hợp phát triển phần mềm.

Quy trình làm việc:

```mermaid
flowchart LR
    A["Phân công nhiệm vụ"] --> B["Tạo nhánh"]
    B --> C["Phát triển và kiểm thử"]
    C --> D["Commit / Push"]
    D --> E["Pull Request"]
    E --> F["Code Review / CI"]
    F --> G["Merge main"]
```

Commit tuân thủ Conventional Commits:

```text
feat(scope): mo ta chuc nang
fix(scope): mo ta loi da sua
refactor(scope): mo ta thay doi cau truc
test(scope): mo ta kiem thu
docs(scope): mo ta tai lieu
build(scope): mo ta cau hinh build
ci(scope): mo ta tu dong hoa
```

## 📦 15. Phiên bản sản phẩm

- Maven Version: 1.0.0
- Git Tag phát hành: v1.0.0
- Tên sản phẩm: Hệ thống đặt vé xem phim
- Artifact: dat-ve-phim-1.0.0.jar

Các bản phát hành chính thức và hướng dẫn sử dụng được
cung cấp thông qua GitHub Releases.

- [GitHub Releases](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/releases)
- [GitHub Actions](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/actions)
- [Pull Requests](https://github.com/trungb2405061-cyber/CT240T-2026-Group03-Project/pulls)

## ⚠️ 16. Giới hạn hệ thống

- Dữ liệu được lưu trong bộ nhớ và mất sau khi ứng dụng dừng.
- Cơ chế đồng bộ được thiết kế trong phạm vi một JVM.
- Không tích hợp cổng thanh toán trực tuyến.
- Thông báo được xử lý thông qua Worker và Console, không gửi email thật.
- Hệ thống được xây dựng để phục vụ phạm vi đồ án học phần, không hướng tới triển khai thương mại quy mô lớn.

---

**CT240 – Nguyên lý xây dựng phần mềm | Nhóm 03 | Đại học Cần Thơ**