package com.example.gameon.dto;

import com.example.gameon.model.Sport;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record UserDto(Long id, String name, String email) {
    }

    public record LoginResponse(String token, UserDto user) {
    }

    public record SlotDto(Long id, LocalTime startTime, LocalTime endTime) {
    }

    /** A venue's recurring slot resolved for a concrete date. */
    public record SlotAvailabilityDto(Long id, LocalTime startTime, LocalTime endTime, boolean available, String reason) {
    }

    public record VenueDto(Long id, String name, String location, List<Sport> sports, List<SlotDto> slots) {
    }

    public record VenueSummaryDto(Long id, String name, String location) {
    }

    public record PlayerDto(Long id, String name) {
    }

    public record GameRequest(
            @NotNull(message = "Sport is required") Sport sport,
            @NotNull(message = "Venue is required") Long venueId,
            @NotNull(message = "Date is required") LocalDate date,
            @NotNull(message = "Time slot is required") Long slotId,
            @NotNull(message = "Max players is required")
            @Min(value = 2, message = "A game needs at least 2 players")
            @Max(value = 50, message = "A game can have at most 50 players")
            Integer maxPlayers) {
    }

    public enum GameState {OPEN, FULL, CANCELLED, COMPLETED}

    public record GameDto(
            Long id,
            Sport sport,
            VenueSummaryDto venue,
            LocalDate date,
            SlotDto slot,
            int maxPlayers,
            int participantCount,
            int spotsLeft,
            GameState status,
            PlayerDto creator,
            List<PlayerDto> participants,
            boolean createdByMe,
            boolean joinedByMe) {
    }

    public record ErrorDto(String message) {
    }
}
