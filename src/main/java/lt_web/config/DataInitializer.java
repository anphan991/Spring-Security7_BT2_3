package lt_web.config;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDateTime;
import lt_web.entity.Category;
import lt_web.entity.Product;
import lt_web.entity.Role;
import lt_web.entity.User;
import lt_web.repository.CategoryJpaRepository;
import lt_web.repository.ProductJpaRepository;
import lt_web.repository.RoleRepository;
import lt_web.repository.UserJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

// khoi tao roles, tai khoan mau, danh muc va san pham mau khi ung dung chay
@Configuration
public class DataInitializer {

    @Bean
    @Transactional
    CommandLineRunner initSecurityData(
            RoleRepository roleRepository,
            UserJpaRepository userRepository,
            CategoryJpaRepository categoryRepository,
            ProductJpaRepository productRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:24162004@student.hcmute.edu.vn}") String adminEmail,
            @Value("${ADMIN_PASSWORD:123456}") String adminPassword) {
        return args -> {
            Role adminRole = ensureRole(roleRepository, "ADMIN");
            Role managerRole = ensureRole(roleRepository, "MANAGER");
            Role userRole = ensureRole(roleRepository, "USER");

            User admin = userRepository.findFirstByUserName("admin").orElse(null);
            if (admin == null) {
                admin = new User();
                admin.setUserName("admin");
                admin.setEmail(adminEmail.toLowerCase());
                admin.setFullName("Phan Khánh An");
                admin.setPassWord(passwordEncoder.encode(adminPassword));
                admin.setAvatar(GlobalTemplateAdvice.DEFAULT_STUDENT_AVATAR);
                admin.setPhone("0901234567");
                admin.setCreatedDate(new Date(System.currentTimeMillis()));
                admin.setCreatedAt(LocalDateTime.now());
                admin.setStatus(1);
                admin.setRole(adminRole);
                admin = userRepository.save(admin);
            } else {
                boolean changed = false;
                if (admin.getRole() == null) {
                    admin.setRole(adminRole);
                    changed = true;
                }
                if (admin.getAvatar() == null || admin.getAvatar().isBlank()) {
                    admin.setAvatar(GlobalTemplateAdvice.DEFAULT_STUDENT_AVATAR);
                    changed = true;
                }
                if (admin.getFullName() == null || admin.getFullName().isBlank()) {
                    admin.setFullName("Phan Khánh An");
                    changed = true;
                }
                if (changed) {
                    admin = userRepository.save(admin);
                }
            }

            User user01 = userRepository.findFirstByUserName("user01").orElse(null);
            if (user01 == null) {
                user01 = new User();
                user01.setUserName("user01");
                user01.setEmail("user01@gmail.com");
                user01.setFullName("Nguyễn Hữu Trung");
                user01.setPassWord(passwordEncoder.encode("123456"));
                user01.setAvatar("default-men.svg");
                user01.setPhone("0909888777");
                user01.setCreatedDate(new Date(System.currentTimeMillis()));
                user01.setCreatedAt(LocalDateTime.now());
                user01.setStatus(1);
                user01.setRole(userRole);
                user01 = userRepository.save(user01);
            }

            // gan role cho cac user cu neu role_id bi null
            for (User existing : userRepository.findAll()) {
                if (existing.getRole() == null) {
                    if (existing.getRoleid() == 1) {
                        existing.setRole(adminRole);
                    } else if (existing.getRoleid() == 2) {
                        existing.setRole(managerRole);
                    } else {
                        existing.setRole(userRole);
                    }
                    userRepository.save(existing);
                }
            }

            if (categoryRepository.count() == 0) {
                Category men = new Category();
                men.setCatename("Quần Áo Nam");
                men.setIcon("default-men.svg");
                categoryRepository.save(men);

                Category women = new Category();
                women.setCatename("Quần Áo Nữ");
                women.setIcon("default-women.svg");
                categoryRepository.save(women);

                Category tech = new Category();
                tech.setCatename("Phụ Kiện Công Nghệ");
                tech.setIcon("default-category.svg");
                categoryRepository.save(tech);
            }

            if (productRepository.count() == 0) {
                Category defaultCat = categoryRepository.findAll().stream().findFirst().orElse(null);

                productRepository.save(Product.builder()
                        .name("Áo Khoác Bomber UTEShop")
                        .description("Áo khoác bomber chất liệu kaki thoáng mát, form rộng trẻ trung.")
                        .price(new BigDecimal("450000"))
                        .quantity(25)
                        .images("default-men.svg")
                        .status(1)
                        .createdAt(LocalDateTime.now().minusHours(4))
                        .user(admin)
                        .category(defaultCat)
                        .build());

                productRepository.save(Product.builder()
                        .name("Đầm Dự Tiệc Thanh Lịch")
                        .description("Thiết kế tinh tế, tôn dáng cho các buổi tiệc và sự kiện.")
                        .price(new BigDecimal("690000"))
                        .quantity(15)
                        .images("default-women.svg")
                        .status(1)
                        .createdAt(LocalDateTime.now().minusHours(2))
                        .user(admin)
                        .category(defaultCat)
                        .build());

                productRepository.save(Product.builder()
                        .name("Balo Laptop Chống Sốc 15.6 inch")
                        .description("Ngăn chống sốc dày dặn, chất liệu trượt nước dành cho sinh viên IT.")
                        .price(new BigDecimal("380000"))
                        .quantity(40)
                        .images("default-product.svg")
                        .status(1)
                        .createdAt(LocalDateTime.now().minusHours(1))
                        .user(user01)
                        .category(defaultCat)
                        .build());
            }
        };
    }

    private Role ensureRole(RoleRepository roleRepository, String name) {
        return roleRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> roleRepository.save(new Role(name)));
    }
}
