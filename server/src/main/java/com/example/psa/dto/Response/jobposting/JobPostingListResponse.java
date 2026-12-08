package com.example.psa.dto.response.jobposting;

import com.example.psa.dto.response.common.PageResponse;

import java.io.Serializable;

public record JobPostingListResponse(
        PageResponse<JobPostingSummary> page,
        JobPostingCounts counts
) implements Serializable {}