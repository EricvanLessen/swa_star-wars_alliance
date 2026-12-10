package de.rwth.matchday.player.adapter.out.persistence.mysql.team;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.MatchFormat;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.domain.model.team.TeamName;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "teams")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeamJpaEntity {
    @Id
    private UUID id;
    @Column
    private String name;
    @Column
    private String matchFormat;
    @ElementCollection
    @CollectionTable(name = "members")
    private Set<UUID> members;
    @Column
    private boolean active;
}
