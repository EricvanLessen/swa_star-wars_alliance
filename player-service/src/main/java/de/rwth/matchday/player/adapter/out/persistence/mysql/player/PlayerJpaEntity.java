package de.rwth.matchday.player.adapter.out.persistence.mysql.player;


import de.rwth.matchday.player.domain.model.player.PlayerName;
import de.rwth.matchday.player.domain.model.team.TeamId;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;
@Entity
@Table(name = "players")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PlayerJpaEntity {
    @Id
    private UUID id;
    @Column
    private String name;
    @Column(name="ACTIVE_TEAM_ID")
    private UUID activeTeamId;
    @Column
    private boolean active;
}
