package kr.ac.deu.lostfound;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

import java.util.Map;

@Configuration
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(JdbcTemplate jdbc) {
        return username -> jdbc.query("SELECT member_id,password_hash,role FROM MEMBER_ACCOUNT WHERE member_id=?",
                (rs, row) -> User.withUsername(rs.getString(1)).password(rs.getString(2))
                        .roles(rs.getString(3)).build(), username).stream().findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("회원 정보를 확인해 주세요."));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper mapper) throws Exception {
        var csrfRepository = new HttpSessionCsrfTokenRepository();
        csrfRepository.setHeaderName("X-CSRF-TOKEN");
        http.csrf(csrf -> csrf.csrfTokenRepository(csrfRepository))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/app.js", "/styles.css", "/style.css", "/favicon.svg", "/favicon.ico", "/assets/**", "/error").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET,
                        "/api/session", "/api/lookups", "/api/dashboard", "/api/items", "/api/items/*", "/api/storages").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/items/*").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/items/*").hasRole("ADMIN")
                .requestMatchers("/api/items/*/transfer", "/api/items/*/return", "/api/items/*/dispose").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginProcessingUrl("/api/login")
                .successHandler((request, response, authentication) -> json(mapper, response, 200, "로그인했습니다."))
                .failureHandler((request, response, exception) -> json(mapper, response, 401, "아이디 또는 비밀번호를 확인해 주세요."))
                .permitAll())
            .logout(logout -> logout.logoutUrl("/api/logout")
                .logoutSuccessHandler((request, response, authentication) -> json(mapper, response, 200, "로그아웃했습니다.")))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, exception) -> json(mapper, response, 401, "로그인이 필요합니다."))
                .accessDeniedHandler((request, response, exception) -> json(mapper, response, 403, "권한이 없거나 보안 토큰이 만료되었습니다. 새로고침 후 다시 시도해 주세요.")));
        return http.build();
    }

    private static void json(ObjectMapper mapper, HttpServletResponse response, int status, String message) throws java.io.IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        mapper.writeValue(response.getWriter(), Map.of("message", message));
    }
}
