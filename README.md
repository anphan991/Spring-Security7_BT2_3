# BT 10 - Spring Boot 4.1.1 + Spring Security 7 + Nimbus JOSE + JWT

## Nội dung thực hiện
- **Nền tảng chức năng & UI từ `BT_SpringSecurity_7`**:
  - Spring Boot 4.1.1 + Spring Security 7 + MapStruct 1.6.3 + Thymeleaf Layout Dialect + Bootstrap 5.3.3.
  - Xác thực form web (`SecurityFilterChain`, `DaoAuthenticationProvider`, `BCryptPasswordEncoder` hỗ trợ nâng cấp hash cũ), Remember-Me token cookie, OTP Gmail (đăng ký, quên mật khẩu, đổi email), Cloudinary upload, CRUD `Product`, `Category`, `User`, `Video`, `Dashboard`, `Profile`.
- **Bài tập 10 — JWT với thư viện Nimbus JOSE + JWT (`com.nimbusds:nimbus-jose-jwt:10.0.1`)**:
  - Thay thế JJWT bằng **Nimbus JOSE + JWT** (`OctetSequenceKey`, `JWSHeader`, `JWSAlgorithm.HS256`, `JWTClaimsSet`, `SignedJWT`, `MACSigner`, `MACVerifier`) trong `JwtService`.
  - Filter `JwtAuthenticationFilter` xác thực `Authorization: Bearer <token>` cho các API stateless (`/auth/**`, `/users/me`, `/users/`, `/api/**`), giữ nguyên session-based Web UI ở filter chain thứ hai.
  - `GlobalExceptionHandler` (`@RestControllerAdvice`) trả chuẩn RFC 9457 `ProblemDetail` (`401` cho sai thông tin / JWT sai chữ ký / JWT sai định dạng / JWT hết hạn / thiếu token; `403` cho tài khoản bị khóa hoặc không đủ quyền).
  - REST Controllers:
    - `POST /auth/signup` — Đăng ký tài khoản mới cho REST API.
    - `POST /auth/login` — Đăng nhập (hỗ trợ email hoặc username) trả `LoginResponse { token, expiresIn, tokenType, ... }`.
    - `POST /auth/inspect` — Giải mã & kiểm tra chữ ký JWT bằng Nimbus JOSE + JWT.
    - `GET /users/me` — Trả thông tin người dùng hiện tại từ Bearer JWT.
    - `GET /users/` (và `GET /users` kèm header `Authorization`) — Trả danh sách người dùng JSON.
  - Giao diện AJAX + UI đồng bộ theme `ShopSpringBoot`:
    - `GET /user/profile` (hoặc `/jwt`) + `static/js/mainjs.js`: đăng nhập/đăng ký qua AJAX, lưu `localStorage.token`, hiển thị thông tin người dùng, kiểm tra cấu trúc Header/Payload/Signature bằng Nimbus và test các endpoint API / lỗi 401.
    - `GET /login`: giữ nguyên form login truyền thống và bổ sung nút **Đăng nhập JWT (Nimbus AJAX)**.

## Chạy ứng dụng
- Port mặc định: `8085`
- Database mặc định: MySQL 8.0 (`bt_spring_security_7`), kèm profile dự phòng `h2` (`-Dspring-boot.run.profiles=h2`) và `sqlserver` (`-Dspring-boot.run.profiles=sqlserver`).
- Tài khoản mẫu: `admin` / `123456` (Admin) và `user01` (`user01@gmail.com`) / `123456` (User).
# BT10-
