package de.mervekardes.backend.ticket;

import de.mervekardes.backend.ticket.dto.CommentResponse;
import de.mervekardes.backend.ticket.dto.CreateCommentRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class TicketCommentController {

    private final TicketCommentService ticketCommentService;

    @GetMapping
    public List<CommentResponse> getComments(@PathVariable Long ticketId, Authentication authentication) {
        return ticketCommentService.getComments(authentication.getName(), ticketId);
    }

    @PostMapping
    public ResponseEntity<CommentResponse> addComment(@PathVariable Long ticketId,
                                                      @Valid @RequestBody CreateCommentRequest request,
                                                      Authentication authentication) {
        CommentResponse response = ticketCommentService.addComment(authentication.getName(), ticketId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
