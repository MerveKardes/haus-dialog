package de.mervekardes.backend.announcement;

import de.mervekardes.backend.announcement.dto.AnnouncementRequest;
import de.mervekardes.backend.announcement.dto.AnnouncementResponse;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    private static final String MANAGER_EMAIL = "sabine@lindenhof.example";
    private static final LocalDate EVENT_DATE = LocalDate.of(2027, 1, 15);

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private BuildingRepository buildingRepository;

    private AnnouncementService announcementService;

    private AppUser manager;
    private Building building;

    @BeforeEach
    void setUp() {
        announcementService = new AnnouncementService(announcementRepository, appUserRepository, buildingRepository,
                Clock.systemUTC());
        manager = AppUser.manager(MANAGER_EMAIL, "hash", "Sabine Weber");
        building = new Building("Haus 7", "Lindenhofstraße 7");
    }

    @Test
    void createAnnouncement_withBuilding_savesAuthorAndBuilding() {
        when(appUserRepository.findByEmail(MANAGER_EMAIL)).thenReturn(Optional.of(manager));
        when(buildingRepository.findById(7L)).thenReturn(Optional.of(building));
        when(announcementRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AnnouncementResponse response = announcementService.createAnnouncement(MANAGER_EMAIL, request(7L));

        assertThat(response.title()).isEqualTo("Aufzug");
        assertThat(response.body()).isEqualTo("Der Aufzug wird gewartet");
        assertThat(response.category()).isEqualTo(AnnouncementCategory.MAINTENANCE);
        assertThat(response.eventDate()).isEqualTo(EVENT_DATE);
        assertThat(response.buildingName()).isEqualTo("Haus 7");
        assertThat(response.authorName()).isEqualTo("Sabine Weber");
    }

    @Test
    void createAnnouncement_withoutBuilding_isForWholeComplex() {
        when(appUserRepository.findByEmail(MANAGER_EMAIL)).thenReturn(Optional.of(manager));
        when(announcementRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AnnouncementResponse response = announcementService.createAnnouncement(MANAGER_EMAIL, request(null));

        assertThat(response.buildingId()).isNull();
        assertThat(response.buildingName()).isNull();
        verifyNoInteractions(buildingRepository);
    }

    @Test
    void createAnnouncement_withUnknownBuilding_throwsNotFound() {
        when(appUserRepository.findByEmail(MANAGER_EMAIL)).thenReturn(Optional.of(manager));
        when(buildingRepository.findById(99L)).thenReturn(Optional.empty());
        AnnouncementRequest request = request(99L);

        assertThatThrownBy(() -> announcementService.createAnnouncement(MANAGER_EMAIL, request))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "BUILDING_NOT_FOUND");

        verify(announcementRepository, never()).save(any());
    }

    @Test
    void createAnnouncement_withUnknownUser_throwsNotFound() {
        when(appUserRepository.findByEmail(MANAGER_EMAIL)).thenReturn(Optional.empty());
        AnnouncementRequest request = request(null);

        assertThatThrownBy(() -> announcementService.createAnnouncement(MANAGER_EMAIL, request))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "USER_NOT_FOUND");
    }

    @Test
    void updateAnnouncement_replacesFieldsAndKeepsAuthor() {
        Announcement announcement = announcement();
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));
        when(announcementRepository.save(announcement)).thenReturn(announcement);

        AnnouncementResponse response = announcementService.updateAnnouncement(1L, request(null));

        assertThat(response.title()).isEqualTo("Aufzug");
        assertThat(response.body()).isEqualTo("Der Aufzug wird gewartet");
        assertThat(response.category()).isEqualTo(AnnouncementCategory.MAINTENANCE);
        assertThat(response.eventDate()).isEqualTo(EVENT_DATE);
        assertThat(response.buildingName()).isNull();
        assertThat(response.authorName()).isEqualTo("Sabine Weber");
    }

    @Test
    void updateAnnouncement_withUnknownId_throwsNotFound() {
        when(announcementRepository.findById(99L)).thenReturn(Optional.empty());
        AnnouncementRequest request = request(null);

        assertThatThrownBy(() -> announcementService.updateAnnouncement(99L, request))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "ANNOUNCEMENT_NOT_FOUND");
    }

    @Test
    void deleteAnnouncement_deletesIt() {
        Announcement announcement = announcement();
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));

        announcementService.deleteAnnouncement(1L);

        verify(announcementRepository).delete(announcement);
    }

    @Test
    void deleteAnnouncement_withUnknownId_throwsNotFound() {
        when(announcementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcementService.deleteAnnouncement(99L))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "ANNOUNCEMENT_NOT_FOUND");

        verify(announcementRepository, never()).delete(any(Announcement.class));
    }

    private Announcement announcement() {
        return new Announcement("Garage", "Die Garage wird gereinigt", AnnouncementCategory.GARAGE, null, building,
                manager);
    }

    private static AnnouncementRequest request(Long buildingId) {
        return new AnnouncementRequest("Aufzug", "Der Aufzug wird gewartet", AnnouncementCategory.MAINTENANCE,
                EVENT_DATE, buildingId);
    }
}
