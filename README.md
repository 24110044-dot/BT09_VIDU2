# Custom Login — vidu2

## 1. Giới thiệu

Ứng dụng triển khai đăng ký và đăng nhập tùy chỉnh bằng Spring Security, xác thực tài khoản qua username hoặc email, phân quyền `ROLE_USER` / `ROLE_ADMIN`, quản lý tài khoản user trong khu vực ADMIN, hiển thị hồ sơ bằng Thymeleaf và kết nối SQL Server bằng Windows Authentication.

Project hiện giữ nguyên tên `vidu2`, package gốc `com.example.vidu2` và main class `Vidu2Application`.

## 2. Mục tiêu bài tập

- Ánh xạ hai bảng SQL Server có sẵn (`dbo.users`, `dbo.roles`) mà không tạo/sửa schema.
- Dùng BCrypt để xác minh mật khẩu.
- Cho phép người dùng tự đăng ký; tài khoản mới luôn được gán `ROLE_USER`.
- Cho phép ADMIN xem tài khoản, tạo `ROLE_USER` và đặt lại mật khẩu cho mọi tài khoản.
- Nạp danh tính và quyền từ cơ sở dữ liệu bằng `UserDetailsService`.
- Bảo vệ trang quản trị và các trang nội bộ.
- Dùng MapStruct chuyển `User` thành `UserDTO`.
- Dùng Thymeleaf Layout Dialect, fragment dùng chung và giao diện responsive.

## 3. Công nghệ

| Thành phần | Phiên bản/cấu hình |
|---|---|
| Java | JDK 17; môi trường đã kiểm tra: Eclipse Temurin 17.0.21 |
| Spring Boot | 4.2.0 |
| Spring Security | 7.2.0 (phiên bản Maven thực tế được Boot quản lý) |
| Maven | Maven Wrapper 3.3.4, Maven 3.10.3 |
| Database | Microsoft SQL Server, `CustomLoginDB` |
| JDBC | Microsoft `mssql-jdbc` 13.4.0.jre11 |
| ORM | Spring Data JPA, Hibernate ORM 7.4.15 |
| Web / views | Spring MVC, Thymeleaf, Thymeleaf Layout Dialect |
| Mapping | MapStruct 1.6.3 |
| Validation | Jakarta Bean Validation |
| UI | Bootstrap 5.3.8 CDN và CSS riêng |
| Tests | JUnit, Spring MockMvc, Spring Security Test, H2 test-only |

`spring-boot-starter-mail` không được thêm: project không có chức năng gửi thư, quên mật khẩu hoặc xác minh email.

## 4. Yêu cầu môi trường

- Windows 11 và JDK 17 x64.
- SQL Server instance `MSI\MSSQLSERVER01`, đang chạy và cho phép Windows Authentication.
- Database `CustomLoginDB` cùng các bảng/quan hệ được mô tả dưới đây đã được tạo trước.
- Tài khoản Windows chạy ứng dụng có quyền đọc/ghi phù hợp trên database.
- Mạng Internet khi dùng Bootstrap CDN hoặc khi Maven cần tải dependency.
- Microsoft JDBC Authentication DLL x64 tương thích với JDBC driver nếu dùng Windows Authentication.

## 5. Cấu hình Java 17

Kiểm tra JDK:

```powershell
java -version
$env:JAVA_HOME
```

Project đặt `<java.version>17</java.version>` và compiler `release` bằng 17. Không cần Java 21/26.

## 6. Spring Boot và Spring Security

Parent được khóa ở `spring-boot-starter-parent:4.2.0`; không hạ/nâng phiên bản theo môi trường khác. Dependency tree đã xác nhận `spring-security-config`, `spring-security-core`, `spring-security-web` và `spring-security-test` ở bản 7.2.0.

## 7. SQL Server và Windows Authentication

Thông tin kết nối:

- Host: `MSI`
- Instance: `MSSQLSERVER01`
- Database: `CustomLoginDB`
- Authentication: Windows Integrated Authentication; không dùng SQL username/password.

`src/main/resources/application.properties` chứa:

