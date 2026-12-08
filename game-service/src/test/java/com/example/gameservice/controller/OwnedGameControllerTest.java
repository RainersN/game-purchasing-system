package com.example.gameservice.controller;

import com.example.gameservice.service.OwnershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.example.gameservice.TestGames.game;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.CONTENT_DISPOSITION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OwnedGameControllerTest {

    @Mock
    private OwnershipService ownershipService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new OwnedGameController(ownershipService)).build();
    }

    // GET /ownedgames

    @Test
    void listsTheGamesOwnedByTheUser() throws Exception {
        when(ownershipService.getOwnedGames(12L)).thenReturn(List.of(game(35, "Summit Climb", "Co-op climbing")));

        mockMvc.perform(get("/ownedgames").param("userId", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(35))
                .andExpect(jsonPath("$[0].title").value("Summit Climb"));
    }

    @Test
    void ownedGamesNeedsAUserId() throws Exception {
        mockMvc.perform(get("/ownedgames"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ownershipService);
    }

    @Test
    void ownedGamesRejectsAUserIdThatIsNotANumber() throws Exception {
        mockMvc.perform(get("/ownedgames").param("userId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ownershipService);
    }

    // GET /download

    @Test
    void downloadReturnsATextFileForAnOwnedGame() throws Exception {
        when(ownershipService.getOwnedGame(12L, 35L)).thenReturn(game(35, "Summit Climb", "Co-op climbing"));

        mockMvc.perform(get("/download").param("userId", "12").param("gameId", "35"))
                .andExpect(status().isOk())
                .andExpect(header().string(CONTENT_DISPOSITION, containsString("attachment")))
                .andExpect(header().string(CONTENT_DISPOSITION, containsString("Summit Climb.txt")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("Thank you for buying Summit Climb!\n\n"
                        + "Co-op climbing\n\n"
                        + "(This text file stands in for the real game.)\n"));
    }

    @Test
    void downloadIsForbiddenWhenTheUserDoesNotOwnTheGame() throws Exception {
        when(ownershipService.getOwnedGame(12L, 35L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this game"));

        mockMvc.perform(get("/download").param("userId", "12").param("gameId", "35"))
                .andExpect(status().isForbidden());
    }

    @Test
    void downloadNeedsBothIds() throws Exception {
        mockMvc.perform(get("/download").param("userId", "12"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/download").param("gameId", "35"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ownershipService);
    }
}
