package de.mervekardes.backend.ticket;

import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.CommentResponse;
import de.mervekardes.backend.ticket.dto.CreateCommentRequest;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketCommentService {

    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private final TicketCommentRepository ticketCommentRepository;
    private final AppUserRepository appUserRepository;
    private final TicketService ticketService;

    public List<CommentResponse> getComments(String email, Long ticketId) {
        AppUser currentUser = findUser(email);
        Ticket ticket = ticketService.findAccessibleTicket(currentUser, ticketId);

        return ticketCommentRepository.findAllByTicketOrderByCreatedAtAscIdAsc(ticket).stream()
                .map(CommentResponse::from)
                .toList();
    }

    public CommentResponse addComment(String email, Long ticketId, CreateCommentRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = ticketService.findAccessibleTicket(currentUser, ticketId);

        TicketComment comment = new TicketComment(ticket, currentUser, request.body());

        return CommentResponse.from(ticketCommentRepository.save(comment));
    }

    private AppUser findUser(String email) {
        return appUserRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND, "User not found"));
    }
}
