package com.example.gameservice.service;

import com.example.gameservice.model.Game;
import com.example.gameservice.repository.GameRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GameService {

    private final GameRepository gameRepository;

    public GameService(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    public List<Game> getAllGames() {
        return gameRepository.findAll(Sort.by("id"));
    }
}
