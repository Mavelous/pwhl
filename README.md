# PWHL Data Scraper

This project imports completed game summaries from the [PWHL's official stats feed](https://lscluster.hockeytech.com),
stores each game's player statistics in Postgres, and generates Wikipedia table text from the stored data.
I use this to update the team season pages
(e.g., [2025–26 PWHL Minnesota season](https://en.wikipedia.org/wiki/2025–26_Minnesota_Frost_season)).

## Prerequisites

This software uses a Postgres database (currently `postgresql@19` installed via Homebrew).  The `pwhl` database should be created (`createdb pwhl`).  Once the database is created, Flyway scripts should create the entire data structure required.

## Usage

This software is developed on a Mac.

Flyway creates or updates the database schema automatically. Import completed game summaries by game
ID; importing the same game again replaces its stored summary and player lines:

```bash
./gradlew run --args="ingest 364"
./gradlew run --args="ingest 364 365 366"
```

Import games 1 through 364 in one run. Game IDs that fail to import are written
one per line to `missing-game-summaries.txt` while processing continues:

```bash
./bin/ingest-all
```

By default, the program prints stored skater and goalie stats for all teams in the current season.
It also generates a milestone table from imported game events and career statistics. Milestones
include games played, goals, hat-tricks, assists, penalties, game-winning and overtime goals for skaters, and
games, wins, shutouts, losses, overtime/shootout losses, goals and assists for goalies.
Career milestones depend on the database containing the player's prior PWHL game summaries;
migration V7 backfills event counts from summaries already stored.
Pass `wiki` explicitly to choose a season ID (from `Season.kt`):

```bash
./gradlew run --args="wiki 10"
./gradlew run --args="wiki 10 SEA SAN"
```

Print league-wide scoring leaders, goaltending leaders, and attendance for a season:

```bash
./bin/stats
./bin/stats 8
```

Scoring leaders show the top 10 scoring ranks, including ties; goaltending leaders show the top
five by goals-against average, including ties.
Attendance is calculated from the home-game attendance field in imported game summaries.
Games without a reported attendance are omitted from the attendance table.

Print only the current season's milestones for one or more teams with `bin/milestones`:

```bash
./bin/milestones MIN
./bin/milestones MIN TOR
```

If you want to run it for a specific team, you can pass the team "short code" as a command line argument.
For example, to print the current season's stored data for the Minnesota Frost, run:

```bash
./gradlew run --args="MIN"
```

Multiple teams can also be requested:

```bash
./gradlew run --args="MIN TOR"
```

### Thanks

I would also like to publicly acknowledge my friend, [GeePaw Hill](https://www.geepawhill.org/),
for his help in working through some issues with building this software.  For years, he has pushed
me to continue my learning of Kotlin.  More specifically to this project, he has been a knowledgeable
sounding board when I have run into issues with the _very_ inconsistent data returned by the
PWHL official stats website.
