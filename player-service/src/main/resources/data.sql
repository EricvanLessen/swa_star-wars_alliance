-- ============================================================
-- 1. Teams (10 unique teams from league-schedule-2026-27.csv)
-- ============================================================
INSERT IGNORE INTO teams (id, active, match_format, name) VALUES
(UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), b'1', 'SIX_PLAYER', 'Alemannia Aachen IV'),
(UUID_TO_BIN('11365a1c-e733-5f1b-aca3-22904d31fc62'), b'1', 'SIX_PLAYER', 'Burtscheider TV III'),
(UUID_TO_BIN('4216c869-91d4-5763-b47b-e1945623136c'), b'1', 'SIX_PLAYER', 'DJK Laurensberg'),
(UUID_TO_BIN('2bc51a22-1f97-5e44-9b8c-abd89ed7b6e2'), b'1', 'SIX_PLAYER', 'Eintracht Aachen II'),
(UUID_TO_BIN('61d456f0-71a1-5e79-93dc-10f9bfa9164a'), b'1', 'SIX_PLAYER', 'FC Imgenbroich'),
(UUID_TO_BIN('5f7b531d-c7cb-513a-9b37-8c5972bcde81'), b'1', 'SIX_PLAYER', 'SV Breinig'),
(UUID_TO_BIN('5bccaf9b-e608-5c98-ae54-4e03d1d2368f'), b'1', 'SIX_PLAYER', 'SV SF Aachen-Hörn'),
(UUID_TO_BIN('75389f87-0eeb-50ad-bbe5-63c583e71b1e'), b'1', 'SIX_PLAYER', 'TSV Kesternich'),
(UUID_TO_BIN('daf6a993-21fb-5516-9e13-0a1ac29a2e1c'), b'1', 'SIX_PLAYER', 'TTC Justiz Aachen'),
(UUID_TO_BIN('b30f45f0-41a5-5e27-be34-71d6681cea53'), b'1', 'SIX_PLAYER', 'TV Höfen');

-- ============================================================
-- 2. Players (all 10 assigned to Alemannia Aachen IV)
-- ============================================================
INSERT IGNORE INTO players (id, active, active_team_id, name) VALUES
(UUID_TO_BIN('fe632de4-b5f0-5261-8a30-424ade7f969c'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Murat Sarier'),
(UUID_TO_BIN('be06b7a8-fae8-5b96-bd56-9b38b1171770'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Ivan Shishkin'),
(UUID_TO_BIN('23a96d67-a9d0-53ca-b126-72d456946f63'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Eric van Lessen'),
(UUID_TO_BIN('df2a32c8-6c47-5284-b928-43c930199056'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Lennard Helbig'),
(UUID_TO_BIN('0e414830-c2a6-5127-ba53-acbda51acca1'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Ronny Seiger'),
(UUID_TO_BIN('85820bd4-17f5-5708-ab86-322accd0e540'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Tobias Arens'),
(UUID_TO_BIN('88c5db8c-b75f-5c50-b801-42eefa428f1f'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Mark Richards'),
(UUID_TO_BIN('99c48b41-827c-5c86-abc5-7ff80310ff2f'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Neal Ford'),
(UUID_TO_BIN('bad56b55-f83c-58d2-aa56-4fbfd2ddb96c'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Manfred Nagl'),
(UUID_TO_BIN('4f9899c7-9f55-5207-a09c-7eff70648246'), b'1', UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), 'Ulrich Rüdiger');

-- ============================================================
-- 3. Team Members Join Table (Alemannia Aachen IV -> 10 players)
-- ============================================================
DELETE FROM members WHERE team_jpa_entity_id = UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3');

INSERT INTO members (team_jpa_entity_id, members) VALUES
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('fe632de4-b5f0-5261-8a30-424ade7f969c')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('be06b7a8-fae8-5b96-bd56-9b38b1171770')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('23a96d67-a9d0-53ca-b126-72d456946f63')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('df2a32c8-6c47-5284-b928-43c930199056')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('0e414830-c2a6-5127-ba53-acbda51acca1')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('85820bd4-17f5-5708-ab86-322accd0e540')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('88c5db8c-b75f-5c50-b801-42eefa428f1f')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('99c48b41-827c-5c86-abc5-7ff80310ff2f')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('bad56b55-f83c-58d2-aa56-4fbfd2ddb96c')),
                                                      (UUID_TO_BIN('7def1d6c-c1ba-5055-8ff2-77b3238924d3'), UUID_TO_BIN('4f9899c7-9f55-5207-a09c-7eff70648246'));