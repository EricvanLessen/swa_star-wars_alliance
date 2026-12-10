package de.rwth.matchday.player.adapter.in.web;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.MatchFormat;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;
import de.rwth.matchday.player.domain.model.team.TeamName;
import de.rwth.matchday.player.port.in.*;
import de.rwth.matchday.player.port.out.LoadTeamPort;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/teams")
@RequiredArgsConstructor
/**
 * (incoming)Rest Adapter for  Team Service
 */
public class TeamController {

    private final UpdateTeamUseCase updateTeamUseCase;
    private final CreateTeamUseCase createTeamUseCase;
    private final DeleteTeamUseCase deleteTeamUseCase;
    private final AddTeamMemberUseCase addTeamMemberUseCase;
    private final UpdateTeamMembersUseCase updateTeamMembersUseCase;
    private final RemoveTeamMemberUseCase removeTeamMemberUseCase;
    // Avoid routing simple queries through the application service.
    private final LoadTeamPort loadTeamPort;

    @GetMapping
    public List<TeamResponse> list() {
        return loadTeamPort.loadTeams().values().stream().map(TeamResponse::from).toList();
    }

    @PostMapping
    public TeamResponse create(@RequestBody CreateTeamRequest request) {
        Team p = new Team(new TeamName(request.name()), MatchFormat.valueOf(request.matchFormat()), true);
        createTeamUseCase.create(p);
        return TeamResponse.from(p);
    }

    @PutMapping("/{teamId}/add/{memberId}")
    public TeamResponse add(@PathVariable("teamId") TeamId id, @PathVariable PlayerId memberId) {
        AddTeamMemberUseCase.AddTeamMemberCommand cmd = new AddTeamMemberUseCase.AddTeamMemberCommand(id, memberId);
        return TeamResponse.from(addTeamMemberUseCase.addTeamMember(cmd));
    }

    @DeleteMapping("/{teamId}/remove/{memberId}")
    public TeamResponse remove(@PathVariable("teamId") TeamId id, @PathVariable PlayerId memberId) {
        RemoveTeamMemberUseCase.RemoveTeamMemberCommand cmd = new RemoveTeamMemberUseCase.RemoveTeamMemberCommand(id, memberId);
        return TeamResponse.from(removeTeamMemberUseCase.removeTeamMember(cmd));
    }

    @PutMapping("/{id}")
    public TeamResponse update(@PathVariable TeamId id, @Valid @RequestBody UpdateTeamRequest request) {
        UpdateTeamUseCase.UpdateTeamCommand updateTeamCommand = new UpdateTeamUseCase.UpdateTeamCommand(id, request.name(),request.matchFormat(), request.members());
        Team p = updateTeamUseCase.update(updateTeamCommand);
        return TeamResponse.from(p);
    }
    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable TeamId id) {
        return TeamResponse.from(loadTeamPort.loadTeam(id));
    }
    @PutMapping("/members/{id}")
    public TeamResponse update(@PathVariable TeamId id, @Valid @RequestBody TeamMembersRequest request) {
        UpdateTeamMembersUseCase.UpdateTeamMembersCommand updateTeamMembersCommand = new UpdateTeamMembersUseCase.UpdateTeamMembersCommand(id,request.members());
        Team p = updateTeamMembersUseCase.updateTeamMembers(updateTeamMembersCommand);
        return TeamResponse.from(p);
    }
    @DeleteMapping("/{id}")
    public TeamResponse delete(@PathVariable TeamId id) {
        Team p = deleteTeamUseCase.deleteTeam(id);
        return TeamResponse.from(p);
    }

    public record CreateTeamRequest(
            @NotBlank String name, @NotNull @Pattern(regexp = "FOUR_PLAYER|SIX_PLAYER",  message="{match.error.wrongformat}") String matchFormat,@NotNull Boolean active, List<PlayerId> members) {
    }
    public record UpdateTeamRequest(
            String name, @Pattern(regexp = "FOUR_PLAYER|SIX_PLAYER", message="{match.error.wrongformat}") String matchFormat, List<PlayerId> members) {
    }
    public record TeamMembersRequest(List<PlayerId> members) {
    }

    public record TeamResponse(UUID id, String name, String matchFormat, List<PlayerId> members) {
        public static TeamResponse from(Team team) {
            return new TeamResponse(team.getId().teamId(), team.getName().name(), team.getMatchFormat().toString(), team.getMembers().stream().toList());
        }
    }
}
