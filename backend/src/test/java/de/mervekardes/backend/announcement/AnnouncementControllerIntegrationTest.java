package de.mervekardes.backend.announcement;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.announcement.dto.AnnouncementResponse;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static de.mervekardes.backend.security.CsrfTestSupport.csrfCookieAndHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = AnnouncementControllerIntegrationTest.MANAGER, roles = "MANAGER")
class AnnouncementControllerIntegrationTest {

    static final String TENANT = "ayse.demir@lindenhof.example";
    static final String MANAGER = "sabine.weber@lindenhof.example";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private BuildingRepository buildingRepository;

    private Building ownBuilding;
    private Building otherBuilding;

    @BeforeEach
    void setUp() {
        announcementRepository.deleteAll();

        ownBuilding = building("Haus 7");
        otherBuilding = building("Haus 12");
    }

    @AfterEach
    void tearDown() {
        announcementRepository.deleteAll();
    }

    // GET /api/announcements

    @Test
    @WithMockUser(username = TENANT, roles = "TENANT")
    void getAllAnnouncements_asTenant_returnsWholeComplexAndOwnBuildingNewestFirst() throws Exception {
        save("Ganze Anlage", AnnouncementCategory.GARAGE, null);
        save("Eigenes Haus", AnnouncementCategory.MAINTENANCE, ownBuilding);
        save("Anderes Haus", AnnouncementCategory.MAINTENANCE, otherBuilding);

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Eigenes Haus", "Ganze Anlage")))
                .andExpect(jsonPath("$[0].buildingName").value(ownBuilding.getName()))
                .andExpect(jsonPath("$[1].buildingName").isEmpty());
    }

    @Test
    void getAllAnnouncements_asManager_returnsAll() throws Exception {
        save("Ganze Anlage", AnnouncementCategory.GARAGE, null);
        save("Eigenes Haus", AnnouncementCategory.MAINTENANCE, ownBuilding);
        save("Anderes Haus", AnnouncementCategory.MAINTENANCE, otherBuilding);

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Anderes Haus", "Eigenes Haus", "Ganze Anlage")));
    }

    @Test
    @WithMockUser(username = TENANT, roles = "TENANT")
    void getAllAnnouncements_withCategory_keepsBuildingFilter() throws Exception {
        save("Garage", AnnouncementCategory.GARAGE, null);
        save("Eigenes Haus", AnnouncementCategory.MAINTENANCE, ownBuilding);
        save("Anderes Haus", AnnouncementCategory.MAINTENANCE, otherBuilding);

        mockMvc.perform(get("/api/announcements").param("category", "MAINTENANCE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Eigenes Haus")));
    }

    @Test
    void getAllAnnouncements_withUnknownCategory_returns400() throws Exception {
        mockMvc.perform(get("/api/announcements").param("category", "PARTY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // GET /api/announcements?upcoming=true

    @Test
    void getAllAnnouncements_upcoming_returnsTodayAndLaterSortedByEventDate() {
        save("Ohne Datum", null);
        save("Übermorgen", LocalDate.of(2027, 1, 17));
        save("Heute", LocalDate.of(2027, 1, 15));
        save("Gestern", LocalDate.of(2027, 1, 14));
        save("Morgen", LocalDate.of(2027, 1, 16));

        assertThat(upcomingTitlesAt("2027-01-15T09:00:00Z")).containsExactly("Heute", "Morgen", "Übermorgen");
    }

    @Test
    void getAllAnnouncements_upcoming_usesGermanDateJustAfterMidnight() {
        save("14. Januar", LocalDate.of(2027, 1, 14));
        save("15. Januar", LocalDate.of(2027, 1, 15));

        assertThat(upcomingTitlesAt("2027-01-14T22:59:00Z")).containsExactly("14. Januar", "15. Januar");
        assertThat(upcomingTitlesAt("2027-01-14T23:30:00Z")).containsExactly("15. Januar");
    }

    @Test
    @WithMockUser(username = TENANT, roles = "TENANT")
    void getAllAnnouncements_upcomingParam_filtersByDateAndBuilding() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Berlin"));
        save("Später", AnnouncementCategory.KITA, null, today.plusDays(20));
        save("Bald", AnnouncementCategory.GARAGE, ownBuilding, today.plusDays(10));
        save("Vorbei", AnnouncementCategory.GARAGE, null, today.minusDays(10));
        save("Anderes Haus", AnnouncementCategory.GARAGE, otherBuilding, today.plusDays(10));

        mockMvc.perform(get("/api/announcements").param("upcoming", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Bald", "Später")));
    }

    // POST /api/announcements

    @Test
    void createAnnouncement_returns201WithAuthorAndBuilding() throws Exception {
        mockMvc.perform(post("/api/announcements").with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson("Laternenfest", "KITA", ownBuilding.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Laternenfest"))
                .andExpect(jsonPath("$.category").value("KITA"))
                .andExpect(jsonPath("$.eventDate").value("2027-01-15"))
                .andExpect(jsonPath("$.buildingId").value(ownBuilding.getId()))
                .andExpect(jsonPath("$.authorName").value(user(MANAGER).getFullName()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        assertThat(announcementRepository.count()).isEqualTo(1);
    }

    @Test
    void createAnnouncement_withBlankTitle_returns400ValidationFailed() throws Exception {
        mockMvc.perform(post("/api/announcements").with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson(" ", "KITA", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("title: must not be blank"));

        assertThat(announcementRepository.count()).isZero();
    }

    @Test
    void createAnnouncement_withUnknownBuilding_returns404() throws Exception {
        mockMvc.perform(post("/api/announcements").with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson("Laternenfest", "KITA", 999999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BUILDING_NOT_FOUND"));

        assertThat(announcementRepository.count()).isZero();
    }

    @Test
    @WithMockUser(username = TENANT, roles = "TENANT")
    void createAnnouncement_asTenant_returns403() throws Exception {
        mockMvc.perform(post("/api/announcements").with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson("Laternenfest", "KITA", null)))
                .andExpect(status().isForbidden());

        assertThat(announcementRepository.count()).isZero();
    }

    // PUT /api/announcements/{id}

    @Test
    void updateAnnouncement_returns200AndSavesChanges() throws Exception {
        Announcement announcement = save("Garage", AnnouncementCategory.GARAGE, ownBuilding);

        mockMvc.perform(put("/api/announcements/{id}", announcement.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson("Laternenfest", "KITA", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(announcement.getId()))
                .andExpect(jsonPath("$.title").value("Laternenfest"))
                .andExpect(jsonPath("$.buildingId").isEmpty());

        Announcement updated = announcementRepository.findById(announcement.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Laternenfest");
        assertThat(updated.getCategory()).isEqualTo(AnnouncementCategory.KITA);
        assertThat(updated.getBuilding()).isNull();
    }

    @Test
    void updateAnnouncement_withoutCategory_returns400ValidationFailed() throws Exception {
        Announcement announcement = save("Garage", AnnouncementCategory.GARAGE, null);

        mockMvc.perform(put("/api/announcements/{id}", announcement.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": \"Garage\", \"body\": \"Text\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void updateAnnouncement_withUnknownId_returns404() throws Exception {
        mockMvc.perform(put("/api/announcements/{id}", 999999).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(announcementJson("Laternenfest", "KITA", null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANNOUNCEMENT_NOT_FOUND"));
    }

    // DELETE /api/announcements/{id}

    @Test
    void deleteAnnouncement_returns204AndRemovesIt() throws Exception {
        Announcement announcement = save("Garage", AnnouncementCategory.GARAGE, null);

        mockMvc.perform(delete("/api/announcements/{id}", announcement.getId()).with(csrfCookieAndHeader()))
                .andExpect(status().isNoContent());

        assertThat(announcementRepository.existsById(announcement.getId())).isFalse();
    }

    @Test
    void deleteAnnouncement_withUnknownId_returns404() throws Exception {
        mockMvc.perform(delete("/api/announcements/{id}", 999999).with(csrfCookieAndHeader()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANNOUNCEMENT_NOT_FOUND"));
    }

    private Announcement save(String title, AnnouncementCategory category, Building building) {
        return save(title, category, building, LocalDate.of(2027, 1, 15));
    }

    private void save(String title, LocalDate eventDate) {
        save(title, AnnouncementCategory.GENERAL, null, eventDate);
    }

    private Announcement save(String title, AnnouncementCategory category, Building building, LocalDate eventDate) {
        return announcementRepository.save(new Announcement(title, "Text", category, eventDate, building,
                user(MANAGER)));
    }

    private List<String> upcomingTitlesAt(String now) {
        AnnouncementService service = new AnnouncementService(announcementRepository, appUserRepository,
                buildingRepository, Clock.fixed(Instant.parse(now), ZoneOffset.UTC));

        return service.getAllAnnouncements(MANAGER, null, true).stream()
                .map(AnnouncementResponse::title)
                .toList();
    }

    private static String announcementJson(String title, String category, Long buildingId) {
        return """
                {
                  "title": "%s",
                  "body": "Alle sind eingeladen",
                  "category": "%s",
                  "eventDate": "2027-01-15",
                  "buildingId": %s
                }
                """.formatted(title, category, buildingId);
    }

    private Building building(String name) {
        return buildingRepository.findAll().stream()
                .filter(building -> building.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private AppUser user(String email) {
        return appUserRepository.findByEmail(email).orElseThrow();
    }
}
