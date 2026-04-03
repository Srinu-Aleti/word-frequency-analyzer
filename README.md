# Word Frequency Analyzer

A Scala CLI application that downloads the full text of *Moby Dick* from [Project Gutenberg](https://www.gutenberg.org/files/2701/2701-0.txt), processes it, and displays the 50 most frequently occurring words after filtering out common English stop words.

## Setup

Requires **Java 11+** and **sbt** (Scala Build Tool).

**macOS:**
```bash
brew install sbt
```

**Ubuntu / Debian:**
```bash
echo "deb https://repo.scala-sbt.org/scalasbt/debian all main" | sudo tee /etc/apt/sources.list.d/sbt.list
curl -sL "https://keyserver.ubuntu.com/pks/lookup?op=get&search=0x2EE0EA64E40A89B84B2DF73499E82A75642AC823" | sudo apt-key add
sudo apt-get update && sudo apt-get install sbt
```

**Windows:**
```powershell
choco install sbt
```
Alternatively, download the MSI installer from [scala-sbt.org/download](https://www.scala-sbt.org/download).

## Running the Application

```bash
sbt test    # run unit tests
sbt run     # fetch the text and analyze
```

## How It Works

The application downloads the book as plain text and processes it through three steps:

1. **`tokenize`** - converts each line to lowercase, removes punctuation and numbers, splits into words, and filters out stop words
2. **`countWords`** - takes the tokenized word stream and folds it into a `Map[String, Int]` using `foldLeft`
3. **`topN`** - sorts the map entries by count in descending order and returns the first N entries

The network-related code (fetching with retry) is kept separate from the text processing logic. This way, all the counting and filtering can be unit tested without making any HTTP requests.

### Why use foldLeft with an immutable Map?

For a single book (~215k words), the performance difference compared to a mutable HashMap is negligible. Using an immutable Map makes the logic simpler to understand and avoids issues with shared mutable state.

### Why handle redirects manually?

`HttpURLConnection.setInstanceFollowRedirects(true)` does not always work correctly for HTTP to HTTPS redirects. Since Gutenberg sometimes returns a 302 response instead of serving the file directly, we follow one redirect manually to handle this.

## Tests

The test suite has 13 specs covering the core logic. All tests run locally and do not require network access.

- **tokenize**: stop-word removal, case conversion, punctuation handling, numeric removal, empty/null input, lines containing only stop words
- **countWords**: multi-line aggregation, case-insensitive counting, stop-word exclusion, empty input
- **topN**: correct descending order, edge case where n exceeds map size, empty map

```bash
$ sbt test
[info] All tests passed.
[info] Total number of tests run: 13
```

## Limitations

- Supports only English text - the regex removes all non-ASCII characters, so accented or non-Latin characters will be lost
- No stemming - "whale" and "whales" are counted as separate entries
- Text is fetched fresh on every run, there is no local caching
