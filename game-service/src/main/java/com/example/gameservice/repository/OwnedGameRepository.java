package com.example.gameservice.repository;

import com.example.gameservice.model.Game;
import com.example.gameservice.model.OwnedGame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OwnedGameRepository extends JpaRepository<OwnedGame, Long> {

    boolean existsByUserIdAndGame_Id(Long userId, Long gameId);

    @Query("select o.game from OwnedGame o where o.userId = :userId order by o.id")
    List<Game> findGamesByUserId(@Param("userId") Long userId);
}
