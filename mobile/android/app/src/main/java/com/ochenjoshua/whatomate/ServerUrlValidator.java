package com.ochenjoshua.whatomate;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Validates and normalizes the HTTPS origin (and optional base path) of a Whatomate server. */
public final class ServerUrlValidator {
    private ServerUrlValidator() {}

    public static Result validate(String input) {
        if (input == null || input.trim().isEmpty()) {
            return Result.error("Enter your Whatomate web address.");
        }

        String value = input.trim();
        if (!value.contains("://")) {
            value = "https://" + value;
        }
        final URI parsed;
        try {
            parsed = new URI(value);
        } catch (URISyntaxException exception) {
            return Result.error("Enter a complete address such as https://chat.example.com.");
        }

        if (!"https".equalsIgnoreCase(parsed.getScheme())) {
            return Result.error("The address must start with https://.");
        }
        if (parsed.getHost() == null || parsed.getHost().isBlank()) {
            return Result.error("The address needs a valid host name.");
        }
        if (parsed.getRawUserInfo() != null) {
            return Result.error("Do not put a user name or password in the address.");
        }
        if (parsed.getRawQuery() != null || parsed.getRawFragment() != null) {
            return Result.error("Remove the question mark or page fragment from the address.");
        }
        if (parsed.getPort() == 0 || parsed.getPort() < -1 || parsed.getPort() > 65535) {
            return Result.error("The address has an invalid port.");
        }

        String originalRawPath = parsed.getRawPath();
        String rawPath = (originalRawPath == null || originalRawPath.isEmpty()) ? "/" : originalRawPath;
        if (rawPath.contains("\\")) {
            return Result.error("The address path is not valid.");
        }
        if (originalRawPath != null && !originalRawPath.isEmpty()
            && !parsed.normalize().getRawPath().equals(originalRawPath)) {
            return Result.error("Remove . or .. from the address path.");
        }

        while (rawPath.length() > 1 && rawPath.endsWith("/")) {
            rawPath = rawPath.substring(0, rawPath.length() - 1);
        }

        try {
            URI normalized = new URI(
                "https",
                null,
                parsed.getHost().toLowerCase(Locale.ROOT),
                parsed.getPort(),
                rawPath,
                null,
                null
            );
            String result = normalized.toASCIIString();
            if (result.endsWith("/") && rawPath.equals("/")) {
                result = result.substring(0, result.length() - 1);
            }
            return Result.ok(result);
        } catch (URISyntaxException exception) {
            return Result.error("The address could not be normalized.");
        }
    }

    public static String setupStatusEndpoint(String normalizedBaseUrl) {
        return normalizedBaseUrl + "/api/setup/status";
    }

    public static final class Result {
        public final boolean valid;
        public final String normalizedUrl;
        public final String error;

        private Result(boolean valid, String normalizedUrl, String error) {
            this.valid = valid;
            this.normalizedUrl = normalizedUrl;
            this.error = error;
        }

        private static Result ok(String normalizedUrl) {
            return new Result(true, normalizedUrl, null);
        }

        private static Result error(String error) {
            return new Result(false, null, error);
        }
    }
}
