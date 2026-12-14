package com.example.gameservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "owned_games", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "game_id"}))
public class OwnedGame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // plain value: the users table belongs to user-service
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Column(name = "purchase_id", nullable = false, unique = true)
    private String purchaseId;

    @Column(name = "purchased_at", nullable = false)
    private Instant purchasedAt;

    protected OwnedGame() {
    }

    public OwnedGame(Long userId, Game game, String purchaseId, Instant purchasedAt) {
        this.userId = userId;
        this.game = game;
        this.purchaseId = purchaseId;
        this.purchasedAt = purchasedAt;
    }

    public Long getUserId() {
        return userId;
    }

    public Game getGame() {
        return game;
    }

    public String getPurchaseId() {
        return purchaseId;
    }

    public Instant getPurchasedAt() {
        return purchasedAt;
    }
}
