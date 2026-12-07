package com.lb_calc_web.security.jwt;

import java.util.Objects;

/** Пара JWT-токенов, возвращаемая прикладным сервисом аутентификации; оба значения обязательны. */
public record AuthTokens(String accessToken, String refreshToken) {

  /** Проверяет обязательные значения пары токенов при создании записи.
   *
   * @param accessToken JWT-токен доступа
   * @param refreshToken JWT-токен обновления
   */
  public AuthTokens(String accessToken, String refreshToken) {
    this.accessToken = Objects.requireNonNull(accessToken, "Access token не должен быть null");
    this.refreshToken = Objects.requireNonNull(refreshToken, "Refresh token не должен быть null");
  }
}
