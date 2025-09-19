package org.example.digitalwallet.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to apply custom rate limits to specific endpoints
 */
@Target({ ElementType.METHOD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * Custom requests per minute limit for this endpoint.
     * If not specified, uses the default role-based limits.
     */
    int value() default -1;

    /**
     * Whether this endpoint should be excluded from rate limiting
     */
    boolean disabled() default false;

}