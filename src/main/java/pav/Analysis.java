package pav;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

import soot.Body;
import soot.Scene;
import soot.SootClass;
import soot.SootMethod;
import soot.Unit;
import soot.jimple.Stmt;
import soot.jimple.IfStmt;
import soot.options.Options;
import soot.toolkits.graph.BriefUnitGraph; 
import soot.toolkits.graph.UnitGraph;

public class Analysis extends Base {

    public static void doAnalysis(SootMethod targetMethod, List<SootMethod> targetClassMethods) {
        if (!targetMethod.isConcrete()) return;

        // Retrieve the method body (Jimple IR)
        Body body = targetMethod.retrieveActiveBody();
        
        // Construct Control Flow Graph (CFG).
        // We use BriefUnitGraph to ignore exceptional control flow edges (try-catch blocks)
        // as per the project requirements.
        UnitGraph cfg = new BriefUnitGraph(body);
        
        // 1. Map Units to Indices for "newXX" generation and output sorting
        // This ensures distinct naming for allocation sites based on their line number (ID).
        Map<Unit, Integer> unitIndices = new HashMap<>();
        int index = 0;
        for (Unit u : body.getUnits()) {
            unitIndices.put(u, index++);
        }

        // 2. Initialize Dataflow Facts
        // 'inMap' stores the dataflow fact (Lattice Element) associated with each program point (Unit).
        // Specifically, inMap.get(u) represents the IN-state (d_N) at the program point `u`.
        Map<Unit, LatticeElement> inMap = new HashMap<>();
        
        // Initialize all program points to Bottom (Empty Set).
        // This effectively sets d_N = Bottom for all N, which is the starting state for the iteration.
        for (Unit u : body.getUnits()) {
            inMap.put(u, new PointsToLattice(unitIndices));
        }

        // 3. Worklist Algorithm for Kildall's Algorithm
        // ----------------------------------------------------
        // We use a Queue for the worklist to ensure fair processing order (FIFO).
        // We also use a Set (worklistSet) for O(1) lookups to avoid adding duplicate nodes to the queue.
        
        // Step A: "Mark all points".
        // Initially, every unit is added to the worklist because we need to propagate 
        // the initial facts (and any subsequent updates) through the entire graph.
        Queue<Unit> worklist = new LinkedList<>(body.getUnits());
        Set<Unit> worklistSet = new HashSet<>(body.getUnits());

        // For File 2 (Full Output): We log the state of each unit as it is processed 
        // to show the evolution of the dataflow facts.
        StringBuilder fullOutputLog = new StringBuilder();

        while (!worklist.isEmpty()) {
            // Step B: "Choose a marked point M and unmark it."
            Unit m = worklist.poll();
            worklistSet.remove(m); 

            // Get current known value at M (d_M)
            LatticeElement dM = inMap.get(m);

            // Log the processing state for debugging/trace requirements
            fullOutputLog.append("Processing Unit: ").append(unitIndices.get(m)).append("\n");
            appendFactsToLog(fullOutputLog, dM, targetMethod, unitIndices.get(m));
            fullOutputLog.append("\n");

            // Step C: "Propagate to successor points."
            
            // First, calculate the Transfer Function for Node M itself: out_M = f_M(d_M).
            // This computes the effect of the statement at M (e.g., assignment x = new T(), store x.f = y).
            // This is the "Intra-statement" flow.
            LatticeElement outM;
            if (m instanceof Stmt) {
                outM = dM.tf_assign((Stmt) m);
            } else {
                outM = dM; // Identity transfer for non-statement units
            }

            // Iterate over all successors N of M to "propagate" the result.
            for (Unit n : cfg.getSuccsOf(m)) {
                
                // Calculate Edge-Specific Transfer: edgeFact = f_MN(out_M)
                // This handles flow-sensitive logic for conditional edges (e.g., if (x == y)).
                // If the edge is a specific branch, the facts are refined (e.g., intersection or pruning).
                LatticeElement edgeFact = outM;

                if (m instanceof IfStmt) {
                    IfStmt ifStmt = (IfStmt) m;
                    // Check if successor N is the target of the jump (True Branch)
                    if (n.equals(ifStmt.getTarget())) {
                        edgeFact = outM.tf_cond(true, ifStmt);
                    } else {
                        // If N is the fallthrough successor, it represents the False Branch
                        edgeFact = outM.tf_cond(false, ifStmt);
                    }
                }

                // Step D: Update Successor N
                // New Value at N = (Old Value at N) JOIN (Incoming Fact from M)
                // d_N = d_N U f_MN(d_M)
                // This accumulates information flowing into N from all its predecessors.
                LatticeElement oldDN = inMap.get(n);
                LatticeElement newDN = oldDN.join_op(edgeFact);

                // Step E: "Mark N if new value strictly dominates old value."
                // In our monotonicity context, if the value changed, we must re-process N
                // because N's output might now change, affecting N's successors.
                if (!newDN.equals(oldDN)) {
                    inMap.put(n, newDN);
                    
                    if (!worklistSet.contains(n)) {
                        worklist.add(n);
                        worklistSet.add(n);
                    }
                }
            }
        }

        // 4. Generate Output Files
        String className = targetMethod.getDeclaringClass().getName();
        String methodName = targetMethod.getName();
        String filePrefix = className + "." + methodName;
        
        // Generate Final Output (File 1: .output.txt) - Only final stable states
        generateFinalOutput(filePrefix + ".output.txt", inMap, targetMethod, unitIndices, className);

        // Generate Full Output (File 2: .fulloutput.txt) - Trace of the algorithm
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePrefix + ".fulloutput.txt"))) {
            writer.print(fullOutputLog.toString());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void appendFactsToLog(StringBuilder sb, LatticeElement le, SootMethod method, int unitIdx) {
        PointsToLattice ptl = (PointsToLattice) le;
        Set<ResultTuple> data = new HashSet<>();
        
        for (Map.Entry<String, TreeSet<String>> entry : ptl.getMap().entrySet()) {
            List<String> vals = new ArrayList<>(entry.getValue());
            data.add(new ResultTuple(
                method.getDeclaringClass().getName() + "." + method.getName(),
                getProgramPointName(unitIdx),
                entry.getKey(),
                vals
            ));
        }
        
        String[] lines = formatOutputData(data);
        for (String line : lines) {
            sb.append(line).append("\n");
        }
    }

    private static void generateFinalOutput(String filename, Map<Unit, LatticeElement> inMap, 
                                          SootMethod method, Map<Unit, Integer> unitIndices, String className) {
        Set<ResultTuple> allData = new HashSet<>();

        for (Map.Entry<Unit, LatticeElement> entry : inMap.entrySet()) {
            Unit u = entry.getKey();
            int idx = unitIndices.get(u);
            PointsToLattice ptl = (PointsToLattice) entry.getValue();

            for (Map.Entry<String, TreeSet<String>> fact : ptl.getMap().entrySet()) {
                List<String> sortedVals = new ArrayList<>(fact.getValue());
                // Create ResultTuple(MethodName, "inXX", varName, valueList)
                allData.add(new ResultTuple(
                    className + "." + method.getName(),
                    getProgramPointName(idx),
                    fact.getKey(),
                    sortedVals
                ));
            }
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            String[] lines = formatOutputData(allData);
            for (String line : lines) {
                writer.println(line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws Exception {
        String targetDirectory, mClass, tClass;
        if (args.length == 0) {
            targetDirectory = "target/classes/test/";
            mClass = "Test";
            tClass = "Test";
        } else if (args.length == 3) {
            targetDirectory = args[0];
            mClass = args[1];
            tClass = args[2];
        } else {
            throw new IllegalArgumentException("Expected 0 or 3 args");
        }

        List<String> procDir = new ArrayList<>();
        procDir.add(targetDirectory);

        soot.G.reset();
        Options.v().set_process_dir(procDir);
        Options.v().set_src_prec(Options.src_prec_only_class);
        Options.v().set_whole_program(true);
        Options.v().set_allow_phantom_refs(true);
        Options.v().set_output_format(Options.output_format_none);
        Options.v().set_keep_line_number(true);
        Options.v().setPhaseOption("cg.spark", "verbose:false");

        Scene.v().loadNecessaryClasses();

        SootClass entryClass = Scene.v().getSootClass(mClass);
        SootMethod entryMethod = entryClass.getMethodByName("main");
        SootClass targetClass = Scene.v().getSootClass(tClass);

        Options.v().set_main_class(mClass);
        Scene.v().setEntryPoints(Collections.singletonList(entryMethod));

        for (SootMethod method : targetClass.getMethods()) {
            if (method.getName().equals("<init>")) continue;
            
            System.out.println("Analyzing method: " + method.getName());

            // Helper to print Jimple lines for debugging which lines correspond to which ID
            printInfo(method); 
            
            // Draw CFG
            drawMethodDependenceGraph(method);
            
            // Run Points-to Analysis
            doAnalysis(method, targetClass.getMethods());
        }
    }
}