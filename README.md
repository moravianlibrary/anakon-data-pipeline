# Anakon Data Importer

A command-line tool for importing Marc21 (M21) records into ElasticSearch, built using the
[xbib/marc](https://github.com/xbib/marc) library. It downloads M21 exports from library servers
(Aleph, MZK, NKP, …), transforms them to JSON, and bulk-indexes them, supporting both daily
incremental updates and weekly full dataset synchronizations across multiple library profiles.

## Prerequisites

Before running the application, ensure you have the following installed:
- **Java** (JDK 17 or higher required)
- Gradle (optional — the provided `./gradlew` wrapper is used throughout)
- **ElasticSearch** (accessible locally or remotely based on your config)
- Docker & Docker Compose (optional, for running local ElasticSearch/Kibana)

## Local Environment Setup (Docker)

If you are developing locally and need an ElasticSearch and Kibana instance, start them with
Docker Compose:

```bash
docker-compose up -d
```

This starts ElasticSearch on `:9200` and Kibana on `:5601`, and an `es-init` container that creates
the `anakon_test` index from `index-settings.json`. Kibana lets you inspect the indexed records.

## Build

```bash
# Build the fat (runnable) jar → build/libs/anakon-data-pipeline-2.0.jar
./gradlew build

# Or run directly from source; --args holds the full command line
./gradlew run --args="--help"
```

## Configuration

The application uses two layers of configuration to stay flexible across environments and libraries.

### 1. ElasticSearch config (`config*.properties`)

Located in `src/main/resources/` (`config.properties`, `config-prod.properties`,
`config-test.properties`), these hold the ElasticSearch connection settings. Pass the desired file to
a command with `--config`. Keys:

```properties
es.host=localhost
es.port=9200
es.scheme=http
es.username=elastic
es.password=heslo
es.index=anakon_test
```

### 2. Library profiles (`profiles/*.prof`)

Because the importer handles many libraries, per-library options are decoupled into picocli
**argument files** under `profiles/`, split into two sets:

- `profiles/full/*.prof` — weekly **full** synchronizations
- `profiles/update/*.prof` — daily **incremental** updates

A profile is passed on the command line with the `@` prefix (e.g. `@profiles/update/mzk01.prof`); its
contents are expanded into the command's arguments. An example `profiles/update/mzk01.prof`:

```
--library mzk
--base MZK01

--url http://aleph.mzk.cz/export/anakon/export-akt-iso-{}.tar.gz
--file aktualizovane-z30-mzk01.iso
--delete-file deleted-mzk01.sys

--control-fields FMT,SYS
```

A `{}` placeholder in `--url` is replaced by the resolved date (see `--date` / `--format` below).

## Usage

Run the built jar (or substitute `./gradlew run --args="…"`):

```bash
java -jar build/libs/anakon-data-pipeline-2.0.jar [COMMAND] [OPTIONS]
```

### Command overview

```
Usage: anakon-data-importer [-hV] [COMMAND]
Tool for managing, splitting, and indexing Marc21 files.
Commands:
  download   Download from a server (downloads + unpacks an archive).
  split      Split an M21 file (XML or binary) into smaller chunks.
  process    Process an M21 file/dir (XML or binary) into ElasticSearch JSONL.
  index      Index a JSONL file/dir into ElasticSearch.
  delete     Delete records listed in an id file/dir from ElasticSearch.
  run        Run the full pipeline end-to-end.
    local    …from a local file.
    remote   …downloading from a remote server.
```

The single-stage commands (`download`, `split`, `process`, `index`, `delete`) are useful for
development and debugging one step at a time. For day-to-day imports use `run`, which chains the
whole pipeline: **download → unpack → split → process → index → delete**.

### `run` — the pipeline

`run` shares these options across its subcommands: `-l/--library`, `-b/--base`, `-f/--file`,
`--delete-file`, `-o/--output` (scratch/output dir), `-c/--config`, `-cf/--control-fields`,
`-r/--records` (records per split file, default `10000`). In practice most of these come from a
profile, so you supply only `--config` and `--output` on the command line.

```bash
# Full sync for MZK from Aleph, using the full profile
java -jar build/libs/anakon-data-pipeline-2.0.jar run remote aleph @profiles/full/mzk01.prof \
    --config src/main/resources/config-prod.properties --output ./data

# Daily incremental update (the update profile supplies the akt-* url and delete file)
java -jar build/libs/anakon-data-pipeline-2.0.jar run remote aleph @profiles/update/mzk01.prof \
    --config src/main/resources/config-prod.properties --output ./data --date yesterday

# Run the pipeline against a file already on disk (no download)
java -jar build/libs/anakon-data-pipeline-2.0.jar run local \
    --library mzk --base MZK01 --file ./data/mzk01all-z30.iso \
    --config src/main/resources/config.properties --output ./data
```

Subcommands:
- `run local` — process a `--file` already on disk.
- `run remote` — download a generic `--url`, unpack, then process. Add `--skip-download` to reuse an
  already-downloaded file.
- `run remote aleph` — download from an Aleph server (set-based export) via the Aleph client.

Date options for the remote runs:
`-d/--date` (aliases `--from`, `--days-ago`) accepts `today`, `yesterday`, `N` (days ago), a weekday
name, or `yyyy-MM-dd`. `-df/--format` controls how a relative date fills the `{}` url placeholder
(default `yyyyMMdd`).

### Single-stage commands

```bash
# Download + unpack an archive into a directory
... download --url <URL> --output ./data/download

# Split a large M21 file into chunks of N records
... split --input ./data/file.iso --output ./data/split --records 5000

# Map M21 → JSONL (ElasticSearch documents)
... process --library mzk --base MZK01 --input ./data/split --output ./data/processed \
    --control-fields FMT,SYS

# Bulk-index JSONL into ElasticSearch
... index --input ./data/processed --config src/main/resources/config.properties

# Delete records listed in an id file
... delete --input ./data/deleted-mzk01.sys --config src/main/resources/config.properties
```

`process`, `index`, and `delete` accept either a single file or a directory for `--input`.

## Automation (Cron Job)

To automate imports on a server, wrap the relevant `run` invocations in a script and schedule them
with cron — e.g. a full sync every Monday and an incremental update on the other days. Use absolute
paths to the jar, profiles, and config.

## Testing

```bash
./gradlew test                                # JUnit 5; the 'integration' tag is excluded
./gradlew test --tests '*RecordMapperTest'    # a single test class
```

Elasticsearch-backed tests (e.g. `IndexerTest`) use Testcontainers and are skipped automatically when
Docker is not available.
