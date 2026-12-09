package com.example.psa.repository;

import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, UUID id);

    /** Settings > Accounts; self is filled in by the service. */
    @Query("""
        select new com.example.psa.dto.response.account.AccountResponse(
            u.id, u.username, p.firstName, p.lastName, p.email, u.role, u.status, u.createdAt, false,
            case when p.email is not null and lower(trim(p.email)) = lower(trim(u.verifiedEmail))
                 then true else false end)
        from User u
        left join u.people p
        order by u.createdAt desc
    """)
    List<AccountResponse> findAccounts();

    long countByRoleAndStatus(Role role, AccountStatus status);

    long countByRoleInAndStatus(java.util.Collection<Role> roles, AccountStatus status);

    Optional<User> findFirstByRole(Role role);

    boolean existsByPeopleId(UUID peopleId);

    /** The account whose person has this email (forgot password). */
    @Query("select u from User u join fetch u.people p where lower(p.email) = lower(:email)")
    java.util.List<User> findAllByEmail(@Param("email") String email);

    /** Does some account already use this email? */
    @Query("select count(u) > 0 from User u where lower(u.people.email) = lower(:email)")
    boolean existsByEmail(@Param("email") String email);
}
