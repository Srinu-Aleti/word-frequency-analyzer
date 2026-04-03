import scala.io.Source
import java.net.{URL, HttpURLConnection}
import scala.util.{Try, Success, Failure}
import scala.annotation.tailrec

object WordFrequencyAnalyzer {

  val SourceUrl = "https://www.gutenberg.org/files/2701/2701-0.txt"

  // common English function words to exclude from frequency ranking
  val StopWords: Set[String] = Set(
    "the", "of", "to", "and", "a", "in", "is", "it", "you", "that",
    "he", "was", "for", "on", "are", "with", "as", "i", "his", "they",
    "be", "at", "one", "have", "this", "from", "or", "had", "by", "not",
    "but", "what", "some", "we", "can", "out", "other", "were", "all",
    "there", "when", "up", "use", "your", "how", "said", "an", "each",
    "she", "do", "their", "if", "will", "way", "about", "many", "then",
    "them", "would", "like", "so", "these", "her", "him", "has", "into",
    "two", "more", "no", "could", "my", "than", "been", "its", "who",
    "did", "now", "me", "down", "only", "come", "made", "after", "back"
  )

  val TopN = 50

  def main(args: Array[String]): Unit = {
    println(s"Fetching text from $SourceUrl ...")

    fetchWithRetry(SourceUrl, maxAttempts = 3) match {
      case Success(src) =>
        try {
          val counts  = countWords(src.getLines())
          val ranking = topN(counts, TopN)

          println(s"\n--- Top $TopN Most Frequent Words ---\n")
          ranking.zipWithIndex.foreach { case ((word, count), idx) =>
            println(f"  ${idx + 1}%3d. $word%-18s $count%,d")
          }
        } finally {
          src.close()
        }

      case Failure(err) =>
        System.err.println(s"Could not retrieve the text: ${err.getMessage}")
        sys.exit(1)
    }
  }

  /** Folds all lines into a single word -> count map. */
  def countWords(lines: Iterator[String]): Map[String, Int] = {
    lines
      .flatMap(tokenize)
      .foldLeft(Map.empty[String, Int]) { (acc, w) =>
        acc.updated(w, acc.getOrElse(w, 0) + 1)
      }
  }

  /** Converts a line to lowercase, removes non-alphabetic characters, and filters out stop words. */
  def tokenize(line: String): Array[String] = {
    Option(line)
      .getOrElse("")
      .toLowerCase
      .replaceAll("[^a-z\\s]", " ")
      .split("\\s+")
      .filter(w => w.nonEmpty && !StopWords.contains(w))
  }

  /** Top n words by descending frequency. */
  def topN(wordCounts: Map[String, Int], n: Int): Seq[(String, Int)] = {
    wordCounts.toSeq
      .sortBy(-_._2)
      .take(n)
  }

  /**
   * Fetches the given URL with retry logic in case of connection failure.
   * Also handles 301/302 redirects manually since Gutenberg sometimes
   * does not serve the file directly on the first request.
   */
  @tailrec
  def fetchWithRetry(url: String, maxAttempts: Int): Try[Source] = {
    val result = Try {
      val conn = new URL(url).openConnection().asInstanceOf[HttpURLConnection]
      conn.setConnectTimeout(5000)
      conn.setReadTimeout(15000)
      conn.setInstanceFollowRedirects(true)
      conn.connect()

      val code = conn.getResponseCode

      if (code == 301 || code == 302) {
        val redirect = conn.getHeaderField("Location")
        conn.disconnect()
        val conn2 = new URL(redirect).openConnection().asInstanceOf[HttpURLConnection]
        conn2.setConnectTimeout(5000)
        conn2.setReadTimeout(15000)
        conn2.connect()
        if (conn2.getResponseCode != 200)
          throw new RuntimeException(s"Redirect target returned HTTP ${conn2.getResponseCode}")
        Source.fromInputStream(conn2.getInputStream)("UTF-8")
      } else if (code != 200) {
        throw new RuntimeException(s"HTTP $code")
      } else {
        Source.fromInputStream(conn.getInputStream)("UTF-8")
      }
    }

    result match {
      case s @ Success(_) => s
      case Failure(_) if maxAttempts > 1 =>
        println(s"  Retrying... (${maxAttempts - 1} attempts left)")
        Thread.sleep(2000)
        fetchWithRetry(url, maxAttempts - 1)
      case f @ Failure(_) => f
    }
  }
}
