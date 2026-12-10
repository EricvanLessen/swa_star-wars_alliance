package de.rwth.matchday.match.adapter.out.persistence.mysql;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.match.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "matches")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MatchJpaEntity {
    @Id
    private UUID id;
    @Column
    private String status;
    @Column(name = "OPPONENT_TEAM")
    private String opponentTeam;
    @Column
    private UUID team;
    @Column
    private String venue;

    // cascade: individual matches are only saved with their match; ordered, as Match.addAllMatches expects the doubles first
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name="MATCH_ID")
    @OrderBy("slot")
    private List<IndividualMatchJpaEntity> matches;

    @Column
    private String matchFormat;
    @Column
    private String matchResult;
}
