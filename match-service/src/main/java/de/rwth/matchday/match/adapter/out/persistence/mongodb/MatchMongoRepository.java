package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;


public interface MatchMongoRepository extends MongoRepository<MatchDocument, UUID> {

}
