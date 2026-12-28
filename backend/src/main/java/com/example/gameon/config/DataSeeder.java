package com.example.gameon.config;

import com.example.gameon.model.Game;
import com.example.gameon.model.Sport;
import com.example.gameon.model.User;
import com.example.gameon.model.Venue;
import com.example.gameon.repo.GameRepository;
import com.example.gameon.repo.UserRepository;
import com.example.gameon.repo.VenueRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/** Seeds demo users, venues with recurring daily slots, and a few upcoming games. */
@Component
public class DataSeeder implements CommandLineRunner {

    public static final String DEMO_PASSWORD = "password123";

    /** Recurring slots (start hours, one hour each) shared by all seeded venues. */
    private static final int[] SLOT_START_HOURS = {6, 7, 8, 9, 17, 18, 19, 20, 21};

    private final UserRepository users;
    private final VenueRepository venues;
    private final GameRepository games;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DataSeeder(UserRepository users, VenueRepository venues, GameRepository games,
                      PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.venues = venues;
        this.games = games;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        User aarav = users.save(new User("Aarav Mehta", "aarav@gameon.dev", hash));
        User priya = users.save(new User("Priya Nair", "priya@gameon.dev", hash));
        User rohan = users.save(new User("Rohan Das", "rohan@gameon.dev", hash));
        User meera = users.save(new User("Meera Iyer", "meera@gameon.dev", hash));

        Venue playArena = venue("Play Arena", "HSR Layout",
                Set.of(Sport.BADMINTON, Sport.FOOTBALL, Sport.CRICKET));
        Venue smashCourt = venue("Smash Court", "Koramangala",
                Set.of(Sport.BADMINTON, Sport.TABLE_TENNIS, Sport.SQUASH));
        Venue turfPark = venue("Turf Park", "Indiranagar",
                Set.of(Sport.FOOTBALL, Sport.CRICKET));
        Venue aceClub = venue("Ace Sports Club", "Whitefield",
                Set.of(Sport.TENNIS, Sport.BASKETBALL, Sport.BADMINTON));

        LocalDate today = LocalDate.now(clock);
        game(aarav, Sport.BADMINTON, playArena, today.plusDays(1), 19, 4, List.of(priya));
        game(priya, Sport.FOOTBALL, turfPark, today.plusDays(1), 18, 10, List.of(aarav, rohan));
        game(rohan, Sport.TABLE_TENNIS, smashCourt, today.plusDays(2), 7, 2, List.of(meera));
        game(meera, Sport.TENNIS, aceClub, today.plusDays(3), 8, 4, List.of());
    }

    private Venue venue(String name, String location, Set<Sport> sports) {
        Venue venue = new Venue(name, location, sports);
        for (int hour : SLOT_START_HOURS) {
            venue.addSlot(LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0));
        }
        return venues.save(venue);
    }

    private void game(User creator, Sport sport, Venue venue, LocalDate date, int startHour, int maxPlayers,
                      List<User> others) {
        Game game = new Game(creator);
        game.schedule(sport, venue, date,
                venue.getSlots().stream()
                        .filter(s -> s.getStartTime().getHour() == startHour)
                        .findFirst().orElseThrow(),
                maxPlayers);
        game.getParticipants().addAll(others);
        games.save(game);
    }
}
