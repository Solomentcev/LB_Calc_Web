package com.lb_calc_web.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.jsonwebtoken.JwtException;
import jakarta.security.auth.message.AuthException;
import jakarta.validation.ConstraintViolationException;
import java.util.NoSuchElementException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;




/** Проверяет классификацию REST-ошибок и отсутствие утечки внутренних сообщений. */
class RestExceptionHandlerTest {

  private final RestExceptionHandler handler = new RestExceptionHandler();

  @Test
  void authenticationFailure_shouldReturn401WithoutCredentialsDetails() throws Exception {
    var response =
        handler.handleAuthenticationFailure(new AuthException("Пароль не должен попадать в ответ"));

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    assertEquals("Неверные учётные данные", response.getBody().getMessage());
    assertFalse(response.getBody().getMessage().contains("Пароль"));
  }

  @Test
  void invalidJwt_shouldReturn401() {
    var response = handler.handleInvalidToken(new JwtException("Внутренняя причина"));

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    assertEquals("Недействительный или просроченный токен", response.getBody().getMessage());
  }

  @Test
  void accessDenied_shouldReturn403() {
    var response = handler.handleAccessDenied(new AccessDeniedException("Внутренняя причина"));

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals("Недостаточно прав для выполнения операции", response.getBody().getMessage());
  }

  @Test
  void notAcceptable_shouldReturn406() {
    var response =
        handler.handleNotAcceptable(new HttpMediaTypeNotAcceptableException("text/plain"));

    assertEquals(HttpStatus.NOT_ACCEPTABLE, response.getStatusCode());
    assertEquals("Формат ответа не поддерживается", response.getBody().getMessage());
  }

  @Test
  void unsupportedMediaType_shouldReturn415() {
    var response =
        handler.handleUnsupportedMediaType(new HttpMediaTypeNotSupportedException("text/plain"));

    assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
    assertEquals("Формат содержимого запроса не поддерживается", response.getBody().getMessage());
  }

  @Test
  void notFound_shouldReturn404WithoutInternalDetails() {
    var response =
        handler.handleNotFound(new NoSuchElementException("Внутренний идентификатор"));

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("Запрашиваемый объект не найден", response.getBody().getMessage());
    assertFalse(response.getBody().getMessage().contains("Внутренний идентификатор"));
  }

  @Test
  void constraintViolation_shouldReturn400() {
    var response =
        handler.handleBadRequest(
            new ConstraintViolationException("Некорректный параметр", Set.of()));

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals("Некорректный запрос", response.getBody().getMessage());
  }

  @Test
  void methodNotSupported_shouldReturn405() {
    var response =
        handler.handleMethodNotSupported(
            new HttpRequestMethodNotSupportedException("PUT"));

    assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
    assertEquals("HTTP-метод не поддерживается", response.getBody().getMessage());
  }

  @Test
  void conflict_shouldReturn409WithoutDatabaseDetails() {
    var response = handler.handleConflict(new DataIntegrityViolationException("SQL и имя таблицы"));

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(
        "Операцию невозможно выполнить из-за текущего состояния данных",
        response.getBody().getMessage());
    assertFalse(response.getBody().getMessage().contains("SQL"));
  }

  @Test
  void unexpected_shouldReturn500WithoutExceptionMessage() {
    var response = handler.handleUnexpected(new RuntimeException("Секретные данные"));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    assertEquals("Внутренняя ошибка сервера", response.getBody().getMessage());
  }
}
