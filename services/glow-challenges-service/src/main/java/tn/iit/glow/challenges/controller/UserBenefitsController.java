package tn.iit.glow.challenges.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.glow.challenges.api.UserBenefitsResponse;
import tn.iit.glow.challenges.service.ChallengeService;

/** Internal endpoint consumed by Planner and Partner Store to enforce badge entitlements server-side. */
@RestController
@RequestMapping("/internal/benefits")
public class UserBenefitsController {
    private final ChallengeService challengeService;

    public UserBenefitsController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping("/{userId}")
    public UserBenefitsResponse getBenefits(@PathVariable String userId) {
        return challengeService.benefits(userId);
    }
}
