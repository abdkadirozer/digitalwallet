package org.example.digitalwallet.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.example.digitalwallet.annotation.Idempotent;
import org.example.digitalwallet.entity.IdempotencyKey;
import org.example.digitalwallet.service.IdempotencyService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Optional;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotentAspect {

    private final IdempotencyService idempotencyService;

    private final ObjectMapper objectMapper;

    @Around("@annotation(idempotent)")
    public Object handleIdempotentOperation(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        var request = getCurrentRequest();
        if (request == null) {
            log.warn("No HTTP request context found, bypassing idempotency check");
            return joinPoint.proceed();
        }

        // Extract idempotency key from header or generate one
        var idempotencyKey = extractIdempotencyKey(request, joinPoint, idempotent);
        if (idempotencyKey == null) {
            log.debug("No idempotency key provided, proceeding without idempotency check");
            return joinPoint.proceed();
        }

        var operationName = getOperationName(joinPoint, idempotent);

        // Check if operation already exists
        var existingOperation = idempotencyService.getExistingOperation(idempotencyKey);
        if (existingOperation.isPresent()) {
            var existing = existingOperation.get();

            if (existing.isProcessing()) {
                log.warn("Duplicate request detected for idempotency key: {}", idempotencyKey);
                return ResponseEntity.status(409)
                    .body("Operation already in progress for this idempotency key");
            }

            if (existing.isCompleted()) {
                log.info("Returning cached result for idempotency key: {}", idempotencyKey);
                return reconstructResponse(existing);
            }

            if (existing.isFailed()) {
                log.info("Previous operation failed for key: {}, retrying", idempotencyKey);
            }
        }

        // Start new idempotent operation
        var args = joinPoint.getArgs();
        idempotencyService.startOperation(idempotencyKey, operationName, args);

        try {
            // Execute the actual operation
            var result = joinPoint.proceed();

            // Complete the operation
            if (result instanceof ResponseEntity<?> responseEntity) {
                idempotencyService.completeOperation(
                    idempotencyKey, responseEntity.getBody(),
                    responseEntity.getStatusCode().value()
                );
            } else {
                idempotencyService.completeOperation(idempotencyKey, result, 200);
            }

            return result;

        } catch (Exception e) {
            // Fail the operation
            idempotencyService.failOperation(idempotencyKey, e.getMessage());
            throw e;
        }
    }

    private String extractIdempotencyKey(HttpServletRequest request, ProceedingJoinPoint joinPoint,
        Idempotent idempotent) {
        // First try to get from header
        var headerKey = request.getHeader("Idempotency-Key");
        if (headerKey != null && !headerKey.trim().isEmpty()) {
            return headerKey.trim();
        }

        // If not in header and this is a POST/PUT operation, generate based on request content
        var method = request.getMethod();
        if ("POST".equals(method) || "PUT".equals(method)) {
            return generateKeyFromRequest(joinPoint);
        }

        return null;
    }

    private String generateKeyFromRequest(ProceedingJoinPoint joinPoint) {
        try {
            var args = joinPoint.getArgs();
            var argsString = objectMapper.writeValueAsString(args);

            var digest = MessageDigest.getInstance("SHA-256");
            var hash = digest.digest(argsString.getBytes("UTF-8"));

            var hexString = new StringBuilder();
            for (byte b : hash) {
                var hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return "auto-" + hexString.toString().substring(0, 16);
        } catch (Exception e) {
            log.warn("Failed to generate idempotency key from request", e);
            return idempotencyService.generateIdempotencyKey();
        }
    }

    private String getOperationName(ProceedingJoinPoint joinPoint, Idempotent idempotent) {
        if (idempotent.value() != null && !idempotent.value().trim().isEmpty()) {
            return idempotent.value();
        }

        var method = ((org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature()).getMethod();
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    private ResponseEntity<?> reconstructResponse(IdempotencyKey key) {
        try {
            if (key.getResponseData() != null) {
                // Try to deserialize the response
                var response = objectMapper.readValue(key.getResponseData(), Object.class);
                return ResponseEntity.status(key.getResponseStatus() != null ? key.getResponseStatus() : 200)
                    .body(response);
            }
            return ResponseEntity.status(key.getResponseStatus() != null ? key.getResponseStatus() : 200).build();
        } catch (Exception e) {
            log.warn("Failed to reconstruct response from idempotency key", e);
            return ResponseEntity.status(500).body("Failed to reconstruct cached response");
        }
    }

    private HttpServletRequest getCurrentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }

}