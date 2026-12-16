package com.example.gameservice.service;

import com.example.gameservice.event.PaymentCompletedEvent;
import com.example.gameservice.exception.UnprocessableEventException;
import com.example.gameservice.model.Game;
import com.example.gameservice.model.OwnedGame;
import com.example.gameservice.repository.GameRepository;
import com.example.gameservice.repository.OwnedGameRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.example.gameservice.TestGames.game;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OwnershipServiceTest {

    @Mock
    private GameRepository gameRepository;

    @Mock
    private OwnedGameRepository ownedGameRepository;

    @InjectMocks
    private OwnershipService ownershipService;

    private final PaymentCompletedEvent event = new PaymentCompletedEvent("purchase-1", 12L, 35L, 1795525360L);

    // addOwnedGame (what happens when a PaymentCompleted event arrives)

    @Test
    void savesAnOwnedGameForAValidPurchase() {
        Game game = game(35, "Summit Climb", "Co-op climbing");
        when(gameRepository.findById(35L)).thenReturn(Optional.of(game));

        ownershipService.addOwnedGame(event);

        ArgumentCaptor<OwnedGame> saved = ArgumentCaptor.forClass(OwnedGame.class);
        verify(ownedGameRepository).save(saved.capture());
        assertEquals(12L, saved.getValue().getUserId());
        assertSame(game, saved.getValue().getGame());
        assertEquals("purchase-1", saved.getValue().getPurchaseId());
        assertEquals(Instant.ofEpochSecond(1795525360L), saved.getValue().getPurchasedAt());
    }

    @Test
    void rejectsAPurchaseForAGameThatDoesNotExist() {
        when(gameRepository.findById(35L)).thenReturn(Optional.empty());

        assertThrows(UnprocessableEventException.class, () -> ownershipService.addOwnedGame(event));

        verify(ownedGameRepository, never()).save(any(OwnedGame.class));
    }

    @Test
    void rejectsEventsWithMissingFields() {
        assertThrows(UnprocessableEventException.class,
                () -> ownershipService.addOwnedGame(new PaymentCompletedEvent(null, 12L, 35L, 1L)));
        assertThrows(UnprocessableEventException.class,
                () -> ownershipService.addOwnedGame(new PaymentCompletedEvent("purchase-1", null, 35L, 1L)));
        assertThrows(UnprocessableEventException.class,
                () -> ownershipService.addOwnedGame(new PaymentCompletedEvent("purchase-1", 12L, null, 1L)));
        assertThrows(UnprocessableEventException.class,
                () -> ownershipService.addOwnedGame(new PaymentCompletedEvent("purchase-1", 12L, 35L, null)));

        verifyNoInteractions(gameRepository, ownedGameRepository);
    }

    @Test
    void ignoresADuplicatePurchaseRejectedByTheUniqueConstraint() {
        when(gameRepository.findById(35L)).thenReturn(Optional.of(game(35, "Summit Climb", "Co-op climbing")));
        when(ownedGameRepository.save(any(OwnedGame.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertDoesNotThrow(() -> ownershipService.addOwnedGame(event));
    }

    @Test
    void letsDatabaseErrorsThroughSoTheListenerCanRetryThem() {
        when(gameRepository.findById(35L)).thenThrow(new DataAccessResourceFailureException("db down"));

        assertThrows(DataAccessResourceFailureException.class, () -> ownershipService.addOwnedGame(event));
    }

    // getOwnedGames

    @Test
    void returnsTheGamesOwnedByAUser() {
        List<Game> owned = List.of(game(35, "Summit Climb", "Co-op climbing"));
        when(ownedGameRepository.findGamesByUserId(12L)).thenReturn(owned);

        assertEquals(owned, ownershipService.getOwnedGames(12L));
    }

    // getOwnedGame (used by the download)

    @Test
    void returnsTheGameWhenTheUserOwnsIt() {
        Game game = game(35, "Summit Climb", "Co-op climbing");
        when(ownedGameRepository.existsByUserIdAndGame_Id(12L, 35L)).thenReturn(true);
        when(gameRepository.findById(35L)).thenReturn(Optional.of(game));

        assertSame(game, ownershipService.getOwnedGame(12L, 35L));
    }

    @Test
    void refusesWith403WhenTheUserDoesNotOwnTheGame() {
        when(ownedGameRepository.existsByUserIdAndGame_Id(12L, 35L)).thenReturn(false);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> ownershipService.getOwnedGame(12L, 35L));

        assertEquals(403, e.getStatusCode().value());
        verifyNoInteractions(gameRepository);
    }

    @Test
    void answers404WhenTheOwnedGameNoLongerExists() {
        when(ownedGameRepository.existsByUserIdAndGame_Id(12L, 35L)).thenReturn(true);
        when(gameRepository.findById(35L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> ownershipService.getOwnedGame(12L, 35L));

        assertEquals(404, e.getStatusCode().value());
    }
}
