# swa-26-2-starwarsalliance

the best SWA Project ever

## Team Members

| Name           | Student ID | 
|----------------|------------|
| Murat Sarier   |            |
| Lennard Helbig | 422227     |
| Luna  Dremmen  | 412182     |
| Ivan Shishkin  |            | 
| Erik           |            |

## Table of Content

| Topic          | Directory                          |
|----------------|------------------------------------|
| Documentation  | [docs/](docs/)                     |
| Match-Service  | [match-service/](match-service/)   |
| Player-Service | [player-service/](player-service/) |

## Tests

Each service has unit tests and HTTP integration tests. The match service
integration tests use a local HTTP stub for the player service; they do not
test the two real services together.

With Java 21 and Maven installed, run:

```bash
mvn -f player-service/pom.xml test
mvn -f match-service/pom.xml test
```

Alternatively, run both suites from the repository root using Docker:

```bash
docker run --rm --user "$(id -u):$(id -g)" -e MAVEN_CONFIG=/tmp/.m2 \
  -v "$PWD:/workspace" -w /workspace maven:3.9.9-eclipse-temurin-21 \
  sh -c 'mvn -B -Duser.home=/tmp -f player-service/pom.xml test && mvn -B -Duser.home=/tmp -f match-service/pom.xml test'
```

The existing Docker Compose image builds skip tests; run the commands above
separately. The real services currently have an incompatible eligibility
interface: the match service requests `/players/eligible?matchId=<number>`,
while the player service exposes `/players/eligible/{uuid}` and returns UUID
player IDs. Consequently, requesting a lineup against the real player service
currently returns HTTP 502. The stub-based integration tests do not establish
that this cross-service workflow works.

## AI Usage Disclaimer

Parts of this project were created with the assistance of AI-based tools.

Ai was used for the following purposes:

- Review and verification: checking our reasoning, spotting inconsistencies and questioning design decisions we had
  already made.
- Minor editing tasks: checking spelling and doing grammar correction, refactoring structure of documentation for better
  readability
- Coding assistance: debugging support, suggesting boilerplate, explaining library behavior.

If there was any further or more intense usage of AI such as generating entire code sections or functionalities,
exceeding simple assistance,
we will flag this usage in the documentation.

We will not claim AI content as our own authentic work contribution!

## Group Composition Disclaimer

At the start of exercise 3, this group was merged with group 13 (Luna and Lennard), resulting in an increased group size.
Due to that these new members were not involved in the initial work or earlier development phase. 
Not all group members therefore contributed to the early work in this repository equally.