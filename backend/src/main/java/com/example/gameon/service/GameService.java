package com.example.gameon.service;

import com.example.gameon.dto.Dtos.GameDto;
import com.example.gameon.dto.Dtos.GameRequest;
import com.example.gameon.dto.Dtos.GameState;
import com.example.gameon.dto.Dtos.PlayerDto;
import com.example.gameon.dto.Dtos.SlotAvailabilityDto;
import com.example.gameon.dto.Dtos.SlotDto;
import com.example.gameon.dto.Dtos.VenueSummaryDto;
import com.example.gameon.model.Game;
import com.example.gameon.model.Sport;
import com.example.gameon.model.TimeSlot;
import com.example.gameon.model.User;
import com.example.gameon.model.Venue;
import com.example.gameon.repo.GameRepository;
import com.example.gameon.repo.UserRepository;
import com.example.gameon.repo.VenueRepository;
import com.example.gameon.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GameService {

    private static final long NO_GAME = -1L;

    private static final Comparator<Game> BY_START = Comparator.comparing(Game::startsAt).thenComparing(Game::getId);

    private final GameRepository games;
    private final VenueRepository venues;
    private final UserRepository users;
    private final Clock clock;

    public GameService(GameRepository games, VenueRepository venues, UserRepository users, Clock clock) {
        this.games = games;
        this.venues = venues;
        this.users = users;
        this.clock = clock;
    }

    // ---------- queries ----------

    /**
     * Lists games ordered by start time. By default only upcoming, non-cancelled games are returned;
     * {@code includeAll} adds past and cancelled ones.
     */
    @Transactional(readOnly = true)
    public List<GameDto> list(Long userId, Sport sport, Long venueId, LocalDate date, boolean includeAll) {
        LocalDateTime now = now();
        return games.findAll().stream()
                .filter(g -> sport == null || g.getSport() == sport)
                .filter(g -> venueId == null || g.getVenue().getId().equals(venueId))
                .filter(g -> date == null || g.getGameDate().equals(date))
                .filter(g -> includeAll || (!g.isCancelled() && g.startsAt().isAfter(now)))
                .sorted(BY_START)
                .map(g -> toDto(g, userId, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public GameDto get(Long userId, Long gameId) {
        Game game = games.findById(gameId).orElseThrow(() -> ApiException.notFound("Game not found"));
        return toDto(game, userId, now());
    }

    /** Games the user created or joined; each game appears once even when both apply. */
    @Transactional(readOnly = true)
    public List<GameDto> bookings(Long userId) {
        LocalDateTime now = now();
        return games.findBookingsOf(userId).stream()
                .sorted(BY_START)
                .map(g -> toDto(g, userId, now))
                .toList();
    }

    /** The venue's recurring slots resolved for one date: which are still bookable. */
    @Transactional(readOnly = true)
    public List<SlotAvailabilityDto> slotAvailability(Long venueId, LocalDate date, Long excludeGameId) {
        Venue venue = venues.findById(venueId).orElseThrow(() -> ApiException.notFound("Venue not found"));
        LocalDateTime now = now();
        List<Game> booked = games.findActiveByVenueAndDate(venueId, date).stream()
                .filter(g -> !g.getId().equals(excludeGameId))
                .toList();
        return venue.getSlots().stream().map(slot -> {
            String reason = null;
            if (!LocalDateTime.of(date, slot.getStartTime()).isAfter(now)) {
                reason = "Past";
            } else if (booked.stream().anyMatch(g -> overlaps(g.getSlot(), slot))) {
                reason = "Booked";
            }
            return new SlotAvailabilityDto(slot.getId(), slot.getStartTime(), slot.getEndTime(), reason == null, reason);
        }).toList();
    }

    // ---------- commands ----------

    @Transactional
    public GameDto create(Long userId, GameRequest request) {
        User creator = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        Game game = new Game(creator); // creator is automatically the first participant
        applySchedule(game, request, NO_GAME);
        return toDto(games.save(game), userId, now());
    }

    @Transactional
    public GameDto update(Long userId, Long gameId, GameRequest request) {
        Game game = lock(gameId);
        requireCreator(game, userId, "edit");
        requireActive(game, "edited");
        if (request.maxPlayers() < game.getParticipants().size()) {
            throw ApiException.conflict("Capacity cannot be lower than the current participant count ("
                    + game.getParticipants().size() + ")");
        }
        applySchedule(game, request, game.getId());
        return toDto(game, userId, now());
    }

    @Transactional
    public GameDto cancel(Long userId, Long gameId) {
        Game game = lock(gameId);
        requireCreator(game, userId, "cancel");
        requireActive(game, "cancelled");
        game.cancel();
        return toDto(game, userId, now());
    }

    @Transactional
    public GameDto join(Long userId, Long gameId) {
        Game game = lock(gameId);
        requireActive(game, "joined");
        if (game.hasParticipant(userId)) {
            throw ApiException.conflict("You have already joined this game");
        }
        if (game.isFull()) {
            throw ApiException.conflict("This game is full");
        }
        game.getParticipants().add(users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found")));
        return toDto(game, userId, now());
    }

    /** The creator may leave too: the game stays, and they keep the right to edit or cancel it. */
    @Transactional
    public GameDto leave(Long userId, Long gameId) {
        Game game = lock(gameId);
        requireActive(game, "left");
        if (!game.getParticipants().removeIf(p -> p.getId().equals(userId))) {
            throw ApiException.conflict("You are not a participant of this game");
        }
        return toDto(game, userId, now());
    }

    // ---------- rules ----------

    /** Validates sport/venue/slot/date and books the slot, holding the venue lock to prevent double booking. */
    private void applySchedule(Game game, GameRequest request, long excludeGameId) {
        Venue venue = venues.findByIdForUpdate(request.venueId())
                .orElseThrow(() -> ApiException.badRequest("Venue not found"));
        if (!venue.supports(request.sport())) {
            throw ApiException.badRequest(venue.getName() + " does not support " + label(request.sport()));
        }
        TimeSlot slot = venue.getSlots().stream()
                .filter(s -> s.getId().equals(request.slotId()))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("That time slot does not belong to " + venue.getName()));
        if (!LocalDateTime.of(request.date(), slot.getStartTime()).isAfter(now())) {
            throw ApiException.badRequest("A game must be scheduled in the future");
        }
        if (games.existsOverlapping(venue.getId(), request.date(), slot.getStartTime(), slot.getEndTime(),
                excludeGameId)) {
            throw ApiException.conflict(venue.getName() + " is already booked for that slot on " + request.date());
        }
        game.schedule(request.sport(), venue, request.date(), slot, request.maxPlayers());
    }

    private Game lock(Long gameId) {
        return games.findByIdForUpdate(gameId).orElseThrow(() -> ApiException.notFound("Game not found"));
    }

    private void requireCreator(Game game, Long userId, String action) {
        if (!game.getCreator().getId().equals(userId)) {
            throw ApiException.forbidden("Only the creator can " + action + " this game");
        }
    }

    private void requireActive(Game game, String action) {
        if (game.isCancelled()) {
            throw ApiException.conflict("A cancelled game cannot be " + action);
        }
        if (!game.startsAt().isAfter(now())) {
            throw ApiException.conflict("A past game cannot be " + action);
        }
    }

    private static boolean overlaps(TimeSlot a, TimeSlot b) {
        return a.getStartTime().isBefore(b.getEndTime()) && b.getStartTime().isBefore(a.getEndTime());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String label(Sport sport) {
        return sport.name().toLowerCase().replace('_', ' ');
    }

    // ---------- mapping ----------

    private GameDto toDto(Game game, Long userId, LocalDateTime now) {
        Set<User> participants = game.getParticipants();
        Long creatorId = game.getCreator().getId();
        GameState state;
        if (game.isCancelled()) {
            state = GameState.CANCELLED;
        } else if (!game.startsAt().isAfter(now)) {
            state = GameState.COMPLETED;
        } else {
            state = game.isFull() ? GameState.FULL : GameState.OPEN;
        }
        List<PlayerDto> players = participants.stream()
                .sorted(Comparator.comparing((User u) -> !u.getId().equals(creatorId)).thenComparing(User::getName))
                .map(u -> new PlayerDto(u.getId(), u.getName()))
                .collect(Collectors.toList());
        return new GameDto(
                game.getId(),
                game.getSport(),
                new VenueSummaryDto(game.getVenue().getId(), game.getVenue().getName(), game.getVenue().getLocation()),
                game.getGameDate(),
                new SlotDto(game.getSlot().getId(), game.getSlot().getStartTime(), game.getSlot().getEndTime()),
                game.getMaxPlayers(),
                participants.size(),
                Math.max(0, game.getMaxPlayers() - participants.size()),
                state,
                new PlayerDto(creatorId, game.getCreator().getName()),
                players,
                creatorId.equals(userId),
                game.hasParticipant(userId));
    }
}
