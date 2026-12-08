package com.example.psa.repository;

import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);

    /** Settings > Accounts; self is filled in by the service. */
    @Query("""
        select new com.example.psa.dto.response.account.AccountResponse(
            u.id, u.username, p.firstName, p.lastName, p.email, u.role, u.status, u.createdAt, false)
        from User u
        left join u.people p
        order by u.createdAt desc
    """)
    List<AccountResponse> findAccounts();

    long countByRoleAndStatus(Role role, AccountStatus status);
}
