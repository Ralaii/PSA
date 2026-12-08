package com.example.psa.dto.response.jobposting;

import java.io.Serializable;

public record JobPostingCounts(
        long all,
        long draft,
        long posted,
        long closed
) implements Serializable {}