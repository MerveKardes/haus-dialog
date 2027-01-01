package de.mervekardes.backend.announcement;

import de.mervekardes.backend.announcement.dto.AnnouncementRequest;
import de.mervekardes.backend.announcement.dto.AnnouncementResponse;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static de.mervekardes.backend.announcement.AnnouncementSpecifications.hasCategory;
import static de.mervekardes.backend.announcement.AnnouncementSpecifications.isUpcoming;
import static de.mervekardes.backend.announcement.AnnouncementSpecifications.visibleTo;

@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    private static final String ANNOUNCEMENT_NOT_FOUND = "ANNOUNCEMENT_NOT_FOUND";
    private static final String BUILDING_NOT_FOUND = "BUILDING_NOT_FOUND";
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt");
    private static final Sort NEXT_EVENT_FIRST = Sort.by("eventDate", "id");
    private static final ZoneId COMPLEX_ZONE = ZoneId.of("Europe/Berlin");

    private final AnnouncementRepository announcementRepository;
    private final AppUserRepository appUserRepository;
    private final BuildingRepository buildingRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAllAnnouncements(String email, AnnouncementCategory category,
                                                          boolean upcoming) {
        AppUser currentUser = findUser(email);

        List<Specification<Announcement>> conditions = new ArrayList<>();

        if (currentUser.getRole() == Role.TENANT) {
            conditions.add(visibleTo(currentUser.getApartment().getBuilding()));
        }

        if (category != null) {
            conditions.add(hasCategory(category));
        }

        if (upcoming) {
            conditions.add(isUpcoming(LocalDate.now(clock.withZone(COMPLEX_ZONE))));
        }

        Sort sort = upcoming ? NEXT_EVENT_FIRST : NEWEST_FIRST;

        return announcementRepository.findAll(Specification.allOf(conditions), sort).stream()
                .map(AnnouncementResponse::from)
                .toList();
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(String email, AnnouncementRequest request) {
        AppUser currentUser = findUser(email);
        Building building = findBuilding(request.buildingId());

        Announcement announcement = new Announcement(
                request.title(),
                request.body(),
                request.category(),
                request.eventDate(),
                building,
                currentUser
        );

        return AnnouncementResponse.from(announcementRepository.save(announcement));
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, AnnouncementRequest request) {
        Announcement announcement = findAnnouncement(id);

        announcement.setTitle(request.title());
        announcement.setBody(request.body());
        announcement.setCategory(request.category());
        announcement.setEventDate(request.eventDate());
        announcement.setBuilding(findBuilding(request.buildingId()));

        return AnnouncementResponse.from(announcementRepository.save(announcement));
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        announcementRepository.delete(findAnnouncement(id));
    }

    private AppUser findUser(String email) {
        return appUserRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND, "User not found"));
    }

    private Announcement findAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ANNOUNCEMENT_NOT_FOUND, "Announcement " + id + " not found"));
    }

    private Building findBuilding(Long id) {
        if (id == null) {
            return null;
        }
        return buildingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(BUILDING_NOT_FOUND, "Building " + id + " not found"));
    }
}
