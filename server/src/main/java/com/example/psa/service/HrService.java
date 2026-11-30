package com.example.psa.service;

import com.example.psa.dto.pdf.CoeModel;
import com.example.psa.dto.pdf.CoeProjectLine;
import com.example.psa.dto.pdf.CoeRequest;
import com.example.psa.dto.request.AddProjectMemberRequest;
import com.example.psa.dto.request.EndProjectMemberRequest;
import com.example.psa.entity.Employee;
import com.example.psa.entity.Project;
import com.example.psa.entity.ProjectAssignment;
import com.example.psa.pdf.CoeLogoResolver;
import com.example.psa.pdf.PdfRenderer;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.HrRepository;
import com.example.psa.repository.ProjectAssignmentRepository;
import com.example.psa.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class HrService {
    private final EmployeeRepository employeeRepository;
    private final HrRepository hrRepository;
    private final PdfRenderer pdfRenderer;
    private final CoeLogoResolver logoResolver;
    private final ProjectRepository projectRepository;
    private final ProjectAssignmentRepository projectAssignmentRepository;

//  ADD PROJECT MEMBER TO AN EXISTING PROJECT
    @Transactional
    public void addProjectMember(UUID projectId, AddProjectMemberRequest request) {
        if (request.employeeId() == null) {
            throw new IllegalArgumentException("Employee is required");
        }

        LocalDate startDate = request.startDate() == null
                ? LocalDate.now()
                : request.startDate();

        if (request.endDate() != null && request.endDate().isBefore(startDate)) {
            throw new IllegalArgumentException("End date is before start date");
        }

        Optional<Employee> employeeOpt = employeeRepository.findById(request.employeeId());
        Optional<Project> projectOpt = projectRepository.findById(projectId);

        if (employeeOpt.isEmpty() || projectOpt.isEmpty()) {
            List<String> missing = new ArrayList<>();
            if (employeeOpt.isEmpty()) missing.add("Employee not found: " + request.employeeId());
            if (projectOpt.isEmpty()) missing.add("Project not found: " + projectId);
            throw new EntityNotFoundException(String.join("; ", missing));
        }

        ProjectAssignment pa = request.toEntity();
        pa.setEmployee(employeeOpt.get());
        pa.setProject(projectOpt.get());
        pa.setStartDate(startDate);
        hrRepository.save(pa);
    }

//  REMOVE PROJECT MEMBER
    @Transactional
    public void removeProjectMember(UUID projectId, UUID assignmentId, EndProjectMemberRequest request) {
        ProjectAssignment pa = projectAssignmentRepository.findByIdAndProjectId(assignmentId, projectId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Project assignment not found: " + assignmentId
                ));

        LocalDate endDate = request.endDate();

        if (endDate.isBefore(pa.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date is before start date");
        }
        pa.setEndDate(endDate);
    }

//  GENERATE COE
    @Transactional(readOnly = true)
    public byte[] generateCoePdf(String employeeNumber, CoeRequest request) {
        Employee emp = employeeRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeNumber));
        LocalDate from = request.startDate();
        LocalDate to = request.endDate();

        List<CoeProjectLine> projects = (from == null && to == null)
                ? hrRepository.findAllCoeProject(emp.getId())
                : hrRepository.findCoeProject(
                        emp.getId(),
                        from != null ? from : LocalDate.of(1900, 1, 1),
                        to != null ? to : LocalDate.of(9999, 12, 31)
                );

        CoeModel model = CoeModel.of(
                honorific(emp),
                fullName(emp),
                emp.getLastName(),
                request,
                null,
                projects
        );

        return pdfRenderer.render("coe", Map.of(
                "coe", model,
                "headerLeftLogo", logoResolver.headerLeft(),
                "headerRightLogo", logoResolver.headerRight(),
                "footerQrLogo", logoResolver.footerQr()
        ));
    }

    private String honorific(Employee emp) {
        String g = emp.getGender();
        if (g == null) return "";
        return switch (g.trim().toLowerCase()) {
            case "male", "m" -> "MR.";
            case "female", "f" -> "MS.";
            default -> "";
        };
    }

    private String fullName(Employee emp) {
        String middleName = emp.getMiddleName();
        String middleInitital = (middleName != null && !middleName.isBlank())
                ? middleName.trim().substring(0, 1).toUpperCase() + "."
                : "";

        return Stream.of(emp.getFirstName(), middleInitital , emp.getLastName())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
    }

    private String resolveLogo(String footerLogo) {
        return footerLogo;
    }
}
