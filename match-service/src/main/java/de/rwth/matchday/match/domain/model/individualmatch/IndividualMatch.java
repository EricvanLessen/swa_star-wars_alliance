package de.rwth.matchday.match.domain.model.individualmatch;

import de.rwth.matchday.match.domain.model.exception.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
@Getter
public class IndividualMatch {
    // WO A 2.2: in team matches a game is won with three winning sets (best of five)
    private static final int WINNING_SETS = 3;
    private static final int MAX_SETS = 2 * WINNING_SETS - 1;

    private final IndividualMatchId id;
    private short slot;
    private final MatchType type;
    private List<Player> ownPlayers;
    private List<OpponentPlayer> opponentPlayers;
    private List<SetScore> setScores;
    //create an empty Match
    public IndividualMatch( MatchType type) {
        this.slot = -1;
        this.id = new IndividualMatchId();
        this.type = type;
        ownPlayers = new ArrayList<>();
        opponentPlayers = new ArrayList<>();
        setScores = new ArrayList<>();
    }
    //used for creating a placeholder for a later Match... is used to create the draft for a Match before real results are entered
    public IndividualMatch( MatchType type,  List<Player> ownPlayers) {
        this(type);
        this.ownPlayers.addAll(ownPlayers);
    }
    //reduce the information further... deduce the type of individual Match from player List
    public IndividualMatch(  List<Player> ownPlayers ) {
        this( MatchType.fromPlayerPerSide(ownPlayers.size()));
    }
   //Load from Database
    public IndividualMatch(IndividualMatchId individualMatchId, MatchType type, List<Player> ownPlayers, List<OpponentPlayer> opponentPlayers, short slot, List<SetScore> setScores) {
        this.id = individualMatchId;
        this.slot = slot;
        this.type = type;
        this.ownPlayers = ownPlayers;
        this.opponentPlayers = opponentPlayers;
        this.setScores = setScores;
    }
    //create new IndividualMatch with all Information (used for lets say entering Matchresults... everything should be present here)
    public IndividualMatch(MatchType type, List<Player> ownPlayers, List<OpponentPlayer> opponentPlayers, List<SetScore> setScores) {
        this(type);
        setOwnPlayers(ownPlayers);
        SetOpponentPlayers(opponentPlayers);
        setFinalScores(setScores);
        this.setScores = setScores;
    }
    public void addScore(SetScore score){
        if(setScores.size() >= MAX_SETS){
            throw new TooManyScoresException(MAX_SETS);
        }
        if(isValidFinishedMatch()){
            throw new MatchIsAlreadyDecidedException();
        }
        setScores.add(score);
    }
    public void setFinalScores(List<SetScore> scores){
        if(scores.size() < WINNING_SETS){
            throw new TooFewScoresException(WINNING_SETS, scores.size());
        }
        if(scores.size() > MAX_SETS){
            throw new TooManyScoresException(MAX_SETS);
        }
        int decidedAfter = setsUntilDecided(scores);
        if(decidedAfter == 0){
            throw new MatchIsNotFinishedException();
        }
        if(decidedAfter < scores.size()){
            throw new MatchIsAlreadyDecidedException();
        }
        this.setScores = scores;
    }
    public void setOwnPlayers(List<Player> ownPlayers){
        checkNewPlayerList(ownPlayers);
        this.ownPlayers = ownPlayers;
    }
    public void SetOpponentPlayers(List<OpponentPlayer> opponentPlayers){
        checkNewPlayerList(opponentPlayers);
        this.opponentPlayers = opponentPlayers;
    }
    public void addPlayer(Player player) {
        addToPlayerList(player, ownPlayers);
    }
    public void addOpponentPlayer(OpponentPlayer opponentPlayer){
        addToPlayerList(opponentPlayer, opponentPlayers);
    }
    public void changeSlot(short slot){
        this.slot = slot;
    }
    //Helper Functions (add Opponent and add OwnPlayers too similar)
    private <T> void addToPlayerList(T player, List<T> listOfPlayers){
        Objects.requireNonNull(player,  "Must be a valid player not null");
        if ( listOfPlayers.size() >= type.playersPerSide()) {
            throw new TooManyPlayersException(type);
        }
        if (!listOfPlayers.isEmpty() && listOfPlayers.getFirst().equals(player)) {
            throw new DuplicatePlayerException(player);
        }
        listOfPlayers.add(player);
    }
    private <T> void checkNewPlayerList(List<T> players){
        Objects.requireNonNull(players,  " list of players for a match must not be null");
        if (players.size() != type.playersPerSide()) {
            throw new InvalidPlayerListSizeException( type, players.size());
        }
        if(type == MatchType.DOUBLE && players.getFirst().equals(players.get(1))){
            throw new DuplicatePlayerException(players.getFirst());
        }
    }
    public boolean isValidFinishedMatch(){
        int decidedAfter = setsUntilDecided(setScores);
        return decidedAfter > 0 && decidedAfter == setScores.size();
    }
    // number of sets after which one side had three winning sets, 0 if no side has won yet
    private static int setsUntilDecided(List<SetScore> scores){
        int wins = 0;
        int losses = 0;
        for(int i = 0; i < scores.size(); i++){
            if(scores.get(i).didOurTeamWin()){
                wins++;
            }else{
                losses++;
            }
            if(wins == WINNING_SETS || losses == WINNING_SETS){
                return i + 1;
            }
        }
        return 0;
    }
    public boolean didOurTeamWin()  {
        if(!isValidFinishedMatch()){
            throw new MatchIsNotFinishedException();
        }
        int wins = 0;
        int losses = 0;
        for(SetScore score : setScores){
            if(score.didOurTeamWin()){
                wins++;
            }else{
                losses++;
            }
        }
        return  wins > losses;
    }

}
