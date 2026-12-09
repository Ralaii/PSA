package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.util.LikePattern;
import com.example.psa.dto.request.AddProjectRequest;
import com.example.psa.dto.request.UpdateProjectRequest;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.project.*;
import com.example.psa.dto.response.search.ProjectSearchResponse;
import com.example.psa.entity.Project;
import com.example.psa.enums.ProjectStatus;
import com.example.psa.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final RedisCache redisCache;

//  UPDATE PROJECT
    @Transactional
    public void updateProject(UUID projectId, UpdateProjectRequest request) {
        Project project =  projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found"));

        if (request.endDate() != null && request.startDate() != null
        && request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("End date can't be before start date");
        }

        boolean unchanged =
                Objects.equals(project.getStatus(), request.status())
                && Objects.equals(project.getDescription(), request.description())
                && Objects.equals(project.getStartDate(), request.startDate())
                && Objects.equals(project.getEndDate(), request.endDate());

        if (unchanged) {
            return;
        }

        request.applyTo(project);
        projectRepository.save(project);
        redisCache.evictAllAfterCommit("projectList", "projectDetail", "employee");
    }

//  ADD PROJECT
    @Transactional
    public void addProject(AddProjectRequest request) {
        String projectNum = request.projectNumber().trim();

        if (projectRepository.existsByProjectNumber(projectNum)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project number already exists");
        }

        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("End date can't be before start date");
        }
        Project project = request.toEntity();
        projectRepository.save(project);
        redisCache.evictAllAfterCommit("projectList");
    }

//  FETCH PROJECT DETAIL
    @Transactional(readOnly = true)
    public ProjectDetailResponse getProjectDetail(UUID projectId) {
        return redisCache.getOrLoad(
                "projectDetail",
                projectId.toString(),
                new TypeReference<ProjectDetailResponse>() {},
                RedisCache.DETAIL_TTL,
                () -> loadProjectDetail(projectId)
        );
    }

//  HELPER METHOD FOR FETCH PROJECT DETAILS
    private ProjectDetailResponse loadProjectDetail(UUID id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Project not found"));
        List<ProjectMemberResponse> members = projectRepository.findProjectMembersByProjectId(id);
        return ProjectDetailResponse.from(project, members);
    }

//  FETCH PROJECTS LISTS
    @Transactional(readOnly = true)
    public ProjectPageResponse getProjectLists(String q, ProjectStatus status, Pageable pageable) {
        String term = (q == null) ? "" : q.trim();

        PageResponse<ProjectListResponse> projects;

        if (!term.isEmpty()) {
            projects = fetchProjectsFromDb(LikePattern.contains(term), status, pageable);
        } else {
            String key = (status == null ? "ALL" : status.name())
                    + ":" + pageable.getPageNumber()
                    + ":" + pageable.getPageSize()
                    + ":" + pageable.getSort();

            projects = redisCache.getOrLoad(
                    "projectList",
                    key,
                    new TypeReference<PageResponse<ProjectListResponse>>() {},
                    Duration.ofHours(1),
                    () -> fetchProjectsFromDb("", status, pageable)
            );
        }
        List<ProjectStatusResponse> counts = fetchProjectCounts();
        return new ProjectPageResponse(projects, counts);
    }

//  SEARCH QUERY
    @Transactional(readOnly = true)
    public List<ProjectSearchResponse> searchProjects(String q, int limit) {
        String term = LikePattern.term(q);
        if (term.length() < 2) {
            return List.of();
        }
        int size = Math.clamp(limit, 1, 20);
        return projectRepository.search(LikePattern.contains(term), PageRequest.of(0, size));
    }

//  HELPER METHOD FOR PROJECT LISTS
    private PageResponse<ProjectListResponse> fetchProjectsFromDb(String pattern, ProjectStatus status,
                                                                  Pageable pageable) {
        return PageResponse.from(projectRepository.findProjectList(pattern, status, pageable));
    }

//  HELPER METHOD TO FETCH PROJECT STATUSES COUNT FOR LISTING
    private List<ProjectStatusResponse> fetchProjectCounts() {
        return projectRepository.countProjectByStatus()
                .stream()
                .map(row -> ProjectStatusResponse.of(
                        (ProjectStatus) row[0],
                        (Long) row[1]
                ))
                .toList();
    }
}
