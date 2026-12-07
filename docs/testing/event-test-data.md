# Event Test Data Documentation

This file should serve as an overview of the event test dataset instead of having to crawl through the Liquibase
changelogs or reading the DB tables.

## Members in Event Tests

5 Members exist in the test data:

| ID                                   | Name            | Role    |
|--------------------------------------|-----------------|---------|
| 11111111-1111-1111-1111-111111111111 | John Doe        | MEMBER  |
| 22222222-2222-2222-2222-222222222222 | John Doe        | ADMIN   |
| 33333333-3333-3333-3333-333333333333 | Guardian Member | TRAINER |
| 44444444-4444-4444-4444-444444444444 | Patch Target    | NONE    |
| 55555555-5555-5555-5555-555555555555 | Alex Trainer    | TRAINER |

## Event Test Groups

For Event Testing we use 2 Groups:

| UUID                                 | Name               | Members                     |
|--------------------------------------|--------------------|-----------------------------|
| 50000002-0000-0000-0000-000000000002 | Event Test Group   | 11111111, 22222222 (leader) |
| 50000003-0000-0000-0000-000000000003 | Event Test Group 2 | 22222222 (leader), 33333333 |
| 50000006-0000-0000-0000-000000000006 | Event Test Group 3 | 22222222 (leader)           |

Groups and Members are defined in `member-controller-seed.yaml`

## Events

All Event UUIDs are formatted like: `eXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX`. Events are defined in
`event-controller-seed.yaml`.

| ID                                   | Name                       | Organiser | Type        | Location Name        | Invited Group(s)                     | Notes                                                   |
|--------------------------------------|----------------------------|-----------|-------------|----------------------|--------------------------------------|---------------------------------------------------------|
| e1111111-1111-1111-1111-111111111111 | Training Tuesday           | 33333333  | TRAINING    | Sporthalle Mitte     | Event Test Group                     |                                                         |
| e2222222-2222-2222-2222-222222222222 | Board Meeting              | 22222222  | MEETING     | Club House           | Event Test Group                     |                                                         |
| e3333333-3333-3333-3333-333333333333 | Summer Party               | 33333333  | SOCIAL      | Seebad               | Event Test Group                     |                                                         |
| e4444444-4444-4444-4444-444444444444 | Extra Training             | 33333333  | TRAINING    | Outdoor Field        | Event Test Group                     |                                                         |
| e5555555-5555-5555-5555-555555555555 | Morning Run                | 33333333  | TRAINING    | Üetliberg            | Event Test Group 2                   | Special char in Location                                |
| e6666666-6666-6666-6666-666666666666 | Photography Workshop       | 33333333  | OTHER       | Studio 2             | Event Test Group 2                   |                                                         |
| e7777777-7777-7777-7777-777777777777 | Yoga Evening               | 33333333  | SOCIAL      | Yoga Room            | Event Test Group 3                   | only event where test group 3 is invited                |
| e8888888-8888-8888-8888-888888888888 | Climbing Night             | 33333333  | TRAINING    | MINIMUM Flüela       | Event Test Group 2                   | Caps name, special char location                        |
| e9999999-9999-9999-9999-999999999999 | Kids Training              | 33333333  | TRAINING    | Youth & Sport Centre | Event Test Group, Event Test Group 2 | Special char in location, multiple groups               |
| eAAAAAAA-AAAA-AAAA-AAAA-AAAAAAAAAAAA | Curling World Championship | 33333333  | COMPETITION | SwissLife-Arena      | Event Test Group 2                   | Special char in location, member 11111 directly invited |
| eBBBBBBB-BBBB-BBBB-BBBB-BBBBBBBBBBBB | Past Event                 | 33333333  | COMPETITION | Oldtown              | Event Test Group 2                   | start time: 2015-01-01 09:00, end time 2015-01-01 15:00 |

Edited: 29 May 2026
