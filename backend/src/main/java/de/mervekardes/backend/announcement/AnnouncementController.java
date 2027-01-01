package de.mervekardes.backend.announcement;

import de.mervekardes.backend.announcement.dto.AnnouncementRequest;
import de.mervekardes.backend.announcement.dto.AnnouncementResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    @GetMapping
    public List<AnnouncementResponse> getAllAnnouncements(@RequestParam(required = false) AnnouncementCategory category,
                                                          @RequestParam(defaultValue = "false") boolean upcoming,
                                                          Authentication authentication) {
        return announcementService.getAllAnnouncements(authentication.getName(), category, upcoming);
    }

    @PostMapping
    public ResponseEntity<AnnouncementResponse> createAnnouncement(@Valid @RequestBody AnnouncementRequest request,
                                                                   Authentication authentication) {
        AnnouncementResponse response = announcementService.createAnnouncement(authentication.getName(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{id}")
    public AnnouncementResponse updateAnnouncement(@PathVariable Long id,
                                                   @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.updateAnnouncement(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        return ResponseEntity.noContent().build();
    }
}
