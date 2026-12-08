package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.CreateEmployeeRequest;
import com.example.psa.entity.Employee;
import com.example.psa.entity.EmploymentContract;
import com.example.psa.entity.People;
import com.example.psa.entity.Position;
import com.example.psa.entity.User;
import com.example.psa.enums.EmploymentCategory;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.EmploymentContractRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.PositionRepository;
import com.example.psa.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeCreateServiceTest {
    @Mock EmployeeRepository employeeRepository;
    @Mock PeopleRepository peopleRepository;
    @Mock PositionRepository positionRepository;
    @Mock EmploymentContractRepository contractRepository;
    @Mock UserRepository userRepository;
    @Mock BranchService branchService;
    @Mock AuditService auditService;
    @Mock RedisCache redisCache;
    @InjectMocks EmployeeCreateService service;

    final UUID actorId = UUID.randomUUID();
    final UUID positionId = UUID.randomUUID();
    final UUID newEmployeeId = UUID.randomUUID();
    Position position;

    @BeforeEach
    void setUp() {
        position = new Position();
        position.setId(positionId);
        position.setName("Guard");
    }

    private CreateEmployeeRequest request(String employeeNumber, String email, LocalDate contractStart) {
        return new CreateEmployeeRequest("Juan", "Dela Cruz", null, null, null, null,
                email, null, null, null, null, null, null,
                employeeNumber, null, null, LocalDate.of(2026, 1, 5),
                positionId, contractStart, null);
    }

    @Test
    void createsPersonEmployeeAndContract_andLogsCreate() {
        when(positionRepository.findById(positionId)).thenReturn(Optional.of(position));
        when(peopleRepository.save(any(People.class))).thenAnswer(inv -> inv.getArgument(0));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee e = inv.getArgument(0);
            e.setId(newEmployeeId);
            return e;
        });
        when(userRepository.getReferenceById(actorId)).thenReturn(new User());

        var res = service.createEmployee(actorId, request("  EMP-100 ", " Juan@Mail.com ", null));

        assertThat(res.id()).isEqualTo(newEmployeeId);
        assertThat(res.employeeNumber()).isEqualTo("EMP-100");
        assertThat(res.email()).isEqualTo("juan@mail.com");
        assertThat(res.status()).isEqualTo(EmploymentStatus.EMPLOYED);
        assertThat(res.position()).isEqualTo("Guard");

        ArgumentCaptor<EmploymentContract> contract = ArgumentCaptor.forClass(EmploymentContract.class);
        verify(contractRepository).save(contract.capture());
        assertThat(contract.getValue().getStartDate()).isEqualTo(LocalDate.of(2026, 1, 5)); // defaults to hire date
        assertThat(contract.getValue().getEmploymentCategory()).isEqualTo(EmploymentCategory.CONTRACTUAL);
        assertThat(contract.getValue().getCreatedBy()).isNotNull();

        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).log(eq(actorId), audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(AuditAction.CREATE);
        assertThat(audit.getValue().entityType()).isEqualTo("EMPLOYEE");
        assertThat(audit.getValue().entityId()).isEqualTo(newEmployeeId);
        assertThat(audit.getValue().changes()).containsEntry("employeeNumber", "EMP-100");
        verifyNoInteractions(branchService);
    }

    @Test
    void rejectsDuplicateEmployeeNumber() {
        when(employeeRepository.existsByEmployeeNumber("EMP-100")).thenReturn(true);

        assertThatThrownBy(() -> service.createEmployee(actorId, request("EMP-100", null, null)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(peopleRepository, never()).save(any());
        verifyNoInteractions(auditService);
    }

    @Test
    void rejectsDuplicateEmail() {
        when(peopleRepository.existsByEmailIgnoreCase("juan@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createEmployee(actorId, request("EMP-100", "juan@mail.com", null)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(peopleRepository, never()).save(any());
    }

    @Test
    void rejectsUnknownPosition() {
        when(positionRepository.findById(positionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createEmployee(actorId, request("EMP-100", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(peopleRepository, never()).save(any());
    }
}
