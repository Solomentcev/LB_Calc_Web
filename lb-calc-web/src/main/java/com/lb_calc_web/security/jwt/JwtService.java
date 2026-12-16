package com.lb_calc_web.security.jwt;

import com.lb_calc_web.security.EmployeePrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Key;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

/** Сервис создания, проверки и извлечения данных из JWT-токенов. */
@Service
public class JwtService {

  private static final Logger logger = LoggerFactory.getLogger(JwtService.class);

  @Value("${jwt.secret.access}")
  private String jwtAccessSecret;

  @Value("${jwt.secret.refresh}")
  private String jwtRefreshSecret;

  @Value("${jwt.expiration.access}")
  private long accessExpiration;

  @Value("${jwt.expiration.refresh}")
  private long refreshExpiration;

  @Value("${jwt.cookie.secure:${server.ssl.enabled:false}}")
  private boolean secureCookies;

  /** Извлекает адрес электронной почты из subject токена. */
  public String extractEmail(String token) {

    Claims claims = getAccessClaims(token);

    String subject = claims.getSubject();

    if (subject == null || subject.isBlank()) {
      throw new JwtException("Access token does not contain subject");
    }

    return subject;
  }

  /** Проверяет подпись и срок действия access token и возвращает его claims. */
  public Claims getAccessClaims(String token) {

    return parseClaimsStrict(token, jwtAccessSecret, "access");
  }

  /** Проверяет подпись и срок действия refresh token и возвращает его claims. */
  public Claims getRefreshClaims(String token) {

    return parseClaimsStrict(token, jwtRefreshSecret, "refresh");
  }

  /** Создаёт access token для аутентифицированного сотрудника. */
  public String generateAccessToken(EmployeePrincipal principal) {

    return Jwts.builder()
        .claim("id", principal.getId())
        .claim("role", principal.getRole())
        .claim("type", "access")
        .setSubject(principal.getUsername())
        .setIssuedAt(new Date())
        .setExpiration(new Date(System.currentTimeMillis() + accessExpiration))
        .signWith(getSigningKey(jwtAccessSecret), SignatureAlgorithm.HS256)
        .compact();
  }

  /** Создаёт refresh token для аутентифицированного сотрудника. */
  public String generateRefreshToken(EmployeePrincipal principal) {

    return Jwts.builder()
        .setSubject(principal.getUsername())
        .claim("ver", UUID.randomUUID().toString())
        .claim("type", "refresh")
        .setIssuedAt(new Date())
        .setExpiration(new Date(System.currentTimeMillis() + refreshExpiration))
        .signWith(getSigningKey(jwtRefreshSecret), SignatureAlgorithm.HS256)
        .compact();
  }

  /** Проверяет, истёк ли срок действия токена. */
  public boolean isExpired(Claims claims) {

    Date expiration = claims.getExpiration();

    if (expiration == null) {
      throw new JwtException("Token claims do not contain expiration");
    }

    return expiration.before(new Date());
  }

  /** Проверяет, что claims относятся к access token. */
  public boolean isAccess(Claims claims) {

    return "access".equals(claims.get("type"));
  }

  /** Проверяет, что claims относятся к refresh token. */
  public boolean isRefresh(Claims claims) {

    return "refresh".equals(claims.get("type"));
  }

  /** Проверяет корректность access token без распространения JWT-исключений. */
  public boolean isValidatedAccessToken(String accessToken) {

    return isValidatedToken(accessToken, jwtAccessSecret, "access");
  }

  /** Проверяет корректность refresh token без распространения JWT-исключений. */
  public boolean isValidatedRefreshToken(String refreshToken) {

    return isValidatedToken(refreshToken, jwtRefreshSecret, "refresh");
  }

  private boolean isValidatedToken(
      @NonNull String token, @NonNull String secretKey, @NonNull String tokenKind) {

    try {

      Claims claims = parseClaimsStrict(token, secretKey, tokenKind);

      if ("access".equals(tokenKind) && !isAccess(claims)) {

        return false;
      }

      // parseClaimsStrict уже отклоняет просроченные токены.
      return !"refresh".equals(tokenKind) || isRefresh(claims);

    } catch (JwtException e) {

      logger.debug("[JWT][validate:{}] invalid token", tokenKind);

      return false;
    }
  }

  private Key getSigningKey(String secretKey) {

    byte[] keyBytes = Decoders.BASE64URL.decode(secretKey);

    return Keys.hmacShaKeyFor(keyBytes);
  }

  /** Создаёт защищённую cookie для access token. */
  public Cookie generateAccessTokenCookie(String token) {
    return createTokenCookie(
        "jwtAccess", token, (int) TimeUnit.MILLISECONDS.toSeconds(accessExpiration));
  }

  /** Создаёт защищённую cookie для refresh token. */
  public Cookie generateRefreshTokenCookie(String token) {
    return createTokenCookie(
        "jwtRefresh", token, (int) TimeUnit.MILLISECONDS.toSeconds(refreshExpiration));
  }

  /** Удаляет access- и refresh-cookie с теми же атрибутами, с которыми они создаются. */
  public void clearTokenCookies(HttpServletResponse response) {
    response.addCookie(createTokenCookie("jwtAccess", "", 0));
    response.addCookie(createTokenCookie("jwtRefresh", "", 0));
  }

  private Cookie createTokenCookie(String name, String value, int maxAge) {
    Cookie cookie = new Cookie(name, value);
    cookie.setHttpOnly(true);
    cookie.setSecure(secureCookies);
    cookie.setPath("/");
    cookie.setAttribute("SameSite", "Lax");
    cookie.setMaxAge(maxAge);
    return cookie;
  }

  private Claims parseClaimsStrict(String token, String secretKey, String tokenKind) {

    try {

      return Jwts.parserBuilder()
          .setSigningKey(getSigningKey(secretKey))
          .build()
          .parseClaimsJws(token)
          .getBody();

    } catch (ExpiredJwtException e) {

      logger.debug("[JWT][parse:{}] expired token", tokenKind);

      throw new JwtException(tokenKind + " token is expired", e);

    } catch (UnsupportedJwtException e) {

      throw new JwtException(tokenKind + " token format is unsupported", e);

    } catch (MalformedJwtException e) {

      throw new JwtException(tokenKind + " token is malformed", e);

    } catch (SecurityException | SignatureException e) {

      throw new JwtException(tokenKind + " token signature is invalid", e);

    } catch (IllegalArgumentException e) {

      throw new JwtException(tokenKind + " token is empty or illegal", e);

    } catch (JwtException e) {

      throw new JwtException("Cannot parse " + tokenKind + " token", e);
    }
  }
}
