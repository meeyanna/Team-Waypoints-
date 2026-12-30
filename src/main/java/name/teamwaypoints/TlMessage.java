package name.teamwaypoints;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A /tl line in team chat, such as: 0rang38's Claim | 0rang38: [-14802, 97, 17925] */
record TlMessage(String team, String player, int x, int y, int z) {
    // The whole line must match, so coordinates typed inside a sentence are ignored.
    private static final Pattern LINE = Pattern.compile(
            "^\\s*([^|:\\[\\]]+?)\\s*\\|\\s*([^\\s|:]+):\\s*\\[(-?\\d{1,8}),\\s*(-?\\d{1,5}),\\s*(-?\\d{1,8})\\]\\s*$");

    /** Returns null if the line is not a /tl message. */
    static TlMessage parse(String line) {
        if (line == null) return null;
        Matcher m = LINE.matcher(line.replaceAll("\u00a7.", ""));
        if (!m.matches()) return null;
        return new TlMessage(m.group(1), m.group(2), Integer.parseInt(m.group(3)),
                Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)));
    }
}