```properties
spring.datasource.url=jdbc:sqlserver://MSI;instanceName=MSSQLSERVER01;databaseName=CustomLoginDB;encrypt=true;trustServerCertificate=true;integratedSecurity=true
spring.datasource.driver-class-name=com.microsoft.sqlserver.jdbc.SQLServerDriver
spring.jpa.database-platform=org.hibernate.dialect.SQLServerDialect
spring.jpa.hibernate.ddl-auto=validate
```

Hibernate chỉ xác nhận mapping với schema đã tồn tại; cấu hình không yêu cầu tạo database/bảng. `show-sql` và `format_sql` bật cho phát triển.

### JDBC native authentication DLL

Môi trường kiểm tra có sẵn `mssql-jdbc_auth-13.4.0.x64.dll` trong Maven local repository; bản này khớp dòng JDBC 13.4.0 và Java 17 x64. Cả hai launch configuration trong `.vscode/launch.json` đều đặt thư mục DLL vào `java.library.path` và thêm vào `PATH` của tiến trình Java. Dùng một trong hai cấu hình launch đã có; cấu hình Spring Boot trước đây thiếu các tham số native này và có thể gây lỗi `This driver is not configured for integrated authentication`.

Đường dẫn Maven local repository có thể khác trên máy khác. Khi cần, cập nhật `vmArgs` và `PATH` trong cả hai launch configuration tới **thư mục thật đang chứa DLL x64 tương thích**; không đổi sang SQL Authentication. Với lần chạy từ terminal, có thể truyền thư mục DLL qua JVM option `-Djava.library.path` hoặc thêm thư mục đó vào `PATH` trước khi khởi động ứng dụng.

## 8. Cấu trúc project

```text
vidu2/
├── .vscode/launch.json
├── mvnw
├── mvnw.cmd
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/example/vidu2/
    │   │   ├── config/       # Security và demo-data initializer
    │   │   ├── controller/   # Auth, home, admin, admin users, profile avatar
    │   │   ├── dto/          # Auth and admin user forms, UserDTO
    │   │   ├── entity/       # User, Role
    │   │   ├── mapper/       # MapStruct mapper
    │   │   ├── repository/   # Spring Data JPA repositories
    │   │   ├── security/     # UserDetails và UserDetailsService
    │   │   ├── service/      # Nghiệp vụ và avatar storage
    │   │   └── Vidu2Application.java
    │   └── resources/
    │       ├── static/css/   # CSS
    │       ├── static/images/# Avatar mặc định/demo
    │       ├── static/js/    # Password visibility control
    │       ├── templates/auth/
    │       ├── templates/admin/users/ # User list, create, edit, password forms
    │       ├── templates/fragments/
    │       ├── templates/layouts/
    │       └── application.properties
    └── test/
        ├── java/com/example/vidu2/CustomLoginIntegrationTests.java
        └── resources/application-test.properties
```

## 9. Các lớp và luồng xử lý

- **Entity:** `Role` và `User` khớp trực tiếp các bảng hiện hữu; quan hệ `User.role` là `ManyToOne` eager để nạp quyền khi xác thực.
- **Repository:** `RoleRepository` tra role theo tên; `UserRepository` hỗ trợ xác thực username/email, kiểm tra trùng và tìm kiếm phân trang cho khu vực quản trị.
- **DTO:** `LoginDTO` có Jakarta `@NotBlank`; `UserDTO` chỉ chứa trường cần trao đổi/hiển thị. Form đăng nhập được Spring Security xử lý trực tiếp, không tự xác minh mật khẩu trong controller.
- **MapStruct:** `UserMapper` khai báo `@Mapper(componentModel = "spring")`, ánh xạ `role.name` sang `roleName`. Implementation được sinh khi Maven compile tại `target/generated-sources/annotations/com/example/vidu2/mapper/UserMapperImpl.java`.
- **CustomUserDetails:** mang ID, username, email, password hash, full name, image, role và trạng thái `enabled`; authority trả về đúng tên role trong DB.
- **CustomUserDetailsService:** gọi `findByUsernameOrEmail(login, login)` và ném `UsernameNotFoundException` khi không có tài khoản.
- **SecurityConfig:** cấu hình BCrypt, `DaoAuthenticationProvider`, `AuthenticationManager`, `SecurityFilterChain`, quyền URL, login, logout và method security.
- **BCrypt:** mật khẩu mẫu được encode trước khi lưu. Spring Security đối chiếu bằng `PasswordEncoder.matches()`; không so sánh mật khẩu rõ.
- **Đăng ký:** `RegisterDTO` xác thực dữ liệu đầu vào; `UserService` kiểm tra trùng username/email, lấy `ROLE_USER` đã có trong database, mã hóa mật khẩu và lưu tài khoản enabled. Role và enabled không phải dữ liệu của form; nếu role bắt buộc chưa có, service báo lỗi cấu hình rõ ràng và không tự tạo role.
- **Quản trị tài khoản:** `AdminUserController` chỉ phục vụ ADMIN; ADMIN chỉ xem thông tin tài khoản hiện có, không có API sửa hồ sơ. Admin được tạo `ROLE_USER` và đặt lại mật khẩu cho user, admin khác hoặc chính mình; mật khẩu luôn BCrypt-encode.

### Sơ đồ kiến trúc và xác thực

Security filter chain thực tế đứng trước controller trong servlet request pipeline. Với `POST /login`, filter xác thực gọi provider và dịch vụ người dùng; các route giao diện sau đó được xử lý bởi MVC controller.

```mermaid
flowchart LR
    Browser[Browser] --> Security[Spring Security Filter Chain]
    Security -->|GET pages and POST register| MVC[Spring MVC Controller]
    Security -->|POST login| Provider[DaoAuthenticationProvider]
    MVC --> Registration[UserService]
    Registration --> Repo
    Provider --> UDS[CustomUserDetailsService]
    UDS --> Repo[UserRepository]
    Repo --> DB[(SQL Server CustomLoginDB)]
    Repo --> Entity[User Entity]
    Entity --> Mapper[UserMapper - MapStruct]
    Mapper --> DTO[UserDTO]
    MVC --> Thymeleaf[Thymeleaf]
    Thymeleaf --> Header[header.html]
    Header --> Principal[CustomUserDetails from #authentication.principal]
```

## 10. Đăng nhập và phân quyền

1. Người dùng đăng ký tại `GET /register`, gửi `POST /register` dạng multipart với username, email, password, password xác nhận, họ tên và avatar tùy chọn. Có thể chọn PNG/JPEG từ máy (tối đa 5 MB) hoặc nhập đường dẫn ảnh tương thích cũ; ảnh tải lên được ưu tiên.
2. DTO kiểm tra username/email/password không trống, email hợp lệ, độ dài phù hợp schema và password xác nhận trùng nhau. Username/email đã dùng được báo ngay trên form; password không được render lại khi có lỗi.
3. `UserService` truy vấn username/email trùng, BCrypt encode mật khẩu và gán role `ROLE_USER` đã tồn tại cùng `enabled=true`. Ảnh không nhập được đặt mặc định `/images/avatar-default.png`. Thành công chuyển về `/login?registered=true`; không tự đăng nhập.
4. Người dùng nhập username **hoặc** email vào form field `login` cùng mật khẩu rồi gửi `POST /login`.
5. Spring Security xử lý form; controller không tự xử lý password.
6. `CustomUserDetailsService` truy vấn cả username và email bằng cùng giá trị.
7. Provider so sánh BCrypt hash và từ chối user có `enabled=false`.
8. Khi xác thực thành công, authority lấy từ `roles.name`.
9. `/admin/**` yêu cầu `ROLE_ADMIN`; URL khác ngoài login/static yêu cầu đăng nhập.
10. Trang home cần tài khoản đã đăng nhập; request chưa xác thực được chuyển tới `/login`.

| Quyền | Truy cập |
|---|---|
| `ROLE_USER` | Trang chủ và nội dung dành cho người dùng đã đăng nhập |
| `ROLE_ADMIN` | Trang chủ và `/admin/**` |

## 11. Thymeleaf và giao diện

