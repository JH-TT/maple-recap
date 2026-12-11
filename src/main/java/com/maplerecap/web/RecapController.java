package com.maplerecap.web;

import com.maplerecap.recap.Recap;
import com.maplerecap.recap.RecapService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/recaps")
public class RecapController {

    private final RecapService recapService;

    public RecapController(RecapService recapService) {
        this.recapService = recapService;
    }

    /** 예: GET /api/recaps/닉네임?year=2026 */
    @GetMapping("/{nickname}")
    public Recap getRecap(@PathVariable @NotBlank @Size(max = 12) String nickname,
                          @RequestParam int year,
                          @RequestParam(defaultValue = "false") boolean refresh) {
        return recapService.getRecap(nickname, year, refresh);
    }
}
