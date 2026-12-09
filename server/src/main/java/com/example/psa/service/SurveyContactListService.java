package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.project.ContactListExportRequest;
import com.example.psa.dto.response.project.SurveyContactListResponse;
import com.example.psa.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Projects › a survey › Contact list: who is on the survey and how to reach them (mobile,
 * telephone, email, address), sorted by name, for staff to print or open in Excel.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class SurveyContactListService {
    /** The office's time zone, for "today". */
    private static final ZoneId OFFICE_ZONE = ZoneId.of("Asia/Manila");

    static final String AUDIT_TYPE = "SURVEY_CONTACT_LIST";

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    /** @param includeFormer also list members whose assignment already ended */
    @Transactional(readOnly = true)
    public SurveyContactListResponse forProject(UUID projectId, boolean includeFormer) {
        LocalDate today = LocalDate.now(OFFICE_ZONE);
        List<SurveyContactListResponse> project = jdbc.query("""
                select id, project_number, name, start_date, end_date from project where id = ?
                """, (rs, i) -> new SurveyContactListResponse(rs.getObject("id", UUID.class),
                rs.getString("project_number"), rs.getString("name"), date(rs, "start_date"),
                date(rs, "end_date"), List.of()), projectId);
        if (project.isEmpty()) throw new ResourceNotFoundException("Project not found.");

        List<SurveyContactListResponse.Row> rows = jdbc.query("""
                select e.id as employee_id, e.employee_number, p.last_name, p.first_name, p.middle_name, p.name_ext,
                       pa.project_position, pa.project_employee_num, p.phone_number, p.telephone_number, p.email,
                       (select concat_ws(', ', nullif(a.house_num, ''), nullif(a.street, ''), nullif(a.subdivision, ''),
                                         nullif(a.barangay, ''), nullif(a.city_municipality, ''), nullif(a.province, ''),
                                         nullif(a.postal_code, ''))
                          from people_address a where a.people_id = p.id
                          order by case a.address_type when 'PRESENT' then 0 when 'RESIDENTIAL' then 1 else 2 end
                          limit 1) as address,
                       pa.start_date, pa.end_date
                from project_assignment pa
                join employees e on e.id = pa.employee_id
                join people p on p.id = e.people_id
                where pa.project_id = ? and (? or pa.end_date is null or pa.end_date >= ?)
                order by p.last_name, p.first_name, e.employee_number
                """, (rs, i) -> {
            LocalDate end = date(rs, "end_date");
            return new SurveyContactListResponse.Row(
                    rs.getObject("employee_id", UUID.class), rs.getString("employee_number"),
                    rs.getString("last_name"), rs.getString("first_name"), rs.getString("middle_name"),
                    rs.getString("name_ext"), rs.getString("project_position"), rs.getString("project_employee_num"),
                    rs.getString("phone_number"), rs.getString("telephone_number"), rs.getString("email"),
                    emptyToNull(rs.getString("address")), date(rs, "start_date"), end,
                    end == null || !end.isBefore(today));
        }, projectId, includeFormer, Date.valueOf(today));

        SurveyContactListResponse p = project.getFirst();
        return new SurveyContactListResponse(p.projectId(), p.projectNumber(), p.name(), p.startDate(), p.endDate(), rows);
    }

    /**
     * Records that the list is being downloaded for Excel or printed: it carries personal contact
     * details. The browser builds the file, so it asks for this entry first.
     */
    @Transactional
    public void logExport(UUID actorUserId, UUID projectId, ContactListExportRequest request) {
        SurveyContactListResponse list = forProject(projectId, request.includeFormer());
        // strings only: the audit log is append-only and numbers read back from jsonb would look changed
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("name", list.name());
        if (list.projectNumber() != null) details.put("projectNumber", list.projectNumber());
        details.put("format", request.format().name());
        details.put("people", String.valueOf(list.rows().size()));
        details.put("includeFormer", String.valueOf(request.includeFormer()));
        auditService.log(actorUserId, new AuditEntry(AuditAction.DOWNLOAD, AUDIT_TYPE, projectId, details));
    }

    private static LocalDate date(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
