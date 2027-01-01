package de.mervekardes.backend.ticket;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.ticket.dto.AssigneeJobCount;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.Trade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class TicketRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TicketRepository ticketRepository;

    @Test
    void ticket_isSavedWithReporterApartmentCraftsmanAndAppointment() {
        Building building = entityManager.persist(new Building("Haus 7", "Lindenhofstraße 7"));
        Apartment apartment = entityManager.persist(new Apartment(building, "3B", 2));
        AppUser tenant = entityManager.persist(
                AppUser.tenant("ayse@lindenhof.de", "hash", "Ayşe Demir", apartment));
        AppUser glazier = entityManager.persist(AppUser.craftsman(
                "info@glaserei-schmidt.de", "hash", "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER));

        Instant assignedAt = Instant.parse("2026-11-25T08:00:00Z");
        Instant appointmentFrom = Instant.parse("2026-11-26T08:00:00Z");
        Instant appointmentTo = Instant.parse("2026-11-26T11:00:00Z");

        Ticket ticket = new Ticket("Fenster kaputt", "Glas im Wohnzimmer hat einen Riss",
                TicketCategory.WINDOWS_DOORS, TicketLocation.APARTMENT);
        ticket.setCreatedBy(tenant);
        ticket.setApartment(apartment);
        ticket.setAssignee(glazier);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignedAt(assignedAt);
        ticket.setAppointmentFrom(appointmentFrom);
        ticket.setAppointmentTo(appointmentTo);
        Long id = entityManager.persistAndGetId(ticket, Long.class);
        entityManager.flush();
        entityManager.clear();

        Ticket found = ticketRepository.findById(id).orElseThrow();

        assertThat(found.getCreatedBy().getEmail()).isEqualTo("ayse@lindenhof.de");
        assertThat(found.getApartment().getNumber()).isEqualTo("3B");
        assertThat(found.getAssignee().getCompanyName()).isEqualTo("Glaserei Schmidt");
        assertThat(found.getAssignedAt()).isEqualTo(assignedAt);
        assertThat(found.getAppointmentFrom()).isEqualTo(appointmentFrom);
        assertThat(found.getAppointmentTo()).isEqualTo(appointmentTo);
        assertThat(found.getDoneAt()).isNull();
    }

    @Test
    void ticket_canBeSavedWithoutUserApartmentAndAssignee() {
        Ticket ticket = new Ticket("Licht in der Tiefgarage defekt", "Ebene -1, Reihe C",
                TicketCategory.ELECTRICAL, TicketLocation.GARAGE);
        Long id = entityManager.persistAndGetId(ticket, Long.class);
        entityManager.flush();
        entityManager.clear();

        Ticket found = ticketRepository.findById(id).orElseThrow();

        assertThat(found.getCreatedBy()).isNull();
        assertThat(found.getApartment()).isNull();
        assertThat(found.getAssignee()).isNull();
        assertThat(found.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void existsOverlappingAppointment_findsOnlyOverlapsOfTheSameCraftsmanOnOtherTickets() {
        AppUser glazier = entityManager.persist(AppUser.craftsman(
                "info@glaserei-schmidt.de", "hash", "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER));
        AppUser plumber = entityManager.persist(AppUser.craftsman(
                "info@sanitaer-yilmaz.de", "hash", "Emre Yılmaz", "Sanitär Yılmaz", Trade.PLUMBER));
        Instant nine = Instant.parse("2026-12-17T08:00:00Z");
        Instant twelve = Instant.parse("2026-12-17T11:00:00Z");
        Ticket booked = bookedTicket(glazier, nine, twelve);
        Ticket current = bookedTicket(glazier, null, null);
        entityManager.flush();

        assertThat(overlaps(glazier, current, nine.plusSeconds(3_600), twelve.plusSeconds(3_600))).isTrue();
        assertThat(overlaps(glazier, current, nine.minusSeconds(3_600), twelve.plusSeconds(3_600))).isTrue();
        assertThat(overlaps(glazier, current, twelve, twelve.plusSeconds(10_800))).isFalse();
        assertThat(overlaps(glazier, current, nine.minusSeconds(7_200), nine)).isFalse();
        assertThat(overlaps(plumber, current, nine, twelve)).isFalse();
        assertThat(overlaps(glazier, booked, nine, twelve)).isFalse();
    }

    @Test
    void countPerAssignee_countsOnlyTicketsWithThatStatusPerCraftsman() {
        AppUser glazier = entityManager.persist(AppUser.craftsman(
                "info@glaserei-schmidt.de", "hash", "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER));
        AppUser plumber = entityManager.persist(AppUser.craftsman(
                "info@sanitaer-yilmaz.de", "hash", "Emre Yılmaz", "Sanitär Yılmaz", Trade.PLUMBER));
        entityManager.persist(AppUser.craftsman(
                "info@elektro-wagner.de", "hash", "Lena Wagner", "Elektro Wagner", Trade.ELECTRICIAN));
        bookedTicket(glazier, null, null);
        bookedTicket(glazier, null, null);
        bookedTicket(plumber, null, null);
        Ticket done = bookedTicket(glazier, null, null);
        done.setStatus(TicketStatus.DONE);
        entityManager.persist(new Ticket("Licht defekt", "Ebene -1", TicketCategory.ELECTRICAL, TicketLocation.GARAGE));
        entityManager.flush();

        assertThat(ticketRepository.countPerAssignee(TicketStatus.IN_PROGRESS)).containsExactlyInAnyOrder(
                new AssigneeJobCount(glazier.getId(), 2L),
                new AssigneeJobCount(plumber.getId(), 1L));
    }

    private boolean overlaps(AppUser craftsman, Ticket current, Instant from, Instant to) {
        return ticketRepository.existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                craftsman, current.getId(), to, from);
    }

    private Ticket bookedTicket(AppUser craftsman, Instant from, Instant to) {
        Ticket ticket = new Ticket("Fenster kaputt", "Glas hat einen Riss",
                TicketCategory.WINDOWS_DOORS, TicketLocation.APARTMENT);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        ticket.setAppointmentFrom(from);
        ticket.setAppointmentTo(to);
        return entityManager.persist(ticket);
    }
}
