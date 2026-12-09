package com.example.psa.config;

import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SuperAdminBootstrapTest {
    UserRepository repo = mock(UserRepository.class);
    TransactionTemplate tx = mock(TransactionTemplate.class);

    SuperAdminBootstrapTest() {
        // run the callback inline, as a real transaction would
        doAnswer(inv -> {
            inv.<java.util.function.Consumer<Object>>getArgument(0).accept(null);
            return null;
        }).when(tx).executeWithoutResult(any());
    }

    private static User user(String name, Role role) {
        User u = new User();
        u.setUsername(name);
        u.setRole(role);
        u.setStatus(AccountStatus.PENDING);
        return u;
    }

    @Test
    void promotesTheConfiguredAccount_whenThereIsNoSuperAdmin() {
        User boss = user("boss", Role.ADMIN);
        when(repo.findFirstByRole(Role.SUPERADMIN)).thenReturn(Optional.empty());
        when(repo.findByUsername("boss")).thenReturn(Optional.of(boss));

        new SuperAdminBootstrap(repo, tx, "boss").run(null);

        assertThat(boss.getRole()).isEqualTo(Role.SUPERADMIN);
        assertThat(boss.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(repo).saveAndFlush(boss);
    }

    @Test
    void leavesAnExistingSuperAdminAlone_soATransferSurvivesRestarts() {
        when(repo.findFirstByRole(Role.SUPERADMIN)).thenReturn(Optional.of(user("newboss", Role.SUPERADMIN)));

        new SuperAdminBootstrap(repo, tx, "boss").run(null);

        verify(repo, never()).findByUsername(any());
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    void unknownUsername_changesNothing() {
        when(repo.findFirstByRole(Role.SUPERADMIN)).thenReturn(Optional.empty());
        when(repo.findByUsername("ghost")).thenReturn(Optional.empty());

        new SuperAdminBootstrap(repo, tx, "ghost").run(null);

        verify(repo, never()).saveAndFlush(any());
    }
}
