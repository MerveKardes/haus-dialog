package de.mervekardes.backend.user;

import de.mervekardes.backend.user.dto.CraftsmanSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/craftsmen")
@RequiredArgsConstructor
public class CraftsmanController {

    private final CraftsmanService craftsmanService;

    @GetMapping
    public List<CraftsmanSummaryResponse> getCraftsmen(@RequestParam(required = false) Trade trade) {
        return craftsmanService.getCraftsmen(trade);
    }
}
