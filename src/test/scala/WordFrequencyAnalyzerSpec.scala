import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class WordFrequencyAnalyzerSpec extends AnyWordSpec with Matchers {

  "tokenize" should {

    "filter out common stop words" in {
      val tokens = WordFrequencyAnalyzer.tokenize("The quick brown fox jumps over the lazy dog")

      tokens should contain allOf ("quick", "brown", "fox", "jumps", "over", "lazy", "dog")
      tokens should not contain "the"
    }

    "convert to lowercase and remove punctuation" in {
      val tokens = WordFrequencyAnalyzer.tokenize("Hello, World! It's a BEAUTIFUL day.")

      tokens should contain allOf ("hello", "world", "beautiful", "day")
      // "it's" becomes "it" + "s" after punctuation replacement - both get filtered
      tokens should not contain "it"
    }


    "strip numbers and numeric-heavy strings" in {
      val tokens = WordFrequencyAnalyzer.tokenize("Chapter 42: The 1st voyage began in 1851.")
      tokens should contain allOf ("chapter", "voyage", "began")
      tokens should not contain "42"
      tokens should not contain "1851"
      tokens should not contain "1st"
    }

    "return an empty array for a blank line" in {
      WordFrequencyAnalyzer.tokenize("") shouldBe empty
      WordFrequencyAnalyzer.tokenize("   ") shouldBe empty
    }

    "return an empty array when the line is only stop words" in {
      val tokens = WordFrequencyAnalyzer.tokenize("the and of to a in is it")
      tokens shouldBe empty
    }

    "handle null input without throwing an exception" in {
      WordFrequencyAnalyzer.tokenize(null) shouldBe empty
    }
  }

  "countWords" should {

    "accumulate counts across multiple lines" in {
      val lines = Iterator("apple banana apple", "orange apple banana")
      val counts = WordFrequencyAnalyzer.countWords(lines)

      counts("apple")  shouldBe 3
      counts("banana") shouldBe 2
      counts("orange") shouldBe 1
    }

    "treat different cases of the same word as identical" in {
      val lines = Iterator("Whale whale WHALE wHaLe")
      val counts = WordFrequencyAnalyzer.countWords(lines)

      counts("whale") shouldBe 4
    }

    "exclude stop words from the final counts" in {
      val lines = Iterator("the whale and the sea")
      val counts = WordFrequencyAnalyzer.countWords(lines)

      counts should not contain key ("the")
      counts should not contain key ("and")
      counts("whale") shouldBe 1
      counts("sea")   shouldBe 1
    }

    "produce an empty map for empty input" in {
      WordFrequencyAnalyzer.countWords(Iterator.empty) shouldBe empty
    }
  }

  "topN" should {

    "return entries sorted by descending frequency" in {
      val counts = Map("apple" -> 3, "banana" -> 5, "orange" -> 1, "grape" -> 4)
      val result = WordFrequencyAnalyzer.topN(counts, 2)

      result shouldBe Seq(("banana", 5), ("grape", 4))
    }

    "handle case where n is larger than the map size" in {
      val counts = Map("only" -> 7)
      WordFrequencyAnalyzer.topN(counts, 100) shouldBe Seq(("only", 7))
    }

    "return empty for an empty map" in {
      WordFrequencyAnalyzer.topN(Map.empty, 10) shouldBe empty
    }
  }
}
