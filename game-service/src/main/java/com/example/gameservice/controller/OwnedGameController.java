package com.example.gameservice.controller;

import com.example.gameservice.model.Game;
import com.example.gameservice.service.OwnershipService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
public class OwnedGameController {

    private final OwnershipService ownershipService;

    public OwnedGameController(OwnershipService ownershipService) {
        this.ownershipService = ownershipService;
    }

    @GetMapping("/ownedgames")
    public List<Game> getOwnedGames(@RequestParam Long userId) {
        return ownershipService.getOwnedGames(userId);
    }

    @GetMapping("/download")
    public ResponseEntity<String> download(@RequestParam Long userId, @RequestParam Long gameId) {
        Game game = ownershipService.getOwnedGame(userId, gameId);
        String content = "Thank you for buying " + game.getTitle() + "!\n\n"
                + game.getDescription() + "\n\n"
                + "(This text file stands in for the real game.)\n";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(game.getTitle() + ".txt").build().toString())
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(content);
    }
}
