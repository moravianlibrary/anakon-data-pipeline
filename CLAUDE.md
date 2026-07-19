# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

A CLI tool that ingests Marc21 (M21) bibliographic records — from local files or remote
library servers (Aleph, MZK) — transforms them to JSON, and bulk-indexes them into Elasticsearch.
Built on the [xbib/marc](https://github.com/xbib/marc) library, picocli for the CLI, and Guice for DI.

The unit under `settings.gradle` is `anakon-data-pipeline`; `build.gradle` is at version `2.0`
(the jar is `build/libs/anakon-data-pipeline-2.0.jar`). Requires JDK 17+.

## Build & Run

```bash
./gradlew build                 # compile + build fat jar (build/libs/anakon-data-pipeline-2.0.jar)
./gradlew run --args="..."      # run from source; args is the full picocli command line
java -jar build/libs/anakon-data-pipeline-2.0.jar <command> ...   # run the built fat jar
```

Note: `run.sh` is a stale wrapper that sources `profiles/*.env` files and targets old subcommands
(`index local`, `download mzk`). The current entrypoint is `AnakonCli` with subcommands
`download`, `split`, `process`, `index`, `delete`, and `run`. The `profiles/` directory now holds
picocli `@argfile` files (`.prof`, not `.env`) — see "Profiles" below.

Local Elasticsearch + Kibana for development:
```bash
docker-compose up -d            # ES on :9200, Kibana on :5601; es-init PUTs index-settings.json to anakon_test
```

## Tests

```bash
./gradlew test                                    # runs JUnit 5; the 'integration' tag is excluded
./gradlew test --tests '*RecordMapperTest'        # single test class
./gradlew test --tests '*RecordMapperTest.methodName'
```

- The `test` task only runs when the invoked Gradle task name ends in `test` (see the `onlyIf` in
  `build.gradle`), and it excludes the `integration` tag.
- `IndexerTest` and other Elasticsearch tests use **Testcontainers** (`disabledWithoutDocker = true`) —
  they need Docker running and will silently skip otherwise.
- `ProcessCommandTest` uses **snapshot testing** (`java-snapshot-testing-junit5`); snapshots live in
  `src/test/java/.../process/__snapshots__/*.snap`. Update snapshots by deleting the relevant `.snap`
  entry and re-running.
- WireMock backs the download-command tests (mocks the remote library HTTP servers).

## Architecture

### Command layer (picocli)
`AnakonCli` is the root command; every subcommand is a picocli `@Command`. Guice instances are wired
into command objects via `GuiceCliFactory` (a `CommandLine.IFactory`): it asks the injector first and
falls back to picocli's default factory for classes Guice doesn't know. Injector is assembled in
`InjectorFactory` from `HttpModule`, `TimeModule`, `ParserModule`.

### The pipeline (`run` command)
`RunCommand` is the orchestrator that chains the individual stages end-to-end. Its subcommands choose
the *source*: `run local` (a file already on disk), `run remote` → `run remote aleph` (download from a
library server first). Both funnel into `RunCommand.runInDirectory` / `processAndIndex`, which run the
full stage sequence:

**download (remote only) → unpack → split → process → index → delete**

Stage services (injected, reusable outside `run` via their own commands):
- `Downloader` / `AlephDownloader` (`download/`) — fetch archives over HTTP.
- `ArchiveUnpackers` (`download/archive/`) — detect and unpack gzip/tar/zip.
- `Splitter` (`split/`) — split a large M21 file into chunks (default 10 000 records/file for `run`;
  parts are named `..._pN.m21`).
- `Processor` → `RecordProcessor` → `RecordMapper` (`process/`) — parse Marc → map to `Record` → write JSONL.
- `Indexer` (`index/`) — bulk-index JSONL into Elasticsearch.
- `Deleter` (`delete/`) — remove records listed in a delete file.

Files are streamed and deleted as each part completes (split file deleted after processing, processed
JSONL deleted after indexing) to bound disk usage. Record count per index/process part is reported as
an `ElasticDiff` (created / updated / noop / failed) and a `ProcessResult` (failed field mappings).

### Run isolation
Every `run` invocation gets a `runId` = the process PID. Scratch directories are namespaced
`outputPath/<subdir>/<base>-<runId>` via `RunCommand.scopedPath`, so overlapping runs for the same
base (e.g. a full sync and an incremental update) never collide. `RunCommand.mdcContext()` puts
`library`/`base`/`runId` into SLF4J MDC for the duration of the run so interleaved log lines are
attributable.

### Marc parsing
`MarcParsers` holds a `Set<MarcParser>` (bound in `ParserModule`) and picks the first that `supports`
a given file — `BinaryMarcParser` for ISO 2709 binary, `XmlMarcParser` for MarcXML. Records are
delivered one at a time through `InlineMarcRecordListener` (callback style), so files never load fully
into memory.

### Record → JSON mapping
`RecordMapper` (in `process/record/mapper/`) converts an xbib `MarcRecord` to the domain `Record`:
- **Document id**: `library:base:<001 value>`. When a record has no `001`, the id falls back to
  `library:base:pN:<murmur3 hash of sorted fields>` — the split-part number plus a content hash keep
  ids stable and unique.
- Fields are partitioned into **control** vs **data** fields. A field is treated as control if xbib
  reports it as control *or* its tag is in `additionalControlFields` (the `--control-fields` option,
  e.g. `FMT,SYS` for Aleph). `ControlFieldMapper` / `DataFieldMapper` do the per-field mapping and
  accumulate `Issues`.
- `failedFields` = total fields minus successfully mapped control + data fields; surfaced in logs.
- `JsonWriter` writes one JSON object per line (JSONL), one `.jsonl` file per source split file.

### Elasticsearch indexing
`ElasticsearchService` (in `common/elastic/`) wraps the Elastic Java client and is configured from a
`Properties` file (`es.host`, `es.port`, `es.scheme`, `es.username`, `es.password`, `es.index`, and
`es.batchSize`). Indexing is idempotent by design: documents carry a `_data_hash`, so re-indexing an
unchanged record is a noop and a changed record is an update (verified in `IndexerTest`). The index
mapping/settings live in `index-settings.json`.

## Profiles

`profiles/full/*.prof` and `profiles/update/*.prof` are picocli **argument files** (one library each,
`full` = weekly full sync, `update` = daily incremental). They contain the picocli flags for that
library and are passed with the `@` prefix, e.g.:

```bash
java -jar build/libs/anakon-data-pipeline-2.0.jar run remote aleph @profiles/full/mzk01.prof \
    --config src/main/resources/config.properties --output ./data
```

A `.prof` looks like:
```
--library mzk
--base MZK01
--url http://aleph.mzk.cz/export/anakon/export-v-iso-{}.tar.gz
--date sunday
--file mzk01all-z30.iso
--control-fields FMT,SYS
```
A `{}` placeholder in `--url` is replaced with the resolved date (`--format`, default `yyyyMMdd`);
`--date` accepts `today`, `yesterday`, `N` (days ago), a weekday name, or `yyyy-MM-dd`
(`FlexibleDateConverter`).

## Configuration

`src/main/resources/config-{prod,test}.properties` hold Elasticsearch connection settings; `--config`
selects which file a command uses. `logback.xml` configures logging (MDC-aware); the app rotates logs
into `logs/`.