- **Design system — GRAFFITI URBAN:** nền concrete, bề mặt sáng, tím đậm làm màu chính và magenta làm điểm nhấn; nội dung dùng font hệ thống dễ đọc, graffiti display chỉ xuất hiện ở khu vực xác thực. CSS variables và các kiểu dùng chung được định nghĩa trong `static/css/app.css`.
- **Trang khách:** `templates/auth/login.html` và `templates/auth/register.html` dùng `templates/layouts/auth-layout.html`, cùng header/footer và bộ nhận diện graffiti. Giữ nguyên form, CSRF, validation, thông báo và URL hiện có.
- **Trang đăng nhập:** bố cục hai khu vực, artwork graffiti và card đăng nhập; lỗi xác thực, logout, đăng ký thành công và liên kết đăng ký vẫn được hiển thị.
- **Trang đăng ký:** card/form đồng bộ với đăng nhập; validation hiển thị theo trường và bố cục chuyển thành một cột ở màn hình hẹp.
- **Chọn avatar lúc đăng ký:** backend kiểm tra định dạng PNG/JPEG thực tế, giới hạn 5 MB và 4 megapixel, rồi decode/re-encode thành PNG với tên UUID. Tên file gốc không được dùng.
- **Đổi avatar sau đăng nhập:** menu avatar có form POST `/profile/avatar` kèm CSRF; tài khoản lấy từ principal và không nhận user ID từ form. Ảnh lưu vào `uploads/avatars/` (có thể cấu hình qua `AVATAR_STORAGE_DIR`); đường dẫn nằm trong cột `users.images` hiện có, không đổi schema.
- **Application shell:** `templates/layouts/layout.html` và các fragment trong `templates/fragments/header.html` tạo sidebar role-aware, topbar tài khoản, dropdown email/role, breadcrumb trên từng trang và footer. Sidebar mở thành drawer trên mobile; mục ADMIN chỉ render cho `ROLE_ADMIN`.
- **Trang `/`:** lời chào, avatar và thông tin tài khoản lấy từ principal; trình bày quyền hiện có mà không tạo số liệu hoặc hoạt động giả.
- **Trang `/admin`:** hiển thị hồ sơ admin đang đăng nhập và liên kết tới danh sách tài khoản.
- **Quản lý người dùng:** `/admin/users` hiển thị dữ liệu thật, hỗ trợ tìm theo username/email/họ tên và phân trang; ADMIN tạo tài khoản `ROLE_USER` và đặt lại mật khẩu đã BCrypt-encode cho mọi tài khoản, kể cả admin hiện tại. Thông tin tất cả tài khoản chỉ đọc; không có thao tác sửa hồ sơ, xóa hoặc đổi vai trò.
- **Điều hướng:** `/login`, `/register`, `/`, `/admin`, `/admin/users` và các form quản lý tài khoản (ADMIN-only), POST `/profile/avatar` (authenticated), POST `/logout`. Project chưa có template/route lỗi 403/404/500 riêng, activity feed hoặc statistics; các chức năng này không được giả lập.
- **Component CSS:** buttons (primary/secondary/outline/danger), inputs, alerts, badges, cards, profile details, breadcrumbs, account dropdown, responsive sidebar và empty/disabled-friendly base styles. Focus bàn phím, hover/focus/disabled và `prefers-reduced-motion` được hỗ trợ.
- **JavaScript:** `static/js/app.js` xử lý hiển thị mật khẩu, mục sidebar hiện tại và đóng/mở drawer trên mobile. Đăng ký/đổi avatar là form multipart POST có CSRF; email/role/avatar hiện tại lấy từ `#authentication.principal`, ảnh mặc định là `/images/avatar-default.png`.

### Responsive và ảnh chụp màn hình đề xuất

Layout được điều chỉnh cho desktop/laptop, tablet và mobile; sidebar chuyển thành drawer, các card xếp dọc và thông tin admin chuyển thành một cột khi màn hình nhỏ. CSS không đặt chiều rộng cố định cho nội dung chính và có xử lý giảm chuyển động.

