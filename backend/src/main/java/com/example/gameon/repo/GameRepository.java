package com.example.gameon.repo;

import com.example.gameon.model.Game;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {

    /** Serialises join/leave/edit on a game so capacity checks cannot race. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Game g where g.id = :id")
    Optional<Game> findByIdForUpdate(@Param("id") Long id);

    /** True when another active game at the venue overlaps [start, end) on that date. */
    @Query("""
            select count(g) > 0 from Game g
            where g.venue.id = :venueId
              and g.gameDate = :date
              and g.cancelled = false
              and g.id <> :excludeGameId
              and g.slot.startTime < :end
              and g.slot.endTime > :start
            """)
    boolean existsOverlapping(@Param("venueId") Long venueId,
                              @Param("date") LocalDate date,
                              @Param("start") LocalTime start,
                              @Param("end") LocalTime end,
                              @Param("excludeGameId") Long excludeGameId);

    @Query("select g from Game g where g.venue.id = :venueId and g.gameDate = :date and g.cancelled = false")
    List<Game> findActiveByVenueAndDate(@Param("venueId") Long venueId, @Param("date") LocalDate date);

    /** distinct: a creator who is also a participant must appear once. */
    @Query("""
            select distinct g from Game g left join g.participants p
            where g.creator.id = :userId or p.id = :userId
            """)
    List<Game> findBookingsOf(@Param("userId") Long userId);
}
