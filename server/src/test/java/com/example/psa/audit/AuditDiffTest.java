package com.example.psa.audit;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuditDiffTest {
    record Snap(String name, String tin, Integer age) {}

    @Test
    void recordsOnlyChangedFields_andMasksSensitiveOnes() {
        Map<String, Object> diff = AuditDiff.between(
                new Snap("Juan", "123456789", 30),
                new Snap("Juan", "987654321", null),
                Set.of("tin"));

        assertThat(diff).containsOnlyKeys("tin", "age");
        assertThat(diff.get("tin")).isEqualTo(AuditDiff.MASKED);
        @SuppressWarnings("unchecked") Map<String, Object> age = (Map<String, Object>) diff.get("age");
        assertThat(age).containsEntry("from", "30").containsEntry("to", null);
    }
}
