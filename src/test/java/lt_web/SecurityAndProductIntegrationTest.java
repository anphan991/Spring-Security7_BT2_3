package lt_web;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import lt_web.dto.ProductDTO;
import lt_web.dto.UserDTO;
import lt_web.entity.OtpToken;
import lt_web.entity.Product;
import lt_web.entity.User;
import lt_web.mapper.ProductMapper;
import lt_web.mapper.UserMapper;
import lt_web.repository.ProductJpaRepository;
import lt_web.repository.UserJpaRepository;
import lt_web.services.EmailService;
import lt_web.services.OtpService;
import lt_web.services.ProductService;
import lt_web.utils.CloudinaryService;
import lt_web.utils.Constant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private OtpService otpService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private ProductService productService;

    @MockitoBean
    private EmailService emailService;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @Test
    void customLoginWithUsernameOrEmailShowsHeaderInfoAndEnforcesRoleAccess() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        // dang nhap bang email cho user01
        MvcResult userLoginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user01@gmail.com")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/waiting"))
                .andReturn();

        MockHttpSession userSession = (MockHttpSession) userLoginResult.getRequest().getSession(false);
        assertNotNull(userSession);
        assertNotNull(userSession.getAttribute(Constant.SESSION_ACCOUNT));

        // header.html hien thi fullName, username, email, role va nut dang xuat
        mockMvc.perform(get("/home").session(userSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Hữu Trung")))
                .andExpect(content().string(containsString("@user01")))
                .andExpect(content().string(containsString("user01@gmail.com")))
                .andExpect(content().string(containsString("USER")))
                .andExpect(content().string(containsString("Sản phẩm mới nhất")))
                .andExpect(content().string(containsString("Đăng xuất")));

        // user thuong truy cap dashboard/users bi chan 403
        mockMvc.perform(get("/dashboard").session(userSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/users").session(userSession))
                .andExpect(status().isForbidden());

        // logout bang spring security
        mockMvc.perform(post("/logout").with(csrf()).session(userSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?signedOut=1"));

        // dang nhap bang username cho admin
        MvcResult adminLoginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/waiting"))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) adminLoginResult.getRequest().getSession(false);
        assertNotNull(adminSession);

        mockMvc.perform(get("/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thống kê người dùng và sản phẩm")))
                .andExpect(content().string(containsString("user01")));

        mockMvc.perform(get("/admin/user/list").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tổng sản phẩm")))
                .andExpect(content().string(containsString("user01")));
    }

    @Test
    void registerVerifyOtpAndForgotPasswordResetFlowWorksWithSpringSecurity() throws Exception {
        String email = "otp_test_" + System.nanoTime() + "@example.com";
        String username = "otpuser_" + System.nanoTime();

        when(emailService.sendActivationOtp(anyString(), anyString(), anyString())).thenReturn(true);
        when(emailService.sendForgotPasswordOtp(anyString(), anyString(), anyString())).thenReturn(true);

        // dang ky -> gui otp -> chua kich hoat khong the login
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", username)
                        .param("fullname", "Nguoi Dung OTP")
                        .param("email", email)
                        .param("phone", "0912345678")
                        .param("password", "secret123")
                        .param("repassword", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/verify-otp*"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", email)
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?unactivated=true"));

        OtpToken actToken = otpService.getLatestValidOtp(email, OtpToken.TYPE_ACTIVATION);
        assertNotNull(actToken);

        mockMvc.perform(post("/verify-otp")
                        .with(csrf())
                        .param("email", email)
                        .param("type", OtpToken.TYPE_ACTIVATION)
                        .param("otp", actToken.getOtpCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?activated=1"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", email)
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/waiting"));

        // quen mat khau -> gui otp -> doi mat khau -> login mat khau moi
        mockMvc.perform(post("/forgot-password")
                        .with(csrf())
                        .param("email", email))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/verify-otp*"));

        OtpToken forgotToken = otpService.getLatestValidOtp(email, OtpToken.TYPE_FORGOT_PASSWORD);
        assertNotNull(forgotToken);

        MvcResult verifyForgot = mockMvc.perform(post("/verify-otp")
                        .with(csrf())
                        .param("email", email)
                        .param("type", "forgot")
                        .param("otp", forgotToken.getOtpCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/reset-password*"))
                .andReturn();

        MockHttpSession resetSession = (MockHttpSession) verifyForgot.getRequest().getSession(false);
        assertNotNull(resetSession);

        mockMvc.perform(post("/reset-password")
                        .with(csrf())
                        .session(resetSession)
                        .param("email", email)
                        .param("password", "newpass123")
                        .param("repassword", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?resetSuccess=1"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", username)
                        .param("password", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/waiting"));
    }

    @Test
    void mapstructDtoAndProductCrudSearchPaginationAndUserCountsWork() throws Exception {
        User user01 = userJpaRepository.findFirstByUserName("user01").orElseThrow();
        UserDTO mappedUserDto = userMapper.toDto(user01);
        assertEquals("user01", mappedUserDto.getUsername());
        assertEquals("USER", mappedUserDto.getRoleName());
        assertTrue(mappedUserDto.isEnabled());

        User mappedBackUser = userMapper.toEntity(mappedUserDto);
        assertEquals("user01", mappedBackUser.getUserName());

        long beforeUserCount = productService.countByUserId(user01.getId());

        when(cloudinaryService.saveImageWithCloudFallback(any(MultipartFile.class), anyString(), anyInt()))
                .thenReturn("https://res.cloudinary.com/demo/image/upload/sample-product.png");

        MvcResult loginRes = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user01")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);

        MockMultipartFile imageFile = new MockMultipartFile(
                "imageFile", "phone.png", "image/png", new byte[]{1, 2, 3, 4});

        mockMvc.perform(multipart("/products/add")
                        .file(imageFile)
                        .with(csrf())
                        .session(session)
                        .param("name", "Dien Thoai MapStruct Test")
                        .param("description", "San pham test upload Cloudinary va MapStruct")
                        .param("price", "12500000")
                        .param("quantity", "8")
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?saved=1"));

        long afterUserCount = productService.countByUserId(user01.getId());
        assertEquals(beforeUserCount + 1, afterUserCount);

        List<Product> createdList = productJpaRepository.findAll().stream()
                .filter(p -> "Dien Thoai MapStruct Test".equals(p.getName()))
                .toList();
        assertEquals(1, createdList.size());
        Product created = createdList.get(0);
        assertEquals("https://res.cloudinary.com/demo/image/upload/sample-product.png", created.getImages());

        ProductDTO dto = productMapper.toDto(created);
        assertEquals(user01.getId(), dto.getUserId());
        Product reverseEntity = productMapper.toEntity(dto);
        assertEquals("Dien Thoai MapStruct Test", reverseEntity.getName());

        mockMvc.perform(get("/products").session(session).param("keyword", "MapStruct Test").param("scope", "mine"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("myProductCount", afterUserCount))
                .andExpect(content().string(containsString("Dien Thoai MapStruct Test")));

        mockMvc.perform(multipart("/products/edit/" + created.getId())
                        .with(csrf())
                        .session(session)
                        .param("name", "Dien Thoai Cap Nhat")
                        .param("description", "Da cap nhat")
                        .param("price", "13000000")
                        .param("quantity", "12")
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?updated=1"));

        assertEquals("Dien Thoai Cap Nhat", productService.findById(created.getId()).getName());

        mockMvc.perform(post("/products/delete/" + created.getId())
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?deleted=1"));

        assertEquals(beforeUserCount, productService.countByUserId(user01.getId()));
    }
}
