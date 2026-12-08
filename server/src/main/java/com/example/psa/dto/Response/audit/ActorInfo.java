package com.example.psa.dto.response.audit;

import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The user behind an audit row, read from users/people rather than the stored username. */
public record ActorInfo(UUID id, String username, String firstName, String lastName) {

    /** "First Last", skipping blanks and the "-" placeholder V3 gave migrated accounts; null if nothing is left. */
    public String displayName() {
        String name = Stream.of(firstName, lastName)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !s.equals("-"))
                .collect(Collectors.joining(" "));
        return name.isEmpty() ? null : name;
    }
}
