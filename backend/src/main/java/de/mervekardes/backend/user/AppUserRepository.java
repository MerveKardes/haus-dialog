package de.mervekardes.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);

    List<AppUser> findAllByRole(Role role);

    List<AppUser> findAllByRoleOrderByCompanyNameAsc(Role role);

    List<AppUser> findAllByRoleAndTradeOrderByCompanyNameAsc(Role role, Trade trade);
}
