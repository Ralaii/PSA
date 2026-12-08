package com.example.psa.dto.response.audit;

import java.util.UUID;

/** id -> display text, for naming the actor and target of audit rows. */
public record IdLabel(UUID id, String label) {}
