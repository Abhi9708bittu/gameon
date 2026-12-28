package com.example.gameon.web;

import com.example.gameon.dto.Dtos.GameDto;
import com.example.gameon.dto.Dtos.GameRequest;
import com.example.gameon.model.Sport;
import com.example.gameon.service.GameService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/games")
    public List<GameDto> list(@AuthenticationPrincipal Long userId,
                              @RequestParam(required = false) Sport sport,
                              @RequestParam(required = false) Long venueId,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              @RequestParam(defaultValue = "false") boolean includeAll) {
        return gameService.list(userId, sport, venueId, date, includeAll);
    }

    @GetMapping("/games/{id}")
    public GameDto get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return gameService.get(userId, id);
    }

    @PostMapping("/games")
    @ResponseStatus(HttpStatus.CREATED)
    public GameDto create(@AuthenticationPrincipal Long userId, @Valid @RequestBody GameRequest request) {
        return gameService.create(userId, request);
    }

    @PutMapping("/games/{id}")
    public GameDto update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                          @Valid @RequestBody GameRequest request) {
        return gameService.update(userId, id, request);
    }

    @PostMapping("/games/{id}/cancel")
    public GameDto cancel(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return gameService.cancel(userId, id);
    }

    @PostMapping("/games/{id}/join")
    public GameDto join(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return gameService.join(userId, id);
    }

    @PostMapping("/games/{id}/leave")
    public GameDto leave(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return gameService.leave(userId, id);
    }

    @GetMapping("/me/bookings")
    public List<GameDto> bookings(@AuthenticationPrincipal Long userId) {
        return gameService.bookings(userId);
    }
}
