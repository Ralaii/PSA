package com.example.psa.repository;

import com.example.psa.dto.response.project.ProjectListResponse;
import com.example.psa.dto.response.project.ProjectMemberResponse;
import com.example.psa.dto.response.search.ProjectSearchResponse;
import com.example.psa.entity.Project;
import com.example.psa.enums.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    boolean existsByProjectNumber(String projectNumber);

    /** Projects page, with or without a search. pattern from LikePattern.contains ("" = all); status null = any. */
    @Query(value = """
    select new com.example.psa.dto.response.project.ProjectListResponse(
        p.id, p.projectNumber, p.name, p.status, p.startDate, p.endDate
    )
    from Project p
    where (:status is null or p.status = :status)
      and (:pattern = ''
           or lower(p.projectNumber) like :pattern escape '!'
           or lower(p.name) like :pattern escape '!')
    """, countQuery = """
    select count(p)
    from Project p
    where (:status is null or p.status = :status)
      and (:pattern = ''
           or lower(p.projectNumber) like :pattern escape '!'
           or lower(p.name) like :pattern escape '!')
    """)
    Page<ProjectListResponse> findProjectList(@Param("pattern") String pattern,
                                              @Param("status") ProjectStatus status,
                                              Pageable pageable);

    @Query("""
    select new com.example.psa.dto.response.project.ProjectMemberResponse(
        pa.id,
        e.id,
        pa.projectEmployeeNum,
        concat(per.firstName, ' ', per.lastName),
        pa.projectPosition,
        pa.startDate,
        pa.endDate
        )
    from ProjectAssignment pa
    join pa.employee e
    join e.people per
        where pa.project.id = :projectId
        order by pa.projectEmployeeNum
    """)
    List<ProjectMemberResponse> findProjectMembersByProjectId(@Param("projectId") UUID projectId);

    @Query("""
    select new com.example.psa.dto.response.search.ProjectSearchResponse(
        p.id, p.name, p.projectNumber, p.status
        )
    from Project p
    where lower(p.name) like :pattern escape '!'
       or lower(p.projectNumber) like :pattern escape '!'
    order by p.name, p.projectNumber
""")
    List<ProjectSearchResponse> search(@Param("pattern") String pattern, Pageable pageable);

    @Query("""
    select p.status, count(p)
    from Project p
    group by p.status
""")
    List<Object[]> countProjectByStatus();
}
