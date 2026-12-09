package com.example.psa.integration;

import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.enums.Role;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Talks to the database directly, as the app's psa_app login, to check the policies themselves. */
class RlsIntegrationTest extends IntegrationTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired EmployeeRepository employeeRepository;

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    private static void signInAs(User u) {
        var claims = new TokenClaims(u.getId(), UUID.randomUUID(), u.getUsername(), u.getRole());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(claims, null, List.of()));
    }

    private UUID createEmployee() {
        return RlsContext.asSystem(() -> {
            String tag = UUID.randomUUID().toString().substring(0, 8);
            People p = new People();
            p.setFirstName("Emp");
            p.setLastName(tag);
            p.setEmail(tag + "@emp.test");
            p = peopleRepository.save(p);
            Employee e = new Employee();
            e.setPeople(p);
            e.setEmployeeNumber("RLS-" + tag);
            e.setHireDate(LocalDate.now());
            e.setStatus(EmploymentStatus.EMPLOYED);
            return employeeRepository.save(e).getId();
        });
    }

    private long count(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0 : n;
    }

    @Test
    void theAppConnectsAsTheRestrictedLogin() {
        assertThat(jdbc.queryForObject("select current_user", String.class)).isEqualTo("psa_app");
    }

    @Test
    void nobodySignedIn_seesNoPeopleOrEmployees() {
        UUID emp = createEmployee();
        assertThat(count("select count(*) from employees where id = ?", emp)).isZero();
        assertThat(count("select count(*) from people")).isZero();
    }

    @Test
    void aRegularUser_seesOnlyTheirOwnPerson_andNoOtherEmployees() {
        User alice = createUser(Role.USER);
        User bob = createUser(Role.USER);
        UUID emp = createEmployee();

        signInAs(alice);
        assertThat(count("select count(*) from people")).isEqualTo(1);
        assertThat(count("select count(*) from people where id = ?", alice.getPeople().getId())).isEqualTo(1);
        assertThat(count("select count(*) from people where id = ?", bob.getPeople().getId())).isZero();
        assertThat(count("select count(*) from employees where id = ?", emp)).isZero();
        assertThat(count("select count(*) from audit_logs")).isZero();
    }

    @Test
    void aRegularUser_cantWriteSomeoneElsesRows() {
        User alice = createUser(Role.USER);
        User bob = createUser(Role.USER);

        signInAs(alice);
        // invisible rows simply aren't updated
        int changed = jdbc.update("update people set first_name = 'Hacked' where id = ?", bob.getPeople().getId());
        assertThat(changed).isZero();
        // and a row can't be written for someone else
        assertThatThrownBy(() -> jdbc.update(
                "insert into people_address (id, people_id, address_type) values (gen_random_uuid(), ?, 'PERMANENT')",
                bob.getPeople().getId()))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void staff_seeEveryone() {
        User hr = createUser(Role.HR);
        UUID emp = createEmployee();

        signInAs(hr);
        assertThat(count("select count(*) from employees where id = ?", emp)).isEqualTo(1);
        assertThat(count("select count(*) from people")).isGreaterThan(1);
    }

    @Test
    void auditLog_isAppendOnly_evenForTheApp() {
        assertThatThrownBy(() -> RlsContext.asSystem(() -> jdbc.update("update audit_logs set entity_type = 'X'")))
                .isInstanceOf(DataAccessException.class)
                .rootCause().hasMessageContaining("permission denied");
        assertThatThrownBy(() -> RlsContext.asSystem(() -> jdbc.update("delete from audit_logs")))
                .isInstanceOf(DataAccessException.class)
                .rootCause().hasMessageContaining("permission denied");
    }
}
