package com.example.gameon;

import com.example.gameon.config.DataSeeder;
import com.example.gameon.model.Game;
import com.example.gameon.model.Sport;
import com.example.gameon.model.Venue;
import com.example.gameon.repo.GameRepository;
import com.example.gameon.repo.UserRepository;
import com.example.gameon.repo.VenueRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GameFlowTest {

    /** Each test books its own far-future date so tests never collide on a slot. */
    private static final AtomicInteger DAY = new AtomicInteger(30);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired VenueRepository venues;
    @Autowired GameRepository games;
    @Autowired UserRepository users;
    @Autowired TransactionTemplate tx;

    String aarav, priya, rohan;
    LocalDate date;
    long playArena, turfPark, playArenaSlot, playArenaSlot2, turfParkSlot;

    @BeforeEach
    void setUp() throws Exception {
        aarav = login("aarav@gameon.dev");
        priya = login("priya@gameon.dev");
        rohan = login("rohan@gameon.dev");
        date = LocalDate.now().plusDays(DAY.getAndIncrement());
        tx.executeWithoutResult(s -> {
            Venue pa = venueByName("Play Arena");
            Venue tp = venueByName("Turf Park");
            playArena = pa.getId();
            turfPark = tp.getId();
            playArenaSlot = pa.getSlots().get(0).getId();
            playArenaSlot2 = pa.getSlots().get(1).getId();
            turfParkSlot = tp.getSlots().get(0).getId();
        });
    }

    @Test
    void loginRejectsBadPasswordAndApiRequiresToken() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "aarav@gameon.dev", "password", "nope"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/games")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/games").header("Authorization", "Bearer garbage")).andExpect(status().isUnauthorized());
    }

    @Test
    void creatorBecomesParticipant() throws Exception {
        create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 4)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.participantCount").value(1))
                .andExpect(jsonPath("$.participants[0].name").value("Aarav Mehta"))
                .andExpect(jsonPath("$.createdByMe").value(true))
                .andExpect(jsonPath("$.joinedByMe").value(true))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void joinRejectsDuplicateAndFullGame() throws Exception {
        long id = id(create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 2));

        call(aarav, post("/api/games/" + id + "/join"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already joined")));
        call(priya, post("/api/games/" + id + "/join"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULL"))
                .andExpect(jsonPath("$.spotsLeft").value(0));
        call(rohan, post("/api/games/" + id + "/join"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("full")));
    }

    @Test
    void venueCannotBeDoubleBookedButOtherVenuesCan() throws Exception {
        create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 4).andExpect(status().isCreated());
        create(priya, Sport.FOOTBALL, playArena, playArenaSlot, 10)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already booked")));
        // same time, different venue
        create(priya, Sport.FOOTBALL, turfPark, turfParkSlot, 10).andExpect(status().isCreated());
        // same venue, different slot
        create(priya, Sport.FOOTBALL, playArena, playArenaSlot2, 10).andExpect(status().isCreated());
    }

    @Test
    void rejectsUnsupportedSportForeignSlotAndPastDate() throws Exception {
        create(aarav, Sport.TENNIS, playArena, playArenaSlot, 4)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("does not support")));
        create(aarav, Sport.BADMINTON, playArena, turfParkSlot, 4)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("does not belong")));
        call(aarav, post("/api/games").contentType(MediaType.APPLICATION_JSON)
                .content(body(Sport.BADMINTON, playArena, LocalDate.now().minusDays(1), playArenaSlot, 4)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("future")));
    }

    @Test
    void onlyCreatorEditsAndCapacityCannotDropBelowParticipants() throws Exception {
        long id = id(create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 4));
        call(priya, post("/api/games/" + id + "/join")).andExpect(status().isOk());
        call(rohan, post("/api/games/" + id + "/join")).andExpect(status().isOk());

        String shrinkTo2 = body(Sport.BADMINTON, playArena, date, playArenaSlot, 2);
        call(priya, put("/api/games/" + id).contentType(MediaType.APPLICATION_JSON).content(shrinkTo2))
                .andExpect(status().isForbidden());
        call(aarav, put("/api/games/" + id).contentType(MediaType.APPLICATION_JSON).content(shrinkTo2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("participant count")));

        // keeping its own slot is not a double booking; moving slot + resizing to exactly 3 works
        call(aarav, put("/api/games/" + id).contentType(MediaType.APPLICATION_JSON)
                .content(body(Sport.CRICKET, playArena, date, playArenaSlot2, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sport").value("CRICKET"))
                .andExpect(jsonPath("$.slot.id").value(playArenaSlot2))
                .andExpect(jsonPath("$.status").value("FULL"));
    }

    @Test
    void cancelMarksGameAndBlocksJoinAndFreesSlot() throws Exception {
        long id = id(create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 4));
        call(priya, post("/api/games/" + id + "/cancel")).andExpect(status().isForbidden());
        call(aarav, post("/api/games/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        call(priya, post("/api/games/" + id + "/join"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("cancelled")));
        // still retrievable, hidden from the default listing, and the slot is bookable again
        call(aarav, get("/api/games/" + id)).andExpect(jsonPath("$.status").value("CANCELLED"));
        call(aarav, get("/api/games").param("date", date.toString())).andExpect(jsonPath("$", hasSize(0)));
        create(priya, Sport.BADMINTON, playArena, playArenaSlot, 4).andExpect(status().isCreated());
    }

    @Test
    void cannotJoinPastGame() throws Exception {
        long id = tx.execute(s -> {
            Venue pa = venueByName("Play Arena");
            Game g = new Game(users.findByEmailIgnoreCase("aarav@gameon.dev").orElseThrow());
            g.schedule(Sport.BADMINTON, pa, LocalDate.now().minusDays(1), pa.getSlots().get(0), 4);
            return games.save(g).getId();
        });
        call(priya, post("/api/games/" + id + "/join"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("past")));
        call(priya, get("/api/games/" + id)).andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void leaveFreesCapacityAndCreatorLeavingKeepsGame() throws Exception {
        long id = id(create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 2));
        call(priya, post("/api/games/" + id + "/join")).andExpect(status().isOk());
        call(rohan, post("/api/games/" + id + "/leave")).andExpect(status().isConflict());

        // creator leaves: game survives, creator keeps ownership, a spot opens up
        call(aarav, post("/api/games/" + id + "/leave"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.participantCount").value(1))
                .andExpect(jsonPath("$.createdByMe").value(true))
                .andExpect(jsonPath("$.joinedByMe").value(false));
        call(rohan, post("/api/games/" + id + "/join")).andExpect(status().isOk());
        call(aarav, post("/api/games/" + id + "/cancel")).andExpect(status().isOk());
    }

    @Test
    void bookingsListCreatedAndJoinedWithoutDuplicates() throws Exception {
        long mine = id(create(rohan, Sport.BADMINTON, playArena, playArenaSlot, 4));
        long joined = id(create(priya, Sport.FOOTBALL, turfPark, turfParkSlot, 10));
        call(priya, post("/api/games/" + mine + "/join")).andExpect(status().isOk());
        call(rohan, post("/api/games/" + joined + "/join")).andExpect(status().isOk());

        JsonNode bookings = json.readTree(call(rohan, get("/api/me/bookings"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long mineCount = 0, joinedCount = 0;
        for (JsonNode g : bookings) {
            if (g.get("id").asLong() == mine) mineCount++;
            if (g.get("id").asLong() == joined) joinedCount++;
        }
        org.junit.jupiter.api.Assertions.assertEquals(1, mineCount, "created+joined game must appear once");
        org.junit.jupiter.api.Assertions.assertEquals(1, joinedCount);
    }

    @Test
    void slotAvailabilityReflectsBookings() throws Exception {
        long id = id(create(aarav, Sport.BADMINTON, playArena, playArenaSlot, 4));
        call(priya, get("/api/venues/" + playArena + "/slots").param("date", date.toString()))
                .andExpect(jsonPath("$[0].available").value(false))
                .andExpect(jsonPath("$[0].reason").value("Booked"))
                .andExpect(jsonPath("$[1].available").value(true));
        call(aarav, get("/api/venues/" + playArena + "/slots").param("date", date.toString())
                .param("excludeGameId", String.valueOf(id)))
                .andExpect(jsonPath("$[0].available").value(true));
        call(aarav, get("/api/games/" + id))
                .andExpect(jsonPath("$.participants[*].name", contains("Aarav Mehta")));
    }

    // ---------- helpers ----------

    private Venue venueByName(String name) {
        return venues.findAll().stream().filter(v -> v.getName().equals(name)).findFirst().orElseThrow();
    }

    private String login(String email) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", DataSeeder.DEMO_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    private ResultActions call(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions create(String token, Sport sport, long venueId, long slotId, int maxPlayers) throws Exception {
        return call(token, post("/api/games").contentType(MediaType.APPLICATION_JSON)
                .content(body(sport, venueId, date, slotId, maxPlayers)));
    }

    private String body(Sport sport, long venueId, LocalDate date, long slotId, int maxPlayers) throws Exception {
        return json.writeValueAsString(Map.of("sport", sport.name(), "venueId", venueId, "date", date.toString(),
                "slotId", slotId, "maxPlayers", maxPlayers));
    }

    private long id(ResultActions created) throws Exception {
        return json.readTree(created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .get("id").asLong();
    }
}
