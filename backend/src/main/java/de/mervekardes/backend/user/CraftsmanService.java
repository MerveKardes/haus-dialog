package de.mervekardes.backend.user;

import de.mervekardes.backend.ticket.TicketRepository;
import de.mervekardes.backend.ticket.TicketStatus;
import de.mervekardes.backend.ticket.dto.AssigneeJobCount;
import de.mervekardes.backend.user.dto.CraftsmanSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CraftsmanService {

    private final AppUserRepository appUserRepository;
    private final TicketRepository ticketRepository;

    public List<CraftsmanSummaryResponse> getCraftsmen(Trade trade) {
        List<AppUser> craftsmen = (trade == null)
                ? appUserRepository.findAllByRoleOrderByCompanyNameAsc(Role.CRAFTSMAN)
                : appUserRepository.findAllByRoleAndTradeOrderByCompanyNameAsc(Role.CRAFTSMAN, trade);

        Map<Long, Long> openJobs = ticketRepository.countPerAssignee(TicketStatus.IN_PROGRESS).stream()
                .collect(Collectors.toMap(AssigneeJobCount::assigneeId, AssigneeJobCount::count));

        return craftsmen.stream()
                .map(craftsman -> CraftsmanSummaryResponse.from(craftsman,
                        openJobs.getOrDefault(craftsman.getId(), 0L)))
                .toList();
    }
}
