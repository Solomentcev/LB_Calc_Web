package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** DTO пары access и refresh JWT-токенов. */
@Schema(description = "Пара JWT-токенов, выдаваемая после входа или обновления токенов.")
public class JwtResponse {
  @Schema(
      description = "JWT access token для заголовка Authorization: Bearer.",
      example = "eyJhbGciOiJIUzI1NiJ9...",
      accessMode = Schema.AccessMode.READ_ONLY)
  private final String accessToken;

  @Schema(
      description = "JWT refresh token для обновления пары токенов.",
      example = "eyJhbGciOiJIUzI1NiJ9...",
      accessMode = Schema.AccessMode.READ_ONLY)
  private final String refreshToken;

  public String getAccessToken() {
    return accessToken;
  }

  public String getRefreshToken() {
    return refreshToken;
  }

  /** Создаёт DTO пары access и refresh токенов.
   *
   * @param accessToken токен доступа
   * @param refreshToken токен обновления
   */
  public JwtResponse(String accessToken, String refreshToken) {
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
  }
}
