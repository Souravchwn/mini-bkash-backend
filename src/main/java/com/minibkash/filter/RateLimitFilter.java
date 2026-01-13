package com.minibkash.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minibkash.config.RateLimitConfig;
import com.minibkash.dto.response.ErrorResponse;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitConfig rateLimitConfig;
    private final ObjectMapper objectMapper;

    // Rate limits
    private static final int AUTH_CAPACITY = 5;
    private static final int AUTH_REFILL = 1;
    private static final Duration AUTH_DURATION = Duration.ofMinutes(1);

    private static final int API_CAPACITY = 100;
    private static final int API_REFILL = 10;
    private static final Duration API_DURATION = Duration.ofMinutes(1);

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        String key = resolveKey(request);

        Bucket bucket;
        if (path.startsWith("/auth/")) {
            bucket = rateLimitConfig.resolveBucket(key + ":auth", AUTH_CAPACITY, AUTH_REFILL, AUTH_DURATION);
        } else {
            bucket = rateLimitConfig.resolveBucket(key + ":api", API_CAPACITY, API_REFILL, API_DURATION);
        }

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
            filterChain.doFilter(request, response);
        } else {
            long waitForRefill = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(waitForRefill));
            
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            ErrorResponse errorResponse = ErrorResponse.builder()
                    .errorCode("RATE_LIMIT_EXCEEDED")
                    .message("Too many requests. Please try again later.")
                    .correlationId(UUID.randomUUID().toString())
                    .build();

            response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
            
            log.warn("Rate limit exceeded for key: {}, path: {}", key, path);
        }
    }

    private String resolveKey(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.isAuthenticated() 
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "user:" + authentication.getPrincipal();
        }
        
        String clientIp = getClientIP(request);
        return "ip:" + clientIp;
    }

    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isEmpty()) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
