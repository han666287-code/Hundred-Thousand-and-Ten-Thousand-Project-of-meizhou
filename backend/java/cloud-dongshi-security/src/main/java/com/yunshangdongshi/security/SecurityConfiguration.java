package com.yunshangdongshi.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/v1/system/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/automobile/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/tourism/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/government/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/announcements/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/shares/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/shares/*/visits").permitAll()
                        .requestMatchers(
                                "/api/v1/auth/admin/login",
                                "/api/v1/auth/admin/refresh",
                                "/api/v1/auth/wechat/login",
                                "/api/v1/auth/wechat/refresh",
                                "/api/v1/payments/callback",
                                "/api/v1/payments/refund-callback"
                        ).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.decoder(jwtDecoder)))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, error) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("""
                            {"code":"COMMON_401","message":"身份认证失败","data":null,"requestId":"unavailable"}
                            """);
                }))
                .build();
    }
}

