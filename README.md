# Anakon Data Importer

A command-line tool for importing Marc21 (M21) bibliographic records into ElasticSearch, built on the
[xbib/marc](https://github.com/xbib/marc) library. It downloads M21 exports from library servers,
transforms them to JSON, and bulk-indexes them, supporting both daily incremental updates and weekly
full synchronizations across multiple library profiles.

- **What the indexed documents look like, and how records are validated:** [docs/data-format.md](docs/data-format.md)

## Terms

- **MARC 21 (M21)** - the standard format for library catalogue records, published by the Library of
  Congress.
- **Control fields** - tags `001`–`009`, each holding one plain string. `001` is the record's control
  number.
- **Data fields** - tags `010` and up, each holding two **indicators** and any number of
  **subfields** keyed by a letter or number.
- **OAI-PMH** - a protocol for harvesting metadata records from a server in batches.

## Prerequisites

- **Java** - JDK 17 or higher (required)
- **ElasticSearch** - reachable locally or remotely, per the config file you pass
- Gradle - optional, the `./gradlew` wrapper is used throughout
- Docker & Docker Compose - optional, for a local ElasticSearch/Kibana

## Build

```bash
# Build the (runnable) jar → build/libs/anakon-data-pipeline-2.0.jar
./gradlew build
java -jar build/libs/anakon-data-pipeline-2.0.jar --help

# Or run directly from source; --args holds the full command line
./gradlew run --args="--help"
```

All examples below use the jar:

```bash
java -jar ./anakon-data-pipeline-2.0.jar [COMMAND] [OPTIONS]
```

## What ships in this repo

Everything you need to run the tool against a real export is committed:

| Path | What it is |
|------|------------|
| `profiles/full/*.prof`, `profiles/update/*.prof` | Ready-made argument files per library base - see [Library profiles](#library-profiles). |
| `index-settings.json` | The ElasticSearch index mapping and analyzers. The index must be created from this file before the first import. |
| `compose.yaml` | A local ElasticSearch 8.8 + Kibana, plus a one-shot container that creates the index for you. |
| `src/main/resources/config.properties` | Example ElasticSearch config, pointing at that local cluster. |

## Configuration - `--config`

The ElasticSearch config decides **where records go**.

Every command that talks to ElasticSearch takes `--config`, a path to a `.properties` file holding the
connection settings. `src/main/resources/config.properties` is the committed example (it points at a
local Docker cluster).

Copy it, adjust it for your environment, and point `--config` at the copy.

| Key            | Required | Default     | Example         | Meaning                                                         |
|----------------|----------|-------------|-----------------|-----------------------------------------------------------------|
| `es.host`      | no       | `localhost` | —               | Host name, without scheme or port                               |
| `es.port`      | no       | `9200`      | —               | Port                                                            |
| `es.scheme`    | no       | `http`      | —               | `http` or `https`                                               |
| `es.username`  | **yes**  | —           | `elastic`       | Basic-auth user - needs write rights on the index               |
| `es.password`  | **yes**  | —           | `CHANGE_ME`     | Basic-auth password                                             |
| `es.index`     | **yes**  | —           | `anakon_test`   | Target index - must already exist with proper setup (see below) |
| `es.batchSize` | no       | `5MB`       | `5MB`, `512KB`  | Max size of one bulk request                                    |

- `es.username`, `es.password` and `es.index` have no defaults.
  The remaining keys fall back to the defaults above. See [ElasticSearch](#elasticsearch) for how the
  index itself is set up.

## Options for `run`

Given on the command line, in a [library profile](#library-profiles), or split between the two.

### Mandatory for every `run`

| Option            | Meaning                                                                                                                    |
|-------------------|----------------------------------------------------------------------------------------------------------------------------|
| `-l, --library`   | Library code. Becomes the first segment of the document id (`library:base:001`). Free text - `mzk`, `opendata`, …           |
| `-b, --base`      | Library base code (`MZK01`, `NKC`, …). Second id segment. For `run remote aleph` it is **also the OAI set id** that is harvested, so it must match a set the server actually publishes. |
| `-f, --file`      | Name of the M21 file to process. For `run remote` this is the file to pick out of the unpacked archive; for `run local` it is a path on disk. **Not used by `run remote aleph`**, which harvests over OAI - omit it there. |
| `-o, --output`    | Output directory. Sub-directories are created and removed automatically.                                       |
| `-c, --config`    | Path to the ElasticSearch `.properties` file.                                                                              |
| `-u, --url`       | Mandatory for `run remote` / `run remote aleph` only.                            |

### Optional

| Option                  | Default   | Meaning                                                                                                                                                                                                 |
|-------------------------|-----------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `-cf, --control-fields` | *(empty)* | Comma-separated extra tags to treat as **control fields**. Needed for non-standard tags such as `FMT` and `SYS`, which xbib would otherwise try to parse as data fields. Marc21 tags `001`–`009` are detected automatically and need not be listed. |
| `--delete-file`         | *(none)*  | Name of a file listing the field **001 values** of records to delete from the index, one per line. |
| `-r, --records`         | `10000`   | Records per split part. Lower it if a part is too large for memory or for the ES bulk limit. Ignored by `run remote aleph`, which is fixed at 5000.                                                        |
| `-d, --date`            | today     | Export date. Aliases `--from`, `--days-ago`. Fills the `{}` placeholder in `--url` (`run remote`) or the OAI `from` parameter (`run remote aleph`) (see below).                                             |
| `-df, --format`         | `yyyyMMdd` | How `--date` is formatted into the `{}` placeholder. `run remote` only.                                                                                                                                   |

### `--date` values

| Value        | Resolves to                                          |
|--------------|------------------------------------------------------|
| `today`      | today (the default)                                  |
| `yesterday`  | 1 day ago                                            |
| `N`          | N days ago (e.g. `3`)                                |
| a weekday    | the most recent `sunday`, `monday`, … (today counts) |
| `dd-MM-yyyy` | that exact date, e.g. `07-04-2026`                   |

## The `run` pipeline

**download → unpack → split → process → index → delete**

Three modes:

| Subcommand          | Source                                                                                   |
|---------------------|------------------------------------------------------------------------------------------|
| `run local`         | An M21 file already on disk. No download.                                                 |
| `run remote`        | An HTTP(S) archive at `--url` (gzip / tar / zip, auto-detected), unpacked, then processed. |
| `run remote aleph`  | An OAI-PMH harvest from a server: `GET <url>/OAI?verb=ListRecords&set=<base>&metadataPrefix=marc21&from=<date>`, following `resumptionToken` pages until exhausted. |

### Run isolation and scratch directories

Each invocation gets a `runId` = the process PID. Scratch directories are namespaced
`<output>/{download,split,processed}/<base>-<runId>`, so a full sync and an incremental update for the
same base can overlap without colliding. **All three directories are wiped before the run and again
after it.** Log lines carry `library`/`base`/`runId` in the MDC, so interleaved runs stay
attributable.

### Intermediate files are deleted as the run progresses

`run` streams and **discards** to reduce disk usage:

1. the downloaded archive is **deleted** after unpacking, and every other unpacked file except `--file`
   and `--delete-file` is **removed**,
2. the source M21 file is **deleted** right after it is split,
3. each split part is **deleted** as soon as it is processed,
4. each processed `.jsonl` is **deleted** as soon as it is indexed,
5. the scratch directories are **removed** when the run ends, successfully or not.

**This affects the source file you pointed `--file` at.** Point it at a **copy**, not at a
master file you want to keep.

This does **not** affect the single-stage commands - `download`, `split`, `process`, `index` and
`delete` delete nothing and are still fully usable on their own (see below). What you lose is the
ability to inspect the intermediates of a **`run`** after the fact; to look at them, reproduce the run
stage by stage with the single-stage commands.

## Library profiles

A library profile is a picocli **argument file**: the options for one library, kept out of the
command. They exist so the daily commands stay short and a cron line stays readable.

- `profiles/full/*.prof` - weekly **full** synchronizations
- `profiles/update/*.prof` - daily **incremental** updates

### Writing one

```
--library library_name
--base library_base

--url http://example.com/export/export-{}.tar.gz
--date sunday
--format yyyyMMdd
--file import_file.iso
--delete-file delete_file.sys

--control-fields FMT,SYS
```

Only library-specific options belong in it. `--config` and `--output` stay on the command line,
because they describe your environment rather than the library.

### Using one

Pass it with the `@` prefix and it is expanded into the command line in place:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote @profiles/full/mzk01.prof \
    --config ./config.properties \
    --output ./data
```

Anything in a profile **can be overridden** by repeating it on the command line - this profile pins
`--date sunday`, so adding `--date 3` instead fetches the export from three days ago.

### The bundled profiles

They cover 12 library bases:

- **MZK** - `mzk01`, `mzk03`, `czt01`, `sbp01`. Dated `tar.gz` exports - each has both a `full` and an
  `update` profile.
- **NKP / open data**
  - `nkc`, `cnb`, `skc`, `aut`, `anl`, `adr`, `nak`, `sck` - `full` profiles process gzipped MarcXML dumps
  - `nkc`, `cnb`, `skc`, `aut`, `anl` - `update` profiles harvesting over OAI-PMH

---

### Example A — MZK01 (`profiles/*/mzk01.prof`)

MZK publishes prepared exports as dated `tar.gz` archives, so **both** the full and the update
run use plain `run remote`. The update profile additionally sets `--delete-file`, because the update
export ships a file of deleted record ids.

Weekly full sync - `profiles/full/mzk01.prof` pins `--date sunday`, so the URL resolves to the most
recent Sunday's export regardless of which day you run it:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote @profiles/full/mzk01.prof \
    --config ./config.properties \
    --output ./data
```

Daily incremental update - `--date` defaults to today, which is what the daily cron wants. The delete
file from the profile is applied after indexing:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote @profiles/update/mzk01.prof \
    --config ./config.properties \
    --output ./data
```

Re-run a missed update for a specific past day:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote @profiles/update/mzk01.prof \
    --config ./config.properties \
    --output ./data \
    --date 3
```

### Example B — NKC (`profiles/*/nkc.prof`)

The NKP full dump is a **gzipped MarcXML file** (no delete file), while the incremental update is an
**OAI-PMH harvest**, for which we use `run remote aleph`.

- The **base** is used as the **OAI set id**, so it must match a set the server actually publishes
  (`verb=ListSets`).

Full sync - a plain download:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote @profiles/full/nkc.prof \
    --config ./config.properties \
    --output ./data
```

Daily incremental update - `--url` is only the **server root**, the OAI path and query are built by the
client. `--date` becomes the OAI `from` parameter, so `yesterday` harvests everything changed since
yesterday until today:

```bash
java -jar ./anakon-data-pipeline-2.0.jar run remote aleph @profiles/update/nkc.prof \
    --config ./config.properties \
    --output ./data \
    --date yesterday
```

### Example C — A file already on disk

No profile here: a one-off file isn't worth one, so every option goes on the command line. This is
what a profile saves you from typing.

```bash
java -jar ./anakon-data-pipeline-2.0.jar run local \
    --library mzk \
    --base MZK01 \
    --file ./data/mzk01all-z30.iso \
    --control-fields FMT,SYS \
    --config ./config.properties \
    --output ./data
```

- `--file` may be absolute or relative to the working directory.

`run local` **consumes the file you give it.** Once split, the input is **deleted**, so point it at
a **copy**, never at a master file you want to keep. A second `run local` over the same path fails,
because there is nothing left to read. The split/processed scratch dirs under `--output` are cleaned
up.

## Single-stage commands

```
Usage: anakon-data-importer [-hV] [COMMAND]
Tool for managing, splitting, and indexing Marc21 files.
  -h, --help      Show this help message and exit.
  -V, --version   Print version information and exit.
Commands:
  download   Download an archive from a server and unpack it.
  split      Split an M21 file (XML or binary) into smaller chunks.
  process    Process a M21 file (XML or binary) into elastic data.
  index      Index a jsonl file into ElasticSearch.
  delete     Delete records listed by their 001 field from ElasticSearch.
  run        Run a pipeline of commands.
    local    Run a pipeline of commands from a local file.
    remote   Run a pipeline of commands from a remote server.
      aleph  Run a pipeline of commands from Aleph server.
```

`--help` works at every level and lists the options that apply there: `run --help`,
`run remote --help`, `run remote aleph --help`.

These commands are for **development and debugging** one stage at a time. **They keep all their inputs and
outputs on disk!**

```bash
JAR=./anakon-data-pipeline-2.0.jar

# 1. Download an archive and unpack it in place
java -jar $JAR download \
    --url http://aleph.mzk.cz/export/anakon/export-akt-iso-20260101.tar.gz \
    --output ./data/download

# 2. Split a large M21 file into parts of N records → <name>_p1.m21, <name>_p2.m21, …
java -jar $JAR split \
    --input ./data/download/aktualizovane-z30-mzk01.iso \
    --output ./data/split \
    --records 5000

# 3. Map M21 → JSONL ElasticSearch documents → <part name>.jsonl
java -jar $JAR process \
    --library mzk \
    --base MZK01 \
    --input ./data/split \
    --output ./data/processed \
    --control-fields FMT,SYS

# 4. Bulk-index the JSONL
java -jar $JAR index \
    --input ./data/processed \
    --config ./config.properties

# 5. Delete the records listed in the delete file
java -jar $JAR delete \
    --library mzk \
    --base MZK01 \
    --input ./data/download/deleted-mzk01.sys \
    --config ./config.properties
```

- `split`, `process`, `index` and `delete` all take `--input`.
- `split`, `process`, `index` and `delete` accept either a single file or a directory.
- `index` and `delete` both require `--config` to connect to ElasticSearch.
- `process` and `delete` both require `--library`/`--base`, since they build document ids.

## ElasticSearch

### Setup

The importer **never creates the index** - it only writes into it. The index has to exist, with the
mapping from `index-settings.json`, before the first `index` or `run`.

Locally, `docker compose` does that for you:

```bash
docker compose up -d
```

This starts ElasticSearch 8.8 on `:9200` (single node, security disabled), Kibana on `:5601`, and a
one-shot `es-init` container that `PUT`s `index-settings.json` to the `anakon_test` index. The result
matches `src/main/resources/config.properties`. Use Kibana to inspect the indexed documents.

For any other cluster, create the index once by hand with the same file:

```bash
curl -X PUT "https://<host>:<port>/<index>" \
     -u "<user>:<password>" \
     -H "Content-Type: application/json" \
     --data-binary @index-settings.json
```

- The client authenticates with **basic auth** (`es.username` / `es.password`); the user needs write
  rights on the index.

### What goes into the index

What `index-settings.json` actually configures, what an indexed document looks like, how document
ids are built, which validation errors a record can carry, and why re-running an import is cheap can
be found in **[docs/data-format.md](docs/data-format.md)**.

**Empty inputs** are handled quietly: an empty download, an empty source file or an empty split part is
logged and skipped.

## Automation (cron)

Wrap the relevant `run` invocations in a shell script and schedule it - typically a full sync once a
week and an incremental update on the other days, e.g. for MZK01:

```cron
# full sync, Mondays 02:00 (picks up the previous Sunday's export)
0 2 * * 1  cd path/to/anakon && java -jar ./anakon-data-pipeline-2.0.jar run remote \
             @profiles/full/mzk01.prof \
             --config ./config.properties --output ./data

# incremental update, Mon–Sun 09:00
0 9 * * * cd path/to/anakon && java -jar ./anakon-data-pipeline-2.0.jar run remote \
             @profiles/update/mzk01.prof \
             --config ./config.properties --output ./data
```

## Testing

```bash
./gradlew test
./gradlew test --tests '*RecordMapperTest'
./gradlew test --tests '*RecordMapperTest.methodName'
```

- ElasticSearch-backed tests (`IndexerTest`, …) use Testcontainers and are **silently skipped** when
  Docker is not running.
- `ProcessCommandTest` uses snapshot testing; snapshots live in
  `src/test/java/.../process/__snapshots__/*.snap`. To update one, delete the relevant entry and re-run.
- The download tests are backed by WireMock, which mocks the remote library servers.
