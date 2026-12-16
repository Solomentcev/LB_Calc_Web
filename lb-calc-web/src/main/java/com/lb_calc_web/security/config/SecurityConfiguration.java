package com.lb_calc_web.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lb_calc_web.controller.api.response.ApiResult;
import com.lb_calc_web.security.jwt.JwtAuthentificationFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Конфигурация Spring Security, правил доступа и фильтров аутентификации. */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

  private final JwtAuthentificationFilter jwtAuthentificationFilter;
  private final ObjectMapper objectMapper;

  /** Создаёт конфигурацию безопасности приложения.
   *
   * @param jwtAuthentificationFilter фильтр проверки JWT
   * @param objectMapper сериализатор REST-ответов
   */
  public SecurityConfiguration(
      JwtAuthentificationFilter jwtAuthentificationFilter, ObjectMapper objectMapper) {
    this.jwtAuthentificationFilter = jwtAuthentificationFilter;
    this.objectMapper = objectMapper;
  }

  /** Настраивает правила HTTP-доступа, аутентификацию и цепочку security-фильтров. */
  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/", "/login/**", "/registration/**", "/error")
                    .permitAll()
                    .requestMatchers(
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/v3/api-docs.yaml")
                    .permitAll()
                    .requestMatchers(
                        "/actuator/health", "/actuator/health/**", "/actuator/info",
                        "/actuator/prometheus")
                    .permitAll()
                    .requestMatchers(
                        "/api/v1/login", "/api/v1/registration",
                        "/api/v1/logout", "/api/v1/refresh")
                    .permitAll()
                    .requestMatchers("/employees/**", "/equipment/**", "/api/v1/equipment/**")
                    .hasAuthority("ROLE_ADMIN")
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(
            exceptionHandling ->
                exceptionHandling
                    .defaultAuthenticationEntryPointFor(
                        (request, response, exception) ->
                            writeApiError(
                                response, HttpStatus.UNAUTHORIZED, "Требуется аутентификация"),
                        request -> request.getRequestURI().startsWith("/api/"))
                    .defaultAccessDeniedHandlerFor(
                        (request, response, exception) ->
                            writeApiError(
                                response,
                                HttpStatus.FORBIDDEN,
                                "Недостаточно прав для выполнения операции"),
                        request -> request.getRequestURI().startsWith("/api/"))
                    .defaultAccessDeniedHandlerFor(
                        (request, response, exception) ->
                            response.sendError(HttpServletResponse.SC_FORBIDDEN),
                        request -> true)
                    .defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/login"), request -> true))
        .logout(
            logout ->
                logout
                    .logoutUrl("/logout")
                    .deleteCookies("jwtAccess", "jwtRefresh")
                    .logoutSuccessUrl("/"))
        .addFilterBefore(jwtAuthentificationFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  private void writeApiError(HttpServletResponse response, HttpStatus status, String message)
      throws IOException {
    response.setStatus(status.value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getOutputStream(), ApiResult.error(message));
  }

  /** Предоставляет BCrypt-кодировщик паролей для сервисов аутентификации. */
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }
}