Chưa tạo hoặc gắn ảnh giả. Khi chụp giao diện chạy thật, nên đặt ảnh trong `screenshots/` (nếu muốn lưu ảnh vào repository) và chèn tại các vị trí sau:

1. Sau mô tả trang xác thực: `screenshots/login-desktop.png` (1440px) và `screenshots/register-mobile.png` (390px).
2. Sau mô tả application shell: `screenshots/home-desktop.png` (1366px) và `screenshots/home-mobile.png` (360px, drawer đóng).
3. Sau mô tả trang ADMIN: `screenshots/admin-tablet.png` (768px).
4. Sau mô tả quản lý user: `screenshots/admin-users-desktop.png` (1366px) và `screenshots/admin-user-form-mobile.png` (390px).

Đây là tên/vị trí gợi ý; các ảnh cần được chụp từ ứng dụng thực tế trước khi thêm markdown image links.

Bootstrap CSS/JS đang lấy từ CDN nên giao diện cần Internet để tải Bootstrap; CSS riêng vẫn nằm trong project.

## 12. Demo data

`DemoDataInitializer` chạy khi `app.demo-data.enabled=true` (mặc định), chỉ tạo `ROLE_USER` / `ROLE_ADMIN` nếu role chưa tồn tại và chỉ thêm từng tài khoản nếu **cả username lẫn email tương ứng đều chưa có**. Không cập nhật hoặc ghi đè tài khoản/role có sẵn.

| Role | Username | Email | Mật khẩu ban đầu | Tên hiển thị |
|---|---|---|---|---|
| `ROLE_USER` | `user01` | `user01@gmail.com` | `123456` | Vạn Thành Phát |
| `ROLE_ADMIN` | `admin01` | `admin01@gmail.com` | `123456` | Administrator |

Mật khẩu demo sẽ được BCrypt encode. Đây là thông tin học tập, không dùng trong môi trường triển khai. Để tắt initializer, đặt `app.demo-data.enabled=false`.

## 13. Cấu hình, chạy và kiểm thử

### VS Code

Mở project folder chứa `pom.xml`, chọn JDK 17, đợi Java/Maven import hoàn tất rồi chọn launch configuration **Vidu2Application (SQL Server Windows Auth)** trong `.vscode/launch.json`. Nếu SQL Server native DLL ở vị trí khác, cập nhật đúng `java.library.path` như phần cấu hình SQL Server.

