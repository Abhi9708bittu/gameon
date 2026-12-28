package com.example.gameon.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "games")
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sport sport;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id")
    private TimeSlot slot;

    @Column(name = "game_date", nullable = false)
    private LocalDate gameDate;

    @Column(nullable = false)
    private int maxPlayers;

    @Column(nullable = false)
    private boolean cancelled;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id")
    private User creator;

    /** Set + composite PK on the join table makes duplicate joins impossible at the DB level too. */
    @ManyToMany
    @JoinTable(name = "game_participants",
            joinColumns = @JoinColumn(name = "game_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> participants = new HashSet<>();

    protected Game() {
    }

    public Game(User creator) {
        this.creator = creator;
        this.participants.add(creator);
    }

    public void schedule(Sport sport, Venue venue, LocalDate gameDate, TimeSlot slot, int maxPlayers) {
        this.sport = sport;
        this.venue = venue;
        this.gameDate = gameDate;
        this.slot = slot;
        this.maxPlayers = maxPlayers;
    }

    public LocalDateTime startsAt() {
        return LocalDateTime.of(gameDate, slot.getStartTime());
    }

    public boolean isFull() {
        return participants.size() >= maxPlayers;
    }

    public boolean hasParticipant(Long userId) {
        return participants.stream().anyMatch(p -> p.getId().equals(userId));
    }

    public void cancel() {
        this.cancelled = true;
    }

    public Long getId() {
        return id;
    }

    public Sport getSport() {
        return sport;
    }

    public Venue getVenue() {
        return venue;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public LocalDate getGameDate() {
        return gameDate;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public User getCreator() {
        return creator;
    }

    public Set<User> getParticipants() {
        return participants;
    }
}
