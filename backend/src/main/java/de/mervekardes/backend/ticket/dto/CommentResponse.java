package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketComment;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.Role;

import java.time.Instant;

public record CommentResponse(
        Long id,
        String body,
        Instant createdAt,
        Long authorId,
        String authorName,
        Role authorRole
) {
    public static CommentResponse from(TicketComment comment) {
        AppUser author = comment.getAuthor();
        return new CommentResponse(
                comment.getId(),
                comment.getBody(),
                comment.getCreatedAt(),
                author.getId(),
                author.getRole() == Role.CRAFTSMAN ? author.getCompanyName() : author.getFullName(),
                author.getRole()
        );
    }
}
