package com.lb_calc_web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Добавляет адрес страницы-источника запроса в контекст логирования. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RefererLoggingFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String referer = request.getHeader("Referer");
    if (referer == null || referer.isBlank()) {
      MDC.put("referer", "-");
    } else {
      int queryStart = referer.indexOf('?');
      int fragmentStart = referer.indexOf('#');
      int end = referer.length();
      if (queryStart >= 0) {
        end = Math.min(end, queryStart);
      }
      if (fragmentStart >= 0) {
        end = Math.min(end, fragmentStart);
      }
      MDC.put("referer", referer.substring(0, end).replace('\n', ' ').replace('\r', ' '));
    }

    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove("referer");
    }
  }
}
