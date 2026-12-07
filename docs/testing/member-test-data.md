# Member Test Data Documentation

This file should serve as an overview of the member test dataset instead of having to crawl through the Liquibase
changelogs or reading the DB tables.

## Members

5 Members exist in the test data:

| ID                                   | Name                    | Email                    | Role    | Notes                                         |
|--------------------------------------|-------------------------|--------------------------|---------|-----------------------------------------------|
| 11111111-1111-1111-1111-111111111111 | John Doe                | john.basic@example.com   | MEMBER  |                                               |
| 22222222-2222-2222-2222-222222222222 | John Doe                | john.doe@example.com     | ADMIN   | birth_date: 1990-05-15, join_date: 2020-01-01 |
| 33333333-3333-3333-3333-333333333333 | Guardian Member         | guardian@example.com     | TRAINER | Acts as guardian for member 22222222          |
| 44444444-4444-4444-4444-444444444444 | Patch Target            | patch.target@example.com | NONE    | Isolated member for testing purposes          |
| 55555555-5555-5555-5555-555555555555 | Alex Trainer            | trainer@example.com      | TRAINER | Trainer member leading Trainer Group          |
| 66666666-6666-6666-6666-666666666666 | Hans-Peter MemberHyphen | memberHyphen@example.com  | MEMBER  | Member with hyphen in name                    |

### Member Details

#### Member 11111111 (Basic Member)

- **Birth Date**: 2020-07-22

#### Member 22222222 (Full Profile)

- **Birth Date**: 1990-05-15
- **Join Date**: 2020-01-01
- **AHV**: 756.9217.0769.85
- **Phone**: +41 79 123 45 67
- **Gender**: MALE
- **Guardian**: 33333333-3333-3333-3333-333333333333 (Guardian Member)
- **Address**:
    - Street: Teststrasse 1
    - City: Zürich
    - Postcode: 8000
    - Country: CHE

#### Member 33333333 (Guardian)

- **Birth Date**: 1983-01-03

## Test Groups

All test groups start with the prefix `5000000x` and have the following structure:

| UUID                                 | Name               | Short name | Members                      | Leader   |
|--------------------------------------|--------------------|------------|------------------------------|----------|
| 50000001-0000-0000-0000-000000000001 | Test Group         | TST        | 22222222, 11111111           | 22222222 |
| 50000002-0000-0000-0000-000000000002 | Event Test Group   | ETG        | 11111111, 22222222           | 22222222 |
| 50000003-0000-0000-0000-000000000003 | Event Test Group 2 | ETG2       | 22222222, 33333333           | 22222222 |
| 50000004-0000-0000-0000-000000000004 | Trainer Group      | TRG        | 55555555, 11111111, 44444444 | 55555555 |
| 50000005-0000-0000-0000-000000000005 | Trainer Group 2    | TRG2       | 33333333, 55555555           | 33333333 |

Edited: 16 May 2026

