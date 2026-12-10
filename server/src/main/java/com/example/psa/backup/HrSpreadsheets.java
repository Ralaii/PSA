package com.example.psa.backup;

import com.example.psa.dto.response.employee.ServiceLength;
import com.example.psa.service.ServiceLengthCalculator;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * The "Spreadsheets" folder of a backup: one CSV per kind of record, with names instead of ids,
 * dates written out and statuses in words, so HR can open them in Excel. They are a readable
 * copy only; restoring uses database/data.sql.
 */
public final class HrSpreadsheets {
    public static final String FOLDER = "Spreadsheets/";
    static final ZoneId OFFICE_ZONE = ZoneId.of("Asia/Manila");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.ENGLISH);

    private final JdbcTemplate jdbc;
    private final ZipOutputStream zip;
    private final LocalDate today;
    private int sheets;

    private HrSpreadsheets(JdbcTemplate jdbc, ZipOutputStream zip, LocalDate today) {
        this.jdbc = jdbc;
        this.zip = zip;
        this.today = today;
    }

    /** @param filePaths document id → where its file sits in the ZIP (for Files.csv) */
    public static int write(JdbcTemplate jdbc, ZipOutputStream zip, Map<String, String> filePaths) throws IOException {
        HrSpreadsheets s = new HrSpreadsheets(jdbc, zip, LocalDate.now(OFFICE_ZONE));
        s.employees();
        s.contracts();
        s.surveys();
        s.surveyMembers();
        s.coeRequests();
        s.files(filePaths);
        s.positions();
        s.branches();
        s.accounts();
        s.auditLog();
        return s.sheets;
    }

    private void employees() throws IOException {
        Map<String, List<ServiceLengthCalculator.Period>> periods = new HashMap<>();
        jdbc.query("select employee_id::text, start_date, end_date from employment_contracts", rs -> {
            periods.computeIfAbsent(rs.getString(1), k -> new ArrayList<>())
                    .add(new ServiceLengthCalculator.Period(day(rs, 2), day(rs, 3)));
        });
        sheet("Employees.csv",
                List.of("Employee No.", "Last name", "First name", "Middle name", "Suffix", "Position", "Department",
                        "Branch", "Status", "Hire date", "Contract start", "Contract end", "Length of service",
                        "Days of service", "For review (5 yrs)", "Email", "Mobile no.", "Telephone no.", "Address",
                        "Birth date", "Gender", "Civil status", "TIN", "PhilHealth no.", "Pag-IBIG no.", "PhilSys no.",
                        "Separation date", "Separation reason", "Rehire eligibility"),
                """
                select e.id::text as id, e.employee_number, p.last_name, p.first_name, p.middle_name, p.name_ext,
                       pos.name as position, e.department, b.name as branch, e.status, e.hire_date,
                       e.contract_start_date, e.contract_end_date, p.email, p.phone_number, p.telephone_number,
                       (select concat_ws(', ', nullif(a.house_num, ''), nullif(a.street, ''), nullif(a.subdivision, ''),
                                         nullif(a.barangay, ''), nullif(a.city_municipality, ''), nullif(a.province, ''),
                                         nullif(a.postal_code, ''))
                          from people_address a where a.people_id = p.id
                          order by case a.address_type when 'PRESENT' then 0 when 'RESIDENTIAL' then 1 else 2 end
                          limit 1) as address,
                       p.birth_date, p.gender, p.civil_status, p.tin_number, p.philhealth_number, p.pagibig_number,
                       p.philsys_number, e.separation_date, e.separation_reason, e.rehire_eligibility
                from employees e
                join people p on p.id = e.people_id
                left join positions pos on pos.id = e.position_id
                left join branches b on b.id = e.branch_id
                order by p.last_name, p.first_name, e.employee_number
                """,
                rs -> {
                    ServiceLength s = ServiceLengthCalculator.of(periods.getOrDefault(rs.getString("id"), List.of()), today);
                    return Arrays.asList(
                            str(rs, "employee_number"), str(rs, "last_name"), str(rs, "first_name"), str(rs, "middle_name"),
                            str(rs, "name_ext"), str(rs, "position"), str(rs, "department"), str(rs, "branch"),
                            words(str(rs, "status")), date(rs, "hire_date"), date(rs, "contract_start_date"),
                            date(rs, "contract_end_date"), serviceLength(s), String.valueOf(s.days()),
                            s.reviewDue() ? "Yes" : "", str(rs, "email"), str(rs, "phone_number"),
                            str(rs, "telephone_number"), str(rs, "address"), date(rs, "birth_date"),
                            words(str(rs, "gender")), words(str(rs, "civil_status")), str(rs, "tin_number"),
                            str(rs, "philhealth_number"), str(rs, "pagibig_number"), str(rs, "philsys_number"),
                            date(rs, "separation_date"), str(rs, "separation_reason"), words(str(rs, "rehire_eligibility")));
                });
    }

    private void contracts() throws IOException {
        sheet("Contracts.csv",
                List.of("Employee No.", "Employee", "Contract or extension", "Title", "Position", "Category", "Start",
                        "End", "Survey(s)", "Training start", "Training end", "Training hours", "Unsatisfactory",
                        "Unsatisfactory reason", "Remarks", "Evaluated by", "Evaluated on"),
                """
                select e.employee_number, concat_ws(' ', p.first_name, p.last_name) as employee,
                       c.parent_contract_id is not null as is_extension, c.title, pos.name as position,
                       c.employment_category, c.start_date, c.end_date,
                       (select string_agg(pr.name, '; ' order by pr.name)
                          from contract_projects cp join project pr on pr.id = cp.project_id
                          where cp.contract_id = c.id) as surveys,
                       c.training_start, c.training_end, c.training_hours, c.unsatisfactory,
                       c.unsatisfactory_reason, c.remarks,
                       coalesce(nullif(concat_ws(' ', evp.first_name, evp.last_name), ''), ev.username) as evaluated_by,
                       c.evaluated_at
                from employment_contracts c
                join employees e on e.id = c.employee_id
                join people p on p.id = e.people_id
                left join positions pos on pos.id = c.position_id
                left join users ev on ev.id = c.evaluated_by
                left join people evp on evp.id = ev.people_id
                order by p.last_name, p.first_name, c.start_date, (c.parent_contract_id is not null)
                """,
                rs -> Arrays.asList(
                        str(rs, "employee_number"), str(rs, "employee"),
                        rs.getBoolean("is_extension") ? "Extension" : "Contract", str(rs, "title"),
                        str(rs, "position"), words(str(rs, "employment_category")), date(rs, "start_date"),
                        date(rs, "end_date"), str(rs, "surveys"), date(rs, "training_start"), date(rs, "training_end"),
                        str(rs, "training_hours"), rs.getBoolean("unsatisfactory") ? "Yes" : "No",
                        str(rs, "unsatisfactory_reason"), str(rs, "remarks"), str(rs, "evaluated_by"),
                        moment(rs, "evaluated_at")));
    }

    private void surveys() throws IOException {
        sheet("Surveys.csv",
                List.of("Project No.", "Survey / project", "Status", "Start", "End", "Members", "Description"),
                """
                select pr.project_number, pr.name, pr.status, pr.start_date, pr.end_date,
                       (select count(*) from project_assignment pa where pa.project_id = pr.id) as members,
                       pr.description
                from project pr
                order by pr.start_date desc nulls last, pr.name
                """,
                rs -> Arrays.asList(str(rs, "project_number"), str(rs, "name"), words(str(rs, "status")),
                        date(rs, "start_date"), date(rs, "end_date"), str(rs, "members"), str(rs, "description")));
    }

    private void surveyMembers() throws IOException {
        sheet("Survey members.csv",
                List.of("Project No.", "Survey / project", "Employee No.", "Last name", "First name",
                        "Position in survey", "Survey employee no.", "Start", "End", "Mobile no.", "Email"),
                """
                select pr.project_number, pr.name as project, e.employee_number, p.last_name, p.first_name,
                       pa.project_position, pa.project_employee_num, pa.start_date, pa.end_date,
                       p.phone_number, p.email
                from project_assignment pa
                join project pr on pr.id = pa.project_id
                join employees e on e.id = pa.employee_id
                join people p on p.id = e.people_id
                order by pr.name, p.last_name, p.first_name
                """,
                rs -> Arrays.asList(str(rs, "project_number"), str(rs, "project"), str(rs, "employee_number"),
                        str(rs, "last_name"), str(rs, "first_name"), str(rs, "project_position"),
                        str(rs, "project_employee_num"), date(rs, "start_date"), date(rs, "end_date"),
                        str(rs, "phone_number"), str(rs, "email")));
    }

    private void coeRequests() throws IOException {
        sheet("COE requests.csv",
                List.of("Date requested", "Employee No.", "Employee", "Requested by", "Purpose", "Reference no.",
                        "COE no.", "Logged by", "Logged on"),
                """
                select r.requested_on, e.employee_number, concat_ws(' ', p.first_name, p.last_name) as employee,
                       r.channel, r.purpose, r.reference_number, r.coe_number,
                       coalesce(nullif(concat_ws(' ', lp.first_name, lp.last_name), ''), lu.username) as logged_by,
                       r.created_at
                from coe_requests r
                join employees e on e.id = r.employee_id
                join people p on p.id = e.people_id
                left join users lu on lu.id = r.logged_by
                left join people lp on lp.id = lu.people_id
                where r.deleted_at is null
                order by r.requested_on desc, r.created_at desc
                """,
                rs -> Arrays.asList(date(rs, "requested_on"), str(rs, "employee_number"), str(rs, "employee"),
                        "WALK_IN".equals(str(rs, "channel")) ? "Walk-in" : words(str(rs, "channel")),
                        str(rs, "purpose"), str(rs, "reference_number"), str(rs, "coe_number"),
                        str(rs, "logged_by"), moment(rs, "created_at")));
    }

    private void files(Map<String, String> filePaths) throws IOException {
        sheet("Files.csv",
                List.of("Employee No.", "Owner", "File name", "Type", "Size (KB)", "Uploaded", "Expires",
                        "In the Trash", "In this backup as"),
                """
                select d.id::text as id, emp.employee_number, concat_ws(' ', p.first_name, p.last_name) as owner,
                       d.file_name, d.type, d.size_bytes, d.uploaded_at, d.expires_at, d.deleted_at is not null as trashed
                from documents d
                left join people p on p.id = d.people_id
                left join lateral (select e.employee_number from employees e where e.people_id = d.people_id limit 1) emp on true
                order by p.last_name, p.first_name, d.uploaded_at
                """,
                rs -> {
                    long bytes = rs.getLong("size_bytes");
                    String size = rs.wasNull() ? "" : String.valueOf(Math.max(1, Math.round(bytes / 1024.0)));
                    return Arrays.asList(str(rs, "employee_number"), str(rs, "owner"), str(rs, "file_name"),
                            words(str(rs, "type")), size,
                            date(rs, "uploaded_at"), date(rs, "expires_at"), rs.getBoolean("trashed") ? "Yes" : "",
                            filePaths.getOrDefault(rs.getString("id"), rs.getBoolean("trashed") ? "(not included: in the Trash)" : "(file missing)"));
                });
    }

    private void positions() throws IOException {
        sheet("Positions.csv", List.of("Position", "Employees"),
                """
                select pos.name, (select count(*) from employees e where e.position_id = pos.id) as employees
                from positions pos order by pos.name
                """,
                rs -> Arrays.asList(str(rs, "name"), str(rs, "employees")));
    }

    private void branches() throws IOException {
        sheet("Branches.csv", List.of("Branch", "Location", "Active"),
                "select name, location, active from branches order by name",
                rs -> Arrays.asList(str(rs, "name"), str(rs, "location"), rs.getBoolean("active") ? "Yes" : "No"));
    }

    private void accounts() throws IOException {
        sheet("Accounts.csv", List.of("Username", "Name", "Role", "Status", "Email", "Created"),
                """
                select u.username, concat_ws(' ', p.first_name, p.last_name) as name, u.role, u.status,
                       coalesce(u.verified_email, p.email) as email, u.created_at
                from users u left join people p on p.id = u.people_id
                order by u.username
                """,
                rs -> Arrays.asList(str(rs, "username"), str(rs, "name"),
                        "SUPERADMIN".equals(str(rs, "role")) ? "Super Admin" : words(str(rs, "role")),
                        words(str(rs, "status")), str(rs, "email"), moment(rs, "created_at")));
    }

    private void auditLog() throws IOException {
        sheet("Audit log.csv", List.of("When", "Who", "Action", "Record type", "Details"),
                """
                select created_at, actor_username, action, entity_type, changes::text as changes
                from audit_logs order by created_at desc
                """,
                rs -> Arrays.asList(moment(rs, "created_at"), str(rs, "actor_username"), words(str(rs, "action")),
                        words(str(rs, "entity_type")), str(rs, "changes")));
    }

    // ---- writing ----

    @FunctionalInterface
    private interface Row {
        List<String> map(ResultSet rs) throws SQLException;
    }

    private void sheet(String name, List<String> headers, String sql, Row row) throws IOException {
        zip.putNextEntry(new ZipEntry(FOLDER + name));
        Writer out = new OutputStreamWriter(new NonClosing(zip), StandardCharsets.UTF_8);
        out.write(Csv.BOM);
        Csv.line(out, headers);
        jdbc.query(sql, rs -> {
            try {
                Csv.line(out, row.map(rs));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        out.flush();
        zip.closeEntry();
        sheets++;
    }

    // ---- values ----

    private static String str(ResultSet rs, String col) throws SQLException {
        return rs.getString(col);
    }

    private static LocalDate day(ResultSet rs, int i) throws SQLException {
        Date d = rs.getDate(i);
        return d == null ? null : d.toLocalDate();
    }

    private static String date(ResultSet rs, String col) throws SQLException {
        Object v = rs.getObject(col);
        if (v == null) return "";
        if (v instanceof Date d) return DAY.format(d.toLocalDate());
        if (v instanceof Timestamp t) return DAY.format(t.toInstant().atZone(OFFICE_ZONE));
        return v.toString();
    }

    private static String moment(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? "" : MOMENT.format(t.toInstant().atZone(OFFICE_ZONE));
    }

    /** ACTIVE → Active, END_OF_CONTRACT → End of contract. */
    static String words(String value) {
        if (value == null || value.isBlank()) return "";
        String s = value.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String serviceLength(ServiceLength s) {
        if (s == null || s.days() == 0) return "";
        List<String> parts = new ArrayList<>();
        if (s.years() > 0) parts.add(plural(s.years(), "year"));
        if (s.months() > 0) parts.add(plural(s.months(), "month"));
        if (s.remainingDays() > 0) parts.add(plural(s.remainingDays(), "day"));
        return String.join(", ", parts);
    }

    private static String plural(long n, String unit) {
        return n + " " + unit + (n == 1 ? "" : "s");
    }

    /** Lets a Writer wrap the zip stream without closing it. */
    static final class NonClosing extends java.io.FilterOutputStream {
        NonClosing(OutputStream out) { super(out); }
        @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); }
        @Override public void close() throws IOException { flush(); }
    }
}
