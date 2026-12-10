package de.rwth.matchday.match.adapter.out.persistence.mysql;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "individual_matches")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class IndividualMatchJpaEntity {
    @Id
    private UUID id;
    @Column
    private short slot;
    @Column
    private String type;

    @ElementCollection
    @CollectionTable(name = "individual_match_own_players")
    @Column(name = "own_players")
    private List<UUID> ownPlayers;

    @ElementCollection
    @CollectionTable(name = "individual_match_opponent_players")
    @Column(name = "opponent_players")
    private List<String> opponentPlayers;

    // the order of the sets decides when the game was won (three winning sets)
    @ElementCollection
    @CollectionTable(name = "individual_match_set_scores")
    @Column(name = "set_scores")
    @OrderColumn
    private List<String> setScores;
}
