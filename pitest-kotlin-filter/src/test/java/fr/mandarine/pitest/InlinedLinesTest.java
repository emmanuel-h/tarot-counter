package fr.mandarine.pitest;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The filter must drop inlined library lines and never a line of ours. */
public class InlinedLinesTest {

    @Test
    public void ourLinesAreKeptAndLibraryLinesDropped() {
        // Shortened from the real table of Standings.kt.
        InlinedLines lines = InlinedLines.parse(String.join("\n",
                "SMAP", "Standings.kt", "Kotlin", "*S Kotlin", "*F",
                "+ 1 Standings.kt", "fr/mandarine/tarotcounter/StandingsKt",
                "+ 2 _Collections.kt", "kotlin/collections/CollectionsKt___CollectionsKt",
                "*L", "1#1,73:1", "2095#2,3:74", "1761#2:77",
                "*S KotlinDebug", "*F",
                "+ 1 Standings.kt", "fr/mandarine/tarotcounter/StandingsKt",
                "*L", "39#1:74,3", "*E"));
        assertFalse(lines.isFromLibrary(1));
        assertFalse(lines.isFromLibrary(73));
        assertTrue(lines.isFromLibrary(74));
        assertTrue(lines.isFromLibrary(76));
        assertTrue(lines.isFromLibrary(77));
        assertFalse(lines.isFromLibrary(78));
    }

    @Test
    public void ourLambdaInsideALibraryClassIsKept() {
        // `thenBy { … }` creates a class whose main file is the library's.
        InlinedLines lines = InlinedLines.parse(String.join("\n",
                "SMAP", "Comparisons.kt", "Kotlin", "*S Kotlin", "*F",
                "+ 1 Comparisons.kt", "kotlin/comparisons/ComparisonsKt__ComparisonsKt$thenBy$1",
                "+ 2 PlayerStats.kt", "fr/mandarine/tarotcounter/PlayerStatsKt",
                "*L", "1#1,325:1", "146#2:326", "*E"));
        assertTrue(lines.isFromLibrary(325));
        assertFalse(lines.isFromLibrary(326));
    }

    @Test
    public void aClassWithoutTableHasNoInlinedLines() {
        assertFalse(InlinedLines.parse(null).isFromLibrary(10));
    }
}
