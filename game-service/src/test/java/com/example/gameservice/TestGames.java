package com.example.gameservice;

import com.example.gameservice.model.Game;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

/** Builds Game objects for tests. Game has no public constructor or setters, because only the database creates games. */
public final class TestGames {

    private TestGames() {
    }

    public static Game game(long id, String title, String description) {
        try {
            Game game = BeanUtils.instantiateClass(Game.class.getDeclaredConstructor());
            ReflectionTestUtils.setField(game, "id", id);
            ReflectionTestUtils.setField(game, "title", title);
            ReflectionTestUtils.setField(game, "description", description);
            return game;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
}
