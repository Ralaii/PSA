package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.DocumentType;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.ApplicationRepository;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.Optional;
import java.util.EnumSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceFilesTest {
    @Mock FileStorage storage;
    @Mock DocumentRepository documentRepository;
    @Mock UserRepository userRepository;
    @Mock ApplicationRepository applicationRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock AuditService auditService;
    @InjectMocks DocumentService service;

    final UUID actorId = UUID.randomUUID();
    final MockMultipartFile pdf = new MockMultipartFile("file", "contract.pdf", "application/pdf",
            "%PDF-1.7 test".getBytes());

    @Test
    void listFiles_expiring_meansTodayThroughThe30thDay() {
        when(documentRepository.findFiles(any(), any(), anyBoolean(), any(), any(), any())).thenReturn(Page.empty());
        LocalDate today = LocalDate.now();

        service.listFiles(" Juan ", DocumentType.CONTRACT, "expiring", 0, 25);

        verify(documentRepository).findFiles(eq("%juan%"), eq(EnumSet.of(DocumentType.CONTRACT)),
                eq(false), eq(today), eq(today.plusDays(31)), any());
    }

    @Test
    void listFiles_expired_meansBeforeToday() {
        when(documentRepository.findFiles(any(), any(), anyBoolean(), any(), any(), any())).thenReturn(Page.empty());

        service.listFiles(null, null, "expired", 0, 25);

        verify(documentRepository).findFiles(eq(""), eq(EnumSet.allOf(DocumentType.class)),
                eq(false), any(), eq(LocalDate.now()), any());
    }

    @Test
    void listFiles_all_skipsTheExpiryWindow_andNeverPassesNulls() {
        when(documentRepository.findFiles(any(), any(), anyBoolean(), any(), any(), any())).thenReturn(Page.empty());

        service.listFiles(null, null, null, 0, 25);

        verify(documentRepository).findFiles(eq(""), eq(EnumSet.allOf(DocumentType.class)),
                eq(true), notNull(), notNull(), any());
    }

    @Test
    void listFiles_rejectsUnknownExpiryFilter() {
        assertThatThrownBy(() -> service.listFiles(null, null, "soon", 0, 25))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void uploadForEmployee_rejectsPastExpiry_beforeStoringAnything() {
        assertThatThrownBy(() -> service.uploadForEmployee(actorId, UUID.randomUUID(), DocumentType.CONTRACT,
                LocalDate.now().minusDays(1), pdf))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(storage);
    }

    @Test
    void uploadForEmployee_unknownEmployee_isNotFound() {
        UUID employeeId = UUID.randomUUID();
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.uploadForEmployee(actorId, employeeId, DocumentType.CONTRACT, null, pdf))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(storage);
    }

    @Test
    void uploadForEmployee_savesToTheEmployeesPerson() {
        UUID employeeId = UUID.randomUUID();
        People p = new People();
        p.setId(UUID.randomUUID());
        Employee e = new Employee();
        e.setPeople(p);
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(e));
        when(documentRepository.saveAndFlush(any())).thenAnswer(inv -> {
            var d = (com.example.psa.entity.Document) inv.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });

        service.uploadForEmployee(actorId, employeeId, DocumentType.CONTRACT, LocalDate.now().plusYears(1), pdf);

        verify(storage).save(startsWith("people/" + p.getId() + "/contract-"), any(), eq("application/pdf"));
        verify(auditService).log(eq(actorId), any());
    }

    private static String startsWith(String prefix) {
        return org.mockito.ArgumentMatchers.startsWith(prefix);
    }
}
