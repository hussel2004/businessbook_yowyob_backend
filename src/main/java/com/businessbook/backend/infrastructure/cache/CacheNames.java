package com.businessbook.backend.infrastructure.cache;

/**
 * Constants for cache names used across the application.
 */
public final class CacheNames {

    private CacheNames() {
        // Prevent instantiation
    }

    // Organization caches
    public static final String ORGANIZATIONS = "organizations";
    public static final String ORGANIZATION_BY_SLUG = "organization-by-slug";
    public static final String ORGANIZATION_STATS = "organization-stats";

    // User caches
    public static final String USERS = "users";
    public static final String USER_BY_EMAIL = "user-by-email";

    // Search caches
    public static final String SEARCH_RESULTS = "search-results";
    public static final String CATEGORIES = "categories";
    public static final String FEATURED_ORGANIZATIONS = "featured-organizations";

    // Review caches
    public static final String REVIEWS = "reviews";
    public static final String RATING_SUMMARY = "rating-summary";

    // Promotion caches
    public static final String PROMOTIONS = "promotions";
    public static final String FEATURED_PROMOTIONS = "featured-promotions";

    // Analytics caches
    public static final String ANALYTICS_DASHBOARD = "analytics-dashboard";

    // Session/Rate limiting
    public static final String RATE_LIMIT = "rate-limit";
    public static final String SESSION = "session";
}
