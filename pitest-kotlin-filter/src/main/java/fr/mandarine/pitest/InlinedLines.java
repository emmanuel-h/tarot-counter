package fr.mandarine.pitest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule 4: knows which line numbers of a class come from an inlined library function.
 *
 * Functions such as `count {}` or `any {}` are `inline`: the compiler copies their body
 * into our class. It gives the copied code made-up line numbers past the end of our file
 * and records where they came from in the "SMAP" table (a standard, JSR-45), e.g.:
 *
 *   + 2 _Collections.kt                              file 2 …
 *   kotlin/collections/CollectionsKt___CollectionsKt … is this library class
 *   1761#2:77                                        our line 77 is line 1761 of file 2
 *
 * The code inside our own `{ … }` lambda keeps its real line number, so it stays mutated.
 */
final class InlinedLines {

    private static final String OUR_CODE = "fr/mandarine/tarotcounter/";

    // inputStart # fileId , repeatCount : outputStart , outputIncrement (some parts optional)
    private static final Pattern LINE = Pattern.compile("\\d+(?:#(\\d+))?(?:,(\\d+))?:(\\d+)(?:,(\\d+))?");

    private record Range(int first, int last) {}

    private final List<Range> libraryLines = new ArrayList<>();

    static InlinedLines parse(String smap) {
        InlinedLines result = new InlinedLines();
        if (smap == null) return result; // nothing was inlined in this class

        Map<String, String> pathByFileId = new HashMap<>();
        String fileId = "";
        String section = "";
        String[] rows = smap.split("\n");
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i];
            // The second table (KotlinDebug) only repeats call sites for the debugger.
            if (row.equals("*S KotlinDebug") || row.equals("*E")) break;
            if (row.startsWith("*")) {
                section = row;
            } else if (section.equals("*F") && row.startsWith("+ ") && i + 1 < rows.length) {
                // "+ 2 Name.kt", and the path on the following row.
                pathByFileId.put(row.split(" ")[1], rows[++i]);
            } else if (section.equals("*L")) {
                Matcher m = LINE.matcher(row);
                if (!m.matches()) continue;
                if (m.group(1) != null) fileId = m.group(1); // omitted = same file as above
                if (pathByFileId.getOrDefault(fileId, OUR_CODE).startsWith(OUR_CODE)) continue;
                int repeat = m.group(2) == null ? 1 : Integer.parseInt(m.group(2));
                int first = Integer.parseInt(m.group(3));
                int step = m.group(4) == null ? 1 : Integer.parseInt(m.group(4));
                result.libraryLines.add(new Range(first, first + repeat * step - 1));
            }
        }
        return result;
    }

    boolean isFromLibrary(int line) {
        return libraryLines.stream().anyMatch(r -> r.first() <= line && line <= r.last());
    }
}
