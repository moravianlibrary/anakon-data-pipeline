# Anakon Data Importer

A command-line tool for uploading Marc21 (M21) files into ElasticSearch, built using the 
[xbib/marc](https://github.com/xbib/marc) library. This project supports processing multiple 
library profiles, handling both daily incremental updates and weekly full dataset synchronizations.

## Prerequisites

Before running the application, ensure you have the following installed:
- **Java** (JDK 17 or higher required)
- Gradle (Optional, if you prefer using the provided ./gradlew wrapper)
- **ElasticSearch** (Accessible locally or remotely based on your config)
- Docker & Docker Compose (Optional, for running local ElasticSearch/Kibana)
- Bash (For running the wrapper and pipeline scripts)

## Local Environment Setup (Docker)

If you are developing locally and need an ElasticSearch and Kibana instance, you can easily start them up using 
Docker Compose. Simply run:

```bash
docker-compose up -d
```

Kibana will be available at http://localhost:5601, allowing you to inspect the indexed Marc21 records.

## Configuration

The application relies on two layers of configuration to remain flexible across different environments and libraries.

### 1. Main Configuration (`config.properties`)

Located in `src/main/resources/`, this file stores your environment-specific application settings, 
such as ElasticSearch connection details, database credentials, and internal app configurations.

### 2. Library Profiles (`profiles/*.env`)

Because the importer handles data for multiple libraries (e.g., MZK, NKP), library-specific variables are 
decoupled into `.env` files inside the `./profiles/` directory. We can automatically apply these profiles using `-p` 
or `--profile` flag in the `./run.sh` cli, saving you from typing long commands. An example `mzk01.env` looks like this:

```bash
LIBRARY_ID=mzk
BASE_ID=MZK01
# File names for updates
FILE_UPDATE_NAME="aktualizovane-z30-mzk01.iso"
FILE_DELETE_NAME="deleted-mzk01.sys"
# File name for full syncs
FILE_FULL_NAME="mzk01all-z30.iso"
```

## How to Run the Application

There are multiple ways to execute the tool depending on your needs, ranging from direct Java execution to fully automated pipelines.

### Option 1: Direct Execution (Java / Gradle)

If you are developing or debugging, you can run the Java application directly:

#### Using Gradle Wrapper:

```bash
./gradlew run --args="index local --base=MZK01 --library=mzk --input=./data/file.iso --config=src/main/resources/config.properties"
```

#### Using the compiled JAR:

```bash
./gradlew build
java -jar build/libs/anakon-data-pipeline-1.0.jar index local --base=MZK01 --library=mzk --input=./data/file.iso --config=src/main/resources/config.properties
```

### Option 2: The CLI Wrapper (`./run.sh`)

The ./run.sh script is a convenient wrapper that automatically loads your library profiles and runs the underlying Java application.

#### Examples:

```bash
# Show available commands
./run.sh --help

# Download yesterday's updates using the mzk01 profile for authentication
./run.sh -p mzk01 download --output ./data/download --yesterday

# Index local files using a profile and specific config
./run.sh -p mzk01 index local --input ./data/file.iso --config src/main/resources/config.properties
```

### Option 3: Automated Pipeline (`./pipelines/*`)

For daily operations, the `./pipelines/*` scripts orchestrate the entire workflow. They handle downloading the data 
archive, extracting it, and iterating through all defined library profiles to index updates and process deletions.

#### Run a daily update (defaults to today update):

```bash
./pipelines/sync-mzk.sh
```

#### Run a full synchronization:

```bash
./pipelines/sync-mzk.sh --full
```

#### Run an update for a specific library and skip the download phase:

```bash
./pipelines/sync-mzk.sh --profile mzk01 --skip-download
```

### Automation (Cron Job)

To automate the pipeline on a Linux server, you can use cron. 
The following configuration runs a full sync every Monday morning, and a daily incremental update every other day.
1. Open your crontab: `crontab -e`
2. Add the lines from `pipelines/sync-mzk.cron` (ensure you use absolute paths)

## Available Commands (`--help`)

Below is the standard help output for the core Java application:

```bash
Usage: anakon-data-importer [-hV] [COMMAND]
Tool for managing, splitting, and indexing Marc21 files.
  -h, --help      Show this help message and exit.
  -V, --version   Print version information and exit.
Commands:
  split      Split an M21 file (XML or binary) into smaller chunks.
  index      Index records into ElasticSearch
    aleph    Index Marc21 from Aleph database.
    local    Index M21 files or directories (XML or binary).
    delete   Delete M21 records from Elastic using file or directories.
  download   Download a M21 change files from remote server.
    aleph    Download form Aleph server.
    mzk      Download from MZK server.
```