package olzhas.nurseit.spring.controllers;

import olzhas.nurseit.spring.dtos.InsightResponseDTO;
import olzhas.nurseit.spring.services.InsightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/insights")
public class InsightController {

    private final InsightService insightService;

    @Autowired
    public InsightController(InsightService insightService) {
        this.insightService = insightService;
    }

    @GetMapping
    public ResponseEntity<InsightResponseDTO> getInsights() {
        try {
            String username = SecurityContextHolder.getContext()
                    .getAuthentication().getName();
            String insights = insightService.getInsights(username);
            return ResponseEntity.ok(new InsightResponseDTO(insights));
        } catch (Exception e) {
            return ResponseEntity.ok(
                    new InsightResponseDTO("Could not generate insights right now. Try again in a minute.")
            );
        }
    }

    private static String getName() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
}