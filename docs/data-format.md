# Indexed data format

What a Marc21 record looks like once it has been mapped, validated and indexed: the document
keys, the id rules, the validation errors, and the ElasticSearch mapping.

For building, configuring and running the importer, see the [README](../README.md).

## Document format

`process` writes **JSONL**, one JSON object per line, one file per split part, and `index` sends
those objects to the bulk API.

| Key | Meaning |
|-----|---------|
| `id` | Document id, `library:base:<001>`. Used as the ES `_id`. Generated if `001` is missing. |
| `leader` | The Marc record label. |
| `library`, `base` | From `--library` / `--base`. |
| `_import_source` | File name the record was read from. |
| `_import_timestamp` | Local time the record was mapped. |
| `errors` | Per-record mapping issues. |
| `_data_hash` | SHA-256 over id + leader + fields + errors. Used when indexing changes. |
| `cf_<tag>` | A **control field** - a string value. By default tags `001` - `009`. |
| `df_<tag>` | A **data field** - an array of elements. Tags `010` - `ZZZ`. |

### Document id

`library:base:<field 001>`. A record with no `001` falls back to
`library:base:<part>:<hash>`, where `<part>` is the split part it came from and `<hash>` is a
murmur3 hash of its fields - so the id stays unique across re-imports of the same
export.

### Control vs data fields

- Every tag must match `[A-Z0-9]{3}` - three characters, each `0`-`9` or `A`-`Z`.
  **A field whose tag fails that check is dropped** and recorded in `errors`.
- A field is a **control field** if the Marc parser says so (tags `001`–`009`) or if its tag was
  listed in `--control-fields`. A field forced to control by that option has its subfields flattened
  into one string (`code + value`).
- A **data field** tag can repeat within one record, so `df_<tag>` is always an array and each
  **element** is one occurrence of that field. An element holds:
  - `ind_1` and `ind_2` - the field's two **indicators**. An indicator is a single character sitting at the start of a MARC data field whose meaning is defined per tag; in `df_245`, for instance,`ind_2` says how many leading characters to skip when sorting the title. Omitted when blank.
  - one key per **subfield code** (`a`, `b`, `0`, …), holding an array of that subfield's values - because the same code may appear more than once.
  - `_all` - every subfield value of that element joined by spaces.

Example:

```json
"cf_001": "00000001",

"df_EXP": [
  {
    "ind_1": "0",
    "ind_2": "1",
    "a": ["example"],
    "2": ["1"],
    "_all": "example 1"
  }
]
```

### Updates

Each document is sent as an `update` guarded with a script: if the stored
`_data_hash` equals the incoming one, the update is **skipped** (noop). Otherwise the stored source is
cleared and replaced fully. \
Re-running the same import therefore costs nothing and leaves no
stale fields behind. \
Every part logs an `ElasticDiff` - `created / updated / deleted / failed`.

### Errors

Per-record problems land in the document's `errors` array with a code (`INVALID_TAG`,
`INVALID_INDICATOR`, `SUBFIELD_IS_EMPTY`, `SUBFIELD_IS_TOO_LONG`,
`SUBFIELD_HAS_INVALID_CHARACTERS`), a message, the offending field and its raw value.

Example with an invalid second indicator and a two-character subfield code produces:

```json
"errors": [
  {
    "code": "INVALID_INDICATOR",
    "message": "Indicator contains invalid characters.",
    "value": "EXP$1§$axx[a=A title, xx=too long]",
    "fieldId": "df_EXP"
  },
  {
    "code": "SUBFIELD_IS_TOO_LONG",
    "message": "Subfield code is too long.",
    "value": "EXP$1§$axx[a=A title, xx=too long]",
    "fieldId": "df_EXP.xx"
  }
]
```

Only the bad parts are dropped - the rest of the field still indexes, in this case as:

```json
"df_EXP": [
  {
    "ind_1": "1",
    "a": ["A title"],
    "_all": "A title"
  }
]
```

The invalid `ind2="§"` and the subfield with `code="xx"` are omitted.

### Deletes

`delete` reads a file of **001 values**, one per line with no prefixing needed. The document id is
rebuilt from `--library`, `--base`. A record that has no `001` was indexed under a content-hash id
and therefore cannot be deleted this way.

## Index settings and mapping - `index-settings.json`

The mapping is **dynamic**, driven by templates rather than by an explicit field list, because the
set of Marc tags a record can carry is open-ended.

Settings:

- `total_fields.limit` and `nested_fields.limit` are raised to `15000`.
- Two text analyzers, both on the `standard` tokenizer:
  - `exact` - no filters, diacritics and case preserved.
  - `full` - `lowercase` + `asciifolding`, so `Dvořák` matches `dvorak`.

Dynamic templates, applied in order:

| Template | Matches | Effect |
|----------|---------|--------|
| `df_objects_as_nested` | any `df_*` object | mapped as `nested` |
| `strings_inside_df_nested_objects` | any string under `df_*`, except `ind*` | `text` field per df_tag + sub-fields: `.exact`, `.full` |
| `_all_df_field` | `_all_df` | `text` field collecting every data subfield value + sub-fields: `.exact`, `.full` |

So a subfield can be queried as:

- a case/diacritics-insensitive term - `df_100.a.full`,
- diacritics-preserving full text - `df_100.a.exact`,
- or every data subfield at once via `_all_df` (`.exact` / `.full`).

Control fields (`cf_*`) and the metadata fields are not covered by the templates and fall back to
ElasticSearch's own dynamic mapping (`text` + `.keyword`).
