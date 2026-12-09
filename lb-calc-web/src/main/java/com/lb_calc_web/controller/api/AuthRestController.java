package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResult;
import com.lb_calc_web.dto.EmployeeDTO;
import com.lb_calc_web.dto.JwtResponse;
import com.lb_calc_web.dto.LoginRequest;
import com.lb_calc_web.dto.RegistrationDTO;
import com.lb_calc_web.mapper.dto.EmployeeDtoMapper;
import com.lb_calc_web.security.jwt.AuthTokens;
import com.lb_calc_web.security.jwt.JwtService;
import com.lb_calc_web.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.security.auth.message.AuthException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



/** REST-контроллер аутентификации, регистрации, обновления токенов и выхода пользователя. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Аутентификация", description = "Вход, регистрация, обновление токенов и выход")
public class AuthRestController {
  private final AuthService authService;
  private final JwtService jwtService;

  /** Создаёт REST-контроллер аутентификации.
   *
   * @param authService сервис регистрации, входа и обновления токенов
   * @param jwtService сервис формирования и удаления JWT-cookie
   */
  public AuthRestController(AuthService authService, JwtService jwtService) {
    this.authService = authService;
    this.jwtService = jwtService;
  }

  /** Выполняет вход по учётным данным и возвращает пару JWT-токенов. */
  @Operation(
      summary = "Войти в систему",
      description = "Проверяет учётные данные и возвращает access- и refresh-токены.")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/InvalidCredentials")
  @ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @PostMapping("/login")
  public ResponseEntity<ApiResult<JwtResponse>> login(
      @RequestBody @Valid LoginRequest loginRequest) throws AuthException {
    AuthTokens tokens = authService.login(loginRequest.getEmail(), loginRequest.getPassword());
    JwtResponse response = new JwtResponse(tokens.accessToken(), tokens.refreshToken());
    return ResponseEntity.ok(ApiResult.success("Вход выполнен успешно", response));
  }

  /** Регистрирует пользователя с ролью по умолчанию. */
  @ApiResponse(
      responseCode = "201",
      description = "Пользователь зарегистрирован")
  @Operation(
      summary = "Зарегистрировать пользователя",
      description = "Создаёт учётную запись с ролью по умолчанию.")
  
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @PostMapping("/registration")
  public ResponseEntity<ApiResult<EmployeeDTO>> registration(
      @RequestBody @Valid RegistrationDTO registrationDTO) {
    EmployeeDTO employee =
        EmployeeDtoMapper.toDto(
            authService.registration(
                registrationDTO.getFirstName(),
                registrationDTO.getLastName(),
                registrationDTO.getEmail(),
                registrationDTO.getPassword(),
                registrationDTO.getConfirmPassword()));
    ApiResult<EmployeeDTO> response =
        ApiResult.success("Регистрация завершена успешно", employee);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /** Обновляет пару JWT-токенов по refresh token из заголовка запроса. */
  @Operation(
      summary = "Обновить токены",
      description = "Выдаёт новую пару токенов по обязательному заголовку Refresh-Token.")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/InvalidRefreshToken")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @PostMapping("/refresh")
  public ResponseEntity<ApiResult<JwtResponse>> refresh(
      @Parameter(
              name = "Refresh-Token",
              description =
                  "Действующий refresh token, полученный при входе или предыдущем обновлении.",
              required = true)
          @RequestHeader("Refresh-Token")
          String refreshToken) {
    if (refreshToken.isBlank()) {
      throw new IllegalArgumentException("Refresh token is missing");
    }

    AuthTokens tokens = authService.refresh(refreshToken);
    JwtResponse response = new JwtResponse(tokens.accessToken(), tokens.refreshToken());
    ApiResult<JwtResponse> body = ApiResult.success("Токены обновлены успешно", response);
    return ResponseEntity.ok(body);
  }

  /** Завершает клиентскую сессию, удаляя access- и refresh-cookie. */
  @Operation(summary = "Выйти из системы", description = "Очищает клиентские cookie с токенами.")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @PostMapping("/logout")
  public ResponseEntity<ApiResult<Void>> logout(HttpServletResponse response) {
    jwtService.clearTokenCookies(response);
    ApiResult<Void> responseBody = ApiResult.success("Выход выполнен успешно");

    return ResponseEntity.ok(responseBody);
  }
}
