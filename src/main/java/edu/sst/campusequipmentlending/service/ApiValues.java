package edu.sst.campusequipmentlending.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class ApiValues {
    private ApiValues() {}

    static long validId(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID must be positive");
        }
        return id;
    }

    static String email(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    static String searchTag(String tag) {
        if (tag == null || tag.isBlank() || tag.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid tag is required");
        }
        return tag.strip();
    }

    static Set<String> tags(Set<String> values) {
        return values.stream()
                .map(tag -> tag.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
