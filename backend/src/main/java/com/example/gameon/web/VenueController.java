package com.example.gameon.web;

import com.example.gameon.dto.Dtos.SlotAvailabilityDto;
import com.example.gameon.dto.Dtos.SlotDto;
import com.example.gameon.dto.Dtos.VenueDto;
import com.example.gameon.repo.VenueRepository;
import com.example.gameon.service.GameService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/venues")
public class VenueController {

    private final VenueRepository venues;
    private final GameService gameService;

    public VenueController(VenueRepository venues, GameService gameService) {
        this.venues = venues;
        this.gameService = gameService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<VenueDto> list() {
        return venues.findAll().stream()
                .map(v -> new VenueDto(v.getId(), v.getName(), v.getLocation(),
                        v.getSports().stream().sorted().toList(),
                        v.getSlots().stream()
                                .map(s -> new SlotDto(s.getId(), s.getStartTime(), s.getEndTime()))
                                .toList()))
                .toList();
    }

    /** Slots of a venue for a date, flagged with availability. excludeGameId keeps a game's own slot selectable while editing. */
    @GetMapping("/{id}/slots")
    public List<SlotAvailabilityDto> slots(@PathVariable Long id,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                           @RequestParam(required = false) Long excludeGameId) {
        return gameService.slotAvailability(id, date, excludeGameId);
    }
}
