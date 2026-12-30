package com.mohit.portfolio_backend.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Logger logger = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final Pattern VALID_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String suppliedId = request.getHeader(REQUEST_ID_HEADER);
        if (suppliedId == null) suppliedId = request.getHeader("X-Correlation-ID");
        String requestId = parseRequestId(suppliedId);
        String previousRequestId = MDC.get("requestId");
        long started = System.nanoTime();
        response.setHeader(REQUEST_ID_HEADER, requestId);
        MDC.put("requestId", requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            int status = response.getStatus();
            if (status >= 500) {
                logger.error("http_request method={} path={} status={} duration_ms={} request_id={}",
                        request.getMethod(), request.getRequestURI(), status,
                        (System.nanoTime() - started) / 1_000_000, requestId);
            } else if (status >= 400) {
                logger.warn("http_request method={} path={} status={} duration_ms={} request_id={}",
                        request.getMethod(), request.getRequestURI(), status,
                        (System.nanoTime() - started) / 1_000_000, requestId);
            } else {
                logger.info("http_request method={} path={} status={} duration_ms={} request_id={}",
                        request.getMethod(), request.getRequestURI(), status,
                        (System.nanoTime() - started) / 1_000_000, requestId);
            }
            if (previousRequestId == null) MDC.remove("requestId");
            else MDC.put("requestId", previousRequestId);
        }
    }

    private static String parseRequestId(String supplied) {
        if (supplied != null) {
            if (VALID_REQUEST_ID.matcher(supplied).matches()) return supplied;
        }
        return UUID.randomUUID().toString();
    }
}
