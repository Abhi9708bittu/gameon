package com.example.gameon.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "venues")
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String location;

    @ElementCollection
    @CollectionTable(name = "venue_sports", joinColumns = @JoinColumn(name = "venue_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "sport", nullable = false)
    private Set<Sport> sports = EnumSet.noneOf(Sport.class);

    /** Recurring daily slots: the same slots repeat every day for this venue. */
    @OneToMany(mappedBy = "venue", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startTime")
    private List<TimeSlot> slots = new ArrayList<>();

    protected Venue() {
    }

    public Venue(String name, String location, Set<Sport> sports) {
        this.name = name;
        this.location = location;
        this.sports = EnumSet.copyOf(sports);
    }

    public void addSlot(LocalTime start, LocalTime end) {
        slots.add(new TimeSlot(this, start, end));
    }

    public boolean supports(Sport sport) {
        return sports.contains(sport);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public Set<Sport> getSports() {
        return sports;
    }

    public List<TimeSlot> getSlots() {
        return slots;
    }
}
