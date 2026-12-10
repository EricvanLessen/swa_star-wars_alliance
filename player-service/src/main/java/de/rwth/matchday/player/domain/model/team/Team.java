package de.rwth.matchday.player.domain.model.team;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

/**
 * Aggregate/Entity representing a Team
 */
@Getter
public class Team {
     private final TeamId id;
     private TeamName name;
     private MatchFormat matchFormat;
     private final Set<PlayerId> members;
     private Boolean active;
     public Team(TeamId Id, TeamName name, MatchFormat matchFormat, Set<PlayerId> members, boolean active) {
         this.id = Id;
         this.name = name;
         this.matchFormat = matchFormat;
         this.members = members;
         this.active = active;
     }
     public Team(TeamName name, MatchFormat matchFormat, boolean active) {
         this.id = new TeamId();
         this.name = name;
         this.matchFormat = matchFormat;
         this.members = new HashSet<>();
         this.active = active;
     }
     public void changeMatchFormat(MatchFormat matchFormat) { this.matchFormat = matchFormat; }
     public boolean hasMembers() {
         return !this.members.isEmpty();
     }
     public void changeTeamName(TeamName newName){
         this.name = newName;
     }
     public void addMember(PlayerId playerId){
         this.members.add(playerId);
     }
     public void removeMember(PlayerId playerId){
         this.members.remove(playerId);
     }
     public boolean isMember(PlayerId playerId){
         return this.members.contains(playerId);
     }
     public void toggleActive(){
         this.active = !active;
     }
     public Boolean isActive(){
         return this.active;
     }
}
