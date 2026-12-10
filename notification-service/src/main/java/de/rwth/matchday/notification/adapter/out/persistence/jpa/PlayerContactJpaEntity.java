package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import de.rwth.matchday.notification.domain.ContactChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "player_contacts")
public class PlayerContactJpaEntity {

    @Id
    @Column(name = "player_id", nullable = false, columnDefinition = "BINARY(16)")
    private UUID playerId;

    @Column(name = "player_name", nullable = false)
    private String playerName;

    @Column(name = "email")
    private String email;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_channel", nullable = false)
    private ContactChannel preferredChannel;

    protected PlayerContactJpaEntity() {}

    public PlayerContactJpaEntity(
            UUID playerId,
            String playerName,
            String email,
            String phoneNumber,
            ContactChannel preferredChannel) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.preferredChannel = preferredChannel;
    }

    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public String getEmail() { return email; }
    public String getPhoneNumber() { return phoneNumber; }
    public ContactChannel getPreferredChannel() { return preferredChannel; }
}