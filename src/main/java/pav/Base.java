package pav;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import soot.Body;
import soot.NormalUnitPrinter;
import soot.SootMethod;
import soot.Unit;
import soot.UnitPrinter;
import soot.jimple.Stmt;
import soot.toolkits.graph.ExceptionalUnitGraph;
import soot.util.cfgcmd.CFGToDotGraph;
import soot.util.dot.DotGraph;

public class Base {
    public static class ResultTuple {
        public final String m;
        public final String p;
        public final String v;
        public final List<String> pV;

        public ResultTuple(String method, String prgpoint, String varname, List<String> pointerValues) {
            this.m = method;
            this.p = prgpoint;
            this.v = varname;
            this.pV = pointerValues;
        }
    }

    // Logger for logging messages
    public class SLF4J {
        public static Logger LOGGER = LoggerFactory.getLogger(SLF4J.class);
    }

    // Protected functions for formatting output
    protected static String getProgramPointName(int st1) {
        String name1 = "in" + String.format("%02d", st1);
        return name1;
    }

    protected static String formatOutputLine(ResultTuple tup, String prefix) {
        // 1. Start the line structure
        String line = tup.m + ": " + tup.p + ": " + tup.v + ": " + "{";

        List<String> pointerValues = tup.pV;

        // 2. Use String.join to add commas ONLY between elements
        if (pointerValues != null && !pointerValues.isEmpty()) {
            line += String.join(", ", pointerValues);
        }

        // 3. Close the brace
        line = line + "}";
        return (prefix + line);
    }

    protected static String formatOutputLine(ResultTuple tup) {
        return formatOutputLine(tup, "");
    }

    protected static String[] formatOutputData(Set<ResultTuple> data, String prefix) {
        // Convert Set to List to allow custom sorting
        List<ResultTuple> list = new ArrayList<>(data);

        // Note: I modified some aspects of the sorting logic below so that the printed output 
        // matches the format given in the expected outputs of the test cases.
        // This was done to sort the values of registers and "newXX" allocations correctly.
        Collections.sort(list, new Comparator<ResultTuple>() {
            @Override
            public int compare(ResultTuple t1, ResultTuple t2) {
                // 1. Compare Method Name
                int mDiff = t1.m.compareTo(t2.m);
                if (mDiff != 0) return mDiff;

                // 2. Compare Program Point (e.g., in01 vs in02)
                int pDiff = t1.p.compareTo(t2.p);
                if (pDiff != 0) return pDiff;

                // 3. Compare Variable Name
                String v1 = t1.v;
                String v2 = t2.v;
                boolean v1IsNew = v1.startsWith("new");
                boolean v2IsNew = v2.startsWith("new");

                // Rule A: "newXX" always comes AFTER variables
                if (!v1IsNew && v2IsNew) return -1; // v1 (var) comes before v2 (new)
                if (v1IsNew && !v2IsNew) return 1;  // v1 (new) comes after v2 (var)

                // Rule B: If both are variables, ignore "$" for sorting
                // This ensures 'r3' comes before '$r4' (treated as 'r3' vs 'r4')
                if (!v1IsNew && !v2IsNew) {
                    String v1Clean = v1.replace("$", "");
                    String v2Clean = v2.replace("$", "");
                    return v1Clean.compareTo(v2Clean);
                }

                // Rule C: If both are "newXX", sort alphabetically
                return v1.compareTo(v2);
            }
        });

        // Convert sorted list to string array
        String[] outputlines = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            outputlines[i] = formatOutputLine(list.get(i), prefix);
        }

        return outputlines;
    }

    protected static String[] formatOutputData(Set<ResultTuple> data) {
        return formatOutputData(data, "");
    }

    // Returns true if 'dot' exists in PATH and runs successfully
    private static boolean isGraphvizInstalled() {
        try {
            Process process = new ProcessBuilder("dot", "-V").redirectErrorStream(true).start();
            process.waitFor();
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // Generates PNG from dot file using Graphviz 'dot' command
    private static boolean generatePngFromDot(String dotPath, String pngPath) {
        try {
            Process process = new ProcessBuilder("dot", "-Tpng", dotPath, "-o", pngPath)
                .redirectErrorStream(true).start();
            process.waitFor();
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // Public functions for printing CFG and method info
    public static void drawMethodDependenceGraph(SootMethod method) {
        String outputDirectory = "output/";
        if (!method.isPhantom() && method.isConcrete()) {
            Body body = method.retrieveActiveBody();
            ExceptionalUnitGraph graph = new ExceptionalUnitGraph(body);

            // Output the CFG to a dot file
            String dotFile = outputDirectory + method.getName() + ".dot";
            CFGToDotGraph cfgForMethod = new CFGToDotGraph();
            DotGraph cfgDot = cfgForMethod.drawCFG(graph);
            cfgDot.plot(dotFile);

            // Create PNG from these dotfiles if Graphviz is installed
            if (isGraphvizInstalled()) {
                String pngFile = outputDirectory + method.getName() + ".png";
                boolean success = generatePngFromDot(dotFile, pngFile);
                if (!success) {
                    System.out.println("Failed to create PNG from DOT");
                }
            } else {
                System.out.println("Graphviz is not installed or not in PATH");
            }
        }
    }

    public static void printUnit(int lineno, Body b, Unit u) {
        UnitPrinter up = new NormalUnitPrinter(b);
        u.toString(up);
        String linenostr = String.format("%02d", lineno) + ": ";
        System.out.println(linenostr + up.toString());
    }

    public static void printInfo(SootMethod entryMethod) {
        if (!entryMethod.isPhantom() && entryMethod.isConcrete()) {
            Body body = entryMethod.retrieveActiveBody();

            int lineno = 0;
            for (Unit u : body.getUnits()) {
                if (!(u instanceof Stmt)) {
                    continue;
                }
                printUnit(lineno, body, u);
                lineno++;
            }
        }
    }
}