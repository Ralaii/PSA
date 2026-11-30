package com.example.psa.controller;

import com.example.psa.dto.request.AddProjectMemberRequest;
import com.example.psa.dto.request.AddProjectRequest;
import com.example.psa.dto.request.EndProjectMemberRequest;
import com.example.psa.dto.request.UpdateProjectRequest;
import com.example.psa.dto.response.project.ProjectDetailResponse;
import com.example.psa.dto.response.project.ProjectPageResponse;
import com.example.psa.dto.response.search.ProjectSearchResponse;
import com.example.psa.enums.ProjectStatus;
import com.example.psa.service.HrService;
import com.example.psa.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/project")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;
    private final HrService hrService;

    @GetMapping
    public ProjectPageResponse getProjectList(
            @RequestParam(required = false) ProjectStatus projectStatus,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 25, sort = "projectNumber") Pageable pageable){
        return projectService.getProjectLists(q, projectStatus, pageable);
    }

    @GetMapping("/{id}")
    public ProjectDetailResponse getProjectDetail(@PathVariable UUID id){
        return projectService.getProjectDetail(id);
    }

    @GetMapping("/search")
    public List<ProjectSearchResponse> searchProjects(@RequestParam String q, @RequestParam(defaultValue = "5") int limit){
        return projectService.searchProjects(q, limit);
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<Void> addProjectMember(
            @PathVariable UUID id,
            @RequestBody AddProjectMemberRequest request
    ) {
        hrService.addProjectMember(id, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .build();
    }

    @PatchMapping("/{projectId}/members/{assigmentId}")
    public ResponseEntity<Void> updateProjectMember(
            @PathVariable UUID projectId,
            @PathVariable UUID assigmentId,
            @Valid @RequestBody EndProjectMemberRequest request
    ) {
        hrService.removeProjectMember(projectId, assigmentId, request);

        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .build();
    }

    @PostMapping("/new")
    public ResponseEntity<Void> createProject(
            @Valid @RequestBody AddProjectRequest request
    ) {
        projectService.addProject(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Void> updateProject(@PathVariable("id") UUID projectId,
                                              @Valid @RequestBody UpdateProjectRequest request
    ){
        projectService.updateProject(projectId, request);

        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .build();
    }
}
