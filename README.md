# BT_SpringSecurity_7 - Spring Boot 4.1.1 + Spring Security 7 + MapStruct

## Nội dung thực hiện
- **Spring Boot 4.1.1 + Spring Security 7 + MapStruct 1.6.3**:
  - Xác thực `SecurityFilterChain`, `DaoAuthenticationProvider`, `BCryptPasswordEncoder` (hỗ trợ nâng cấp hash cũ), `CustomUserDetailsService` cho phép đăng nhập bằng **username hoặc email**.
  - Ghi nhận thông tin vào `HttpSession` + `SecurityContext`, hỗ trợ Remember-Me token cookie và phân quyền `ADMIN`, `MANAGER`, `USER` (`/dashboard`, `/users/**`, `/admin/**`, `/products/**`).
  - Tầng `UserMapper` và `ProductMapper` (MapStruct) chuyển đổi 2 chiều giữa DTO và Entity.
- **Entity & Quan hệ**:
  - `Role` - `User` (N-1), `User` - `Product` (1-N), `Category` - `Product` (1-N), `OtpToken`, `Video`, `RememberToken`.
- **Chức năng chính**:
  - Đăng ký tài khoản xác nhận OTP qua Gmail/SMTP, kích hoạt tài khoản, quên mật khẩu gửi OTP qua mail, đặt lại mật khẩu.
  - Hiển thị đầy đủ `images` (avatar), `fullName`, `username`, `email`, `role` tại `fragments/header.html` bằng Spring Security Thymeleaf.
  - CRUD bảng `Product` (`/products/**`), upload ảnh lên Cloudinary, tìm kiếm, lọc theo danh mục / user, phân trang, đếm tổng số `Product` và số `Product` của từng `User`.
  - CRUD bảng `User` (`/admin/user/list`, `/users`), `Category` (`/admin/category/list`), `Video` (`/video`), `Dashboard` (`/dashboard`), `Profile` (`/profile`).
- **Chạy ứng dụng**:
  - Port mặc định: `8085`
  - Database mặc định: MySQL 8.0 (`bt_spring_security_7`), kèm profile dự phòng `h2` (`-Dspring-boot.run.profiles=h2`) và `sqlserver` (`-Dspring-boot.run.profiles=sqlserver`).
  - Tài khoản mẫu: `admin` / `123456` (Admin) và `user01` (`user01@gmail.com`) / `123456` (User).
