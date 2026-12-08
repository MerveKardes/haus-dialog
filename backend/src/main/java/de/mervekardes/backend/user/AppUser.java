package de.mervekardes.backend.user;

import de.mervekardes.backend.building.Apartment;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "app_users")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;

    // Only tenants live in an apartment.
    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    // Only craftsmen have a company and a trade.
    private String companyName;

    @Enumerated(EnumType.STRING)
    private Trade trade;

    private AppUser(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    public static AppUser tenant(String email, String passwordHash, String fullName, Apartment apartment) {
        AppUser user = new AppUser(email, passwordHash, fullName, Role.TENANT);
        user.apartment = apartment;
        return user;
    }

    public static AppUser manager(String email, String passwordHash, String fullName) {
        return new AppUser(email, passwordHash, fullName, Role.MANAGER);
    }

    public static AppUser craftsman(String email, String passwordHash, String fullName,
                                    String companyName, Trade trade) {
        AppUser user = new AppUser(email, passwordHash, fullName, Role.CRAFTSMAN);
        user.companyName = companyName;
        user.trade = trade;
        return user;
    }
}
