package com.example.gameservice.service;

import com.example.gameservice.model.Game;
import com.example.gameservice.repository.GameRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static com.example.gameservice.TestGames.game;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;

    @InjectMocks
    private GameService gameService;

    @Test
    void returnsAllGamesOrderedById() {
        List<Game> games = List.of(game(1, "Star Harvest", "Farming"), game(2, "Dungeon Drift", "Roguelike"));
        when(gameRepository.findAll(Sort.by("id"))).thenReturn(games);

        assertEquals(games, gameService.getAllGames());
    }
}
