package de.rwth.matchday.player.domain.model.player;

import de.rwth.matchday.player.domain.model.team.TeamId;
import lombok.Getter;

/**
 * Aggregate/Entity representing a player
 */
@Getter
public class Player {
    private final PlayerId id;
    private PlayerName name;
    private TeamId activeTeamId;
    private Boolean active;

    public Player(PlayerId id, PlayerName name, TeamId activeTeamId, boolean active) {
        this.id = id;
        this.name = name;
        this.activeTeamId = activeTeamId;
        this.active = active;
    }

    public Player(PlayerName name, TeamId activeTeamId, boolean active) {
        this(new PlayerId(), name, activeTeamId, active);
    }
    public Player(PlayerName name, boolean active) {
        this(new PlayerId(), name, null, active);
    }
    public void changeName(PlayerName newName) {
        this.name = newName;
    }
    public void changeTeam(TeamId newTeamId) {
        this.activeTeamId = newTeamId;
    }
    public boolean isInTeam() {
        return activeTeamId != null && activeTeamId.teamId() != null;
    }
    public boolean isInActiveTeam(TeamId teamId) {
        return activeTeamId == teamId;
    }
    public void removeFromTeam(){
        this.activeTeamId = null;
    }
    public void toggleActive() {
        this.active = !this.active;
    }
    public Boolean isActive(){
        return this.active;
    }
}
