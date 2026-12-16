package com.example.gameservice.service;

import com.example.gameservice.event.PaymentCompletedEvent;
import com.example.gameservice.exception.UnprocessableEventException;
import com.example.gameservice.model.Game;
import com.example.gameservice.model.OwnedGame;
import com.example.gameservice.repository.GameRepository;
import com.example.gameservice.repository.OwnedGameRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class OwnershipService {

    private static final Logger log = LoggerFactory.getLogger(OwnershipService.class);

    private final GameRepository gameRepository;
    private final OwnedGameRepository ownedGameRepository;

    public OwnershipService(GameRepository gameRepository, OwnedGameRepository ownedGameRepository) {
        this.gameRepository = gameRepository;
        this.ownedGameRepository = ownedGameRepository;
    }

    public void addOwnedGame(PaymentCompletedEvent event) {
        if (event.purchaseId() == null || event.userId() == null || event.gameId() == null
                || event.timestamp() == null) {
            throw new UnprocessableEventException("Event with missing fields: " + event);
        }

        Optional<Game> game = gameRepository.findById(event.gameId());
        if (game.isEmpty()) {
            throw new UnprocessableEventException(
                    "Purchase " + event.purchaseId() + ": game " + event.gameId() + " does not exist");
        }

        try {
            ownedGameRepository.save(new OwnedGame(
                    event.userId(), game.get(), event.purchaseId(), Instant.ofEpochSecond(event.timestamp())));
            log.info("User {} now owns game {} (purchase {})", event.userId(), event.gameId(), event.purchaseId());
        } catch (DataIntegrityViolationException e) {
            log.info("User {} already owns game {}, ignoring purchase {}", event.userId(), event.gameId(), event.purchaseId());
        }
    }

    public List<Game> getOwnedGames(Long userId) {
        return ownedGameRepository.findGamesByUserId(userId);
    }

    public Game getOwnedGame(Long userId, Long gameId) {
        if (!ownedGameRepository.existsByUserIdAndGame_Id(userId, gameId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this game");
        }
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found"));
    }
}