### Maven Wrapper

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package
```

Kiểm thử web/auth chạy với profile `test` và database H2 riêng trong bộ nhớ; `application-test.properties` dùng `create-drop` chỉ với H2 test. Cấu hình ứng dụng chính vẫn dùng SQL Server và `ddl-auto=validate`. Kết quả H2 không thay thế kiểm thử SQL Server thật.

Để chạy ứng dụng thật trong PowerShell, thêm thư mục chứa native DLL vào `PATH` của tiến trình hiện tại (không đổi PATH toàn máy), rồi chạy Maven Wrapper:

```powershell
$authDir = Join-Path $env:USERPROFILE '.m2\repository\com\microsoft\sqlserver\mssql-jdbc_auth\13.4.0.x64'
$env:PATH = "$authDir;$env:PATH"
.\mvnw.cmd spring-boot:run
```

Thư mục trên phải thực sự chứa `mssql-jdbc_auth-13.4.0.x64.dll`. Nếu chạy bằng VS Code, chọn một trong các launch configuration đã cấu hình `java.library.path` và `PATH`; các biến `${env:USERPROFILE}` được dùng để tránh gắn cứng thư mục user cụ thể.

### URLs

| Method | URL | Kết quả |
|---|---|---|
| GET | `/` | Trang chủ; cần đăng nhập |
| GET | `/login` | Form đăng nhập công khai; báo đăng ký thành công qua `?registered=true` |
| POST | `/login` | Spring Security xác thực `login`, `password` |
| GET | `/register` | Form đăng ký công khai |
| POST | `/register` | Validate và tạo tài khoản `ROLE_USER` |
| GET | `/admin` | Dashboard; chỉ `ROLE_ADMIN` |
| GET | `/admin/users` | Danh sách tài khoản, hỗ trợ `q` và `page`; chỉ `ROLE_ADMIN` |
| GET | `/admin/users/new` | Form tạo tài khoản `ROLE_USER`; chỉ `ROLE_ADMIN` |
| POST | `/admin/users` | Tạo tài khoản `ROLE_USER` với mật khẩu BCrypt và CSRF |
| GET | `/admin/users/{id}/password` | Form đặt lại mật khẩu cho tài khoản bất kỳ; chỉ `ROLE_ADMIN` |
| POST | `/admin/users/{id}/password` | Đặt lại mật khẩu với CSRF và BCrypt; áp dụng cả tài khoản ADMIN hiện tại |
| POST | `/profile/avatar` | Cập nhật avatar cho tài khoản hiện tại; cần đăng nhập, multipart và CSRF |
| POST | `/logout` | Logout có CSRF, hủy session và xóa `JSESSIONID` |

### Kết quả đã kiểm tra

- Maven Wrapper chạy thực tế trên bản sao sạch của đúng `pom.xml`, wrapper và source hiện tại: `clean test` **PASS**, 31 tests, 0 failures/errors; `package` **PASS** và tạo executable JAR. Bộ test có kiểm tra ADMIN-only, danh sách/tìm kiếm thật, tạo user-only, không cho sửa hồ sơ, đặt lại mật khẩu user/admin/chính mình, BCrypt, CSRF và trùng dữ liệu.
- `.\mvnw.cmd clean test` chạy được đúng source chạy 31/31 test và `package` thành công.
- Các test cho chức năng quản lý user dùng H2; không thực hiện ghi dữ liệu quản trị mới trên SQL Server thật và không thay đổi schema.
- Maven dependency tree: Spring Boot 4.2.0, Spring Security 7.2.0, `mssql-jdbc` 13.4.0.jre11, MapStruct 1.6.3.
- `UserMapperImpl` đã được annotation processor sinh trong `target/generated-sources/annotations`.
- Runtime SQL Server: ứng dụng đạt trạng thái `Started`, log xác nhận Hikari kết nối, Microsoft JDBC Driver 13.4.0, `authenticationScheme=nativeAuthentication`, SQL Server 16.0, catalog/schema `CustomLoginDB/dbo` và `EntityManagerFactory` khởi tạo thành công với `ddl-auto=validate`. Các request HTTP bên dưới cũng đã được chạy trước khi dừng ứng dụng để dọn môi trường.
- Tiến trình `spring-boot:run` được dừng chủ động sau các kiểm tra; Maven báo exit code khác 0 do tiến trình ứng dụng bị kết thúc. Vì vậy không ghi nhận lệnh chạy này là một lần kết thúc Maven thành công; bằng chứng xác nhận là log khởi động, kết nối JDBC và các request thực tế.
- Truy vấn qua ứng dụng đang chạy đọc `roles` và `users`; login `user01` bằng username thành công, trang home hiển thị fullname, `/images/user.png` và `ROLE_USER`. Login `admin01@gmail.com` bằng email thành công, `/admin` trả 200 và hiển thị `ROLE_ADMIN`. Mật khẩu sai bị chuyển về login với thông báo lỗi; user truy cập `/admin` nhận 403.
- Đăng ký mới qua form HTTP đang chạy và SQL Server thật: **PASS**. Truy vấn xác minh bản ghi có `enabled=1`, `ROLE_USER` và BCrypt hash; đăng nhập sau đó thành công bằng cả username và email. Tài khoản kiểm chứng tạm thời được xóa chính xác sau khi xác minh để không để lại dữ liệu test trong database.
- Logout POST với CSRF qua ứng dụng thật chuyển về `/login`; request tiếp theo tới `/` cũng bị chuyển về login. Test MockMvc kiểm tra thêm cookie `JSESSIONID` bị xóa.
- `sqlcmd -E` cũng đọc được `CustomLoginDB`, các bảng `dbo.roles`/`dbo.users`, hai role và hai tài khoản demo có BCrypt hash. Đây là kiểm tra bổ sung; kết quả JDBC ở trên được xác minh riêng qua log và request của ứng dụng.
- **Debugger VS Code:** helper `debugJava` bị PowerShell chặn bởi Execution Policy mặc định; vì vậy kiểm tra runtime được chạy bằng Maven Wrapper, không thay đổi Execution Policy toàn máy. Launch configuration VS Code có DLL path nhưng thao tác F5/debug chưa được xác nhận.

### Phân biệt phạm vi kiểm thử

- **Unit test độc lập:** hiện chưa có suite unit test thuần tách Spring context/database.
- **Integration test H2:** `CustomLoginIntegrationTests` nạp toàn bộ Spring context với H2 trong bộ nhớ để kiểm tra repository, BCrypt, MapStruct và luồng xác thực.
- **MockMvc:** cùng test class gửi HTTP request giả lập để kiểm tra form login, header render, quyền USER/ADMIN, logout và CSRF; đây không phải trình duyệt thật.
- **SQL Server thật:** JDBC, Windows Authentication, Hibernate validate, đăng ký tài khoản, xác nhận `ROLE_USER`/enabled/BCrypt trong `dbo.users` và login bằng username/email đã được xác nhận riêng; tài khoản test được dọn sau khi kiểm chứng. Không gộp kết quả này với H2.
- **Browser UI:** các trang Login/Register tải được trong browser; file picker đăng ký hiển thị ở các viewport 1440, 1366, 768, 390 và 360px, không phát hiện tràn ngang. Không chọn/tải file cá nhân hoặc đăng nhập qua browser; luồng multipart, lưu ảnh và cập nhật ảnh trong session được kiểm tra bằng MockMvc/H2.

23 test H2/MockMvc bao phủ đăng nhập bằng username/email, mật khẩu sai, tài khoản không tồn tại/bị disable, truy cập USER/ADMIN, logout, repository lookup, BCrypt, DTO validation, MapStruct, đăng ký và avatar. Bằng chứng SQL Server thật được nêu riêng, không gộp vào số test này.

## 14. Sự cố thường gặp

| Triệu chứng | Kiểm tra/khắc phục |
|---|---|
| `UnsatisfiedLinkError` khi dùng Integrated Security | Đảm bảo JVM 64-bit, JDBC và `mssql-jdbc_auth` cùng phiên bản/kiến trúc; đặt đúng thư mục DLL trong `java.library.path` hoặc `PATH`, rồi khởi động lại JVM. |
| Không tìm thấy instance | Xác nhận `MSSQL$MSSQLSERVER01` đang chạy; kiểm tra SQL Browser, TCP/IP, firewall và `instanceName` trong JDBC URL. |
| `Login failed` / không dùng được Windows Authentication | Kiểm tra tài khoản Windows đang chạy VS Code/ứng dụng có quyền trên `CustomLoginDB`; ứng dụng không nhận SQL username/password. |
| Hibernate schema validation thất bại | Đối chiếu tên/cột/kiểu/độ dài schema có sẵn với entity; không đổi `ddl-auto` khỏi `validate` trong cấu hình SQL Server và không sửa DB bằng cách tạo lại bảng. |
| Login luôn báo sai | Xác nhận cột `password` có BCrypt hash tương ứng, role liên kết đúng và `enabled=1`; không lưu password dạng rõ. |
| Không thể đăng ký | Kiểm tra username/email chưa tồn tại và database đã có `ROLE_USER`; ứng dụng cố ý không tạo role khi thiếu. |
| Maven không tải được dependency | Kiểm tra mạng/proxy/repository rồi chạy lại Maven Wrapper. |
| Bootstrap không có style | Kiểm tra kết nối tới CDN; CSS riêng được phục vụ tại `/css/app.css`. |

## 15. Kết luận

Các luồng mã nguồn và 20 kiểm thử H2/MockMvc cho đăng ký, đăng nhập, phân quyền, giao diện Thymeleaf, BCrypt và MapStruct đã được triển khai. Đăng ký mới và đăng nhập username/email cũng được chạy trên SQL Server thật; tài khoản kiểm chứng đã được dọn sau test.

## 16 Tài khoản test
admin01 MK: 123456
user01  MK: 123456
