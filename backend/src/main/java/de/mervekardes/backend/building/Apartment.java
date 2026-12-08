package de.mervekardes.backend.building;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
// The same apartment number may exist in several buildings, but only once per building.
@Table(name = "apartments", uniqueConstraints = @UniqueConstraint(columnNames = {"building_id", "number"}))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Apartment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    private Building building;

    @Column(nullable = false)
    private String number;

    @Column(nullable = false)
    private int floor;

    public Apartment(Building building, String number, int floor) {
        this.building = building;
        this.number = number;
        this.floor = floor;
    }
}
