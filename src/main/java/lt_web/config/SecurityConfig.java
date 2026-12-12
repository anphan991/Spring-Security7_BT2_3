package lt_web.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lt_web.entity.User;
import lt_web.repository.UserJpaRepository;
import lt_web.security.CustomUserDetails;
import lt_web.security.CustomUserDetailsService;
import lt_web.security.LegacyAwarePasswordEncoder;
import lt_web.security.RememberTokenSecurityFilter;
import lt_web.services.RememberMeService;
import lt_web.utils.Constant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final CustomUserDetailsService userDetailsService;
    private final UserJpaRepository userJpaRepository;
    private final RememberMeService rememberMeService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new LegacyAwarePasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        RememberTokenSecurityFilter rememberTokenFilter = new RememberTokenSecurityFilter(rememberMeService);

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/index",
                                "/login",
                                "/register",
                                "/verify-otp",
                                "/resend-otp",
                                "/register/resend-otp",
                                "/resend-register-otp",
                                "/forgot-password",
                                "/reset-password",
                                "/access-denied",
                                "/error",
                                "/assets/**",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/uploads/**",
                                "/image",
                                "/video-file",
                                "/h2-console/**"
                        ).permitAll()
                        .requestMatchers("/admin/user/**", "/users/**", "/dashboard").hasRole("ADMIN")
                        .requestMatchers("/admin/**", "/manager/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/home", "/waiting", "/profile", "/products/**", "/video/**", "/categories/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(authenticationSuccessHandler())
                        .failureHandler(authenticationFailureHandler())
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessHandler(logoutSuccessHandler())
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", Constant.COOKIE_REMEMBER, Constant.LEGACY_COOKIE_REMEMBER)
                        .permitAll()
                )
                .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"))
                .sessionManagement(session -> session
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(false)
                )
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .addFilterBefore(rememberTokenFilter, AnonymousAuthenticationFilter.class)
                .addFilterAfter(eagerCsrfTokenFilter(), CsrfFilter.class);

        return http.build();
    }

    // nap token csrf truoc khi thymeleaf render de khong bi loi session sau khi commit buffer
    private OncePerRequestFilter eagerCsrfTokenFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                String uri = request.getRequestURI();
                String ctx = request.getContextPath();
                String path = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx))
                        ? uri.substring(ctx.length()) : uri;
                return path.startsWith("/assets/") || path.startsWith("/image") || path.startsWith("/video-file");
            }

            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain) throws ServletException, IOException {
                CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
                if (csrfToken != null) {
                    csrfToken.getToken();
                }
                filterChain.doFilter(request, response);
            }
        };
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        SavedRequestAwareAuthenticationSuccessHandler delegate = new SavedRequestAwareAuthenticationSuccessHandler();
        delegate.setDefaultTargetUrl("/waiting");
        delegate.setAlwaysUseDefaultTargetUrl(false);

        return (request, response, authentication) -> {
            Object principalObj = authentication.getPrincipal();
            if (principalObj instanceof CustomUserDetails cud) {
                User user = userJpaRepository.findById(cud.getId()).orElse(null);
                if (user != null) {
                    String rawPassword = request.getParameter("password");
                    if (rawPassword != null && !rawPassword.isBlank()
                            && !LegacyAwarePasswordEncoder.isBcrypt(user.getPassWord())) {
                        user.setPassWord(passwordEncoder().encode(rawPassword));
                        userJpaRepository.save(user);
                    }

                    HttpSession session = request.getSession(true);
                    session.setAttribute(Constant.SESSION_ACCOUNT, user);
                    session.setAttribute(Constant.SESSION_USERNAME, user.getUserName());
                    session.removeAttribute("loginDraftUsername");
                    session.removeAttribute("unactivatedEmail");

                    if ("on".equals(request.getParameter("remember"))) {
                        saveRememberCookie(request, response, user);
                    } else {
                        revokeRememberCookie(request, response);
                    }
                }
            }
            delegate.onAuthenticationSuccess(request, response, authentication);
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            String submitted = request.getParameter("username");
            String trimmed = submitted == null ? "" : submitted.trim();
            HttpSession session = request.getSession(true);
            session.setAttribute("loginDraftUsername", trimmed);
            session.removeAttribute("unactivatedEmail");

            if (exception instanceof DisabledException && !trimmed.isEmpty()) {
                List<User> matches = userJpaRepository.findByLoginWithRole(trimmed);
                if (!matches.isEmpty() && matches.get(0).getEmail() != null && !matches.get(0).getEmail().isBlank()) {
                    session.setAttribute("unactivatedEmail", matches.get(0).getEmail());
                    response.sendRedirect(request.getContextPath() + "/login?unactivated=true");
                    return;
                }
            }
            response.sendRedirect(request.getContextPath() + "/login?error=true");
        };
    }

    @Bean
    public LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) -> {
            revokeRememberCookie(request, response);
            response.sendRedirect(request.getContextPath() + "/login?signedOut=1");
        };
    }

    private void saveRememberCookie(HttpServletRequest request, HttpServletResponse response, User user) {
        String rawToken = rememberMeService.issue(user);
        Cookie cookie = new Cookie(Constant.COOKIE_REMEMBER, rawToken);
        cookie.setMaxAge(RememberMeService.COOKIE_MAX_AGE_SECONDS);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private void revokeRememberCookie(HttpServletRequest request, HttpServletResponse response) {
        String rawToken = getCookieValue(request, Constant.COOKIE_REMEMBER);
        if (rawToken != null && !rawToken.isBlank()) {
            rememberMeService.revoke(rawToken);
        }
        clearCookie(response, Constant.COOKIE_REMEMBER);
        clearCookie(response, Constant.LEGACY_COOKIE_REMEMBER);
    }

    private void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
