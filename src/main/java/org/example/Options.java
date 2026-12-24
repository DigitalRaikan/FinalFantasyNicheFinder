package org.example;

import java.nio.file.*;

/**
 * Command line options. Without any the app works as it always did: the sales file on the desktop, the cache in
 * the current folder, and only the Teamcraft link as the result.
 */
public record Options(Path sales, Path out, Path cacheDir, Integer slots, int cacheHours) {
    public static final Path DEFAULT_SALES = Path.of("C:\\Users\\Stijn\\Desktop\\ff14 sales\\Current Sales.csv");

    public static final String USAGE = """
            Usage: java -jar nichefinder.jar [options] [path to "Current Sales.csv"]
              --sales <file>       the Current Sales.csv exported by Allagan Market
              --out <file>         write the items, recipes and materials to this file (tab separated)
              --cache-dir <folder> where the market prices are kept between runs (default: current folder)
              --cache-hours <n>    how long those prices are used before they are fetched again (default: 48)
              --slots <n>          free selling slots, instead of counting them from the sales file""";

    public static Options parse(String[] args) {
        Path sales = DEFAULT_SALES, out = null, cacheDir = Path.of("");
        Integer slots = null;
        int cacheHours = 48;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                sales = Path.of(arg);
                continue;
            }
            if (i + 1 >= args.length) throw new IllegalArgumentException(arg + " needs a value");
            String value = args[++i];
            switch (arg) {
                case "--sales" -> sales = Path.of(value);
                case "--out" -> out = Path.of(value);
                case "--cache-dir" -> cacheDir = Path.of(value);
                case "--cache-hours" -> cacheHours = number(arg, value);
                case "--slots" -> slots = number(arg, value);
                default -> throw new IllegalArgumentException("Unknown option " + arg);
            }
        }
        return new Options(sales, out, cacheDir, slots, cacheHours);
    }

    private static int number(String option, String value) {
        try {
            int n = Integer.parseInt(value);
            if (n >= 0) return n;
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw new IllegalArgumentException(option + " needs a whole number, not \"" + value + "\"");
    }
}
