package pav;

import java.util.*;
import soot.Unit;
import soot.Value;
import soot.Local;
import soot.jimple.*;
import soot.RefType;
import soot.ArrayType;
import soot.NullType;

/*
 PointsToLattice: a simple flow-sensitive points-to lattice for local variables
 and abstract heap fields. The lattice state is represented by pointsToMap which
 maps variable/field keys (Strings) to sets of abstract objects (Strings like "new01").
 This file only adds comments; the code logic is unchanged.
*/
public class PointsToLattice implements LatticeElement {

    // Map: Variable/Field -> Set of Abstract Objects (Strings like "new01")
    private HashMap<String, TreeSet<String>> pointsToMap;
    // Mapping from units (statements) to unique indices used for naming allocation sites
    private Map<Unit, Integer> unitIndices;

    // Public constructor: create an empty lattice state with access to unit indices
    public PointsToLattice(Map<Unit, Integer> indices) {
        this.pointsToMap = new HashMap<>();
        this.unitIndices = indices;
    }

    // Private constructor used for copying with an already-built map
    private PointsToLattice(HashMap<String, TreeSet<String>> map, Map<Unit, Integer> indices) {
        this.pointsToMap = map;
        this.unitIndices = indices;
    }

    // Expose the internal map (read-only semantics not enforced)
    public Map<String, TreeSet<String>> getMap() {
        return this.pointsToMap;
    }

    // Create a deep copy of this lattice element (copies the map and each TreeSet)
    private PointsToLattice deepCopy() {
        HashMap<String, TreeSet<String>> newMap = new HashMap<>();
        for (Map.Entry<String, TreeSet<String>> entry : this.pointsToMap.entrySet()) {
            newMap.put(entry.getKey(), new TreeSet<>(entry.getValue()));
        }
        return new PointsToLattice(newMap, this.unitIndices);
    }

    // Join operation: union points-to sets for each key
    @Override
    public LatticeElement join_op(LatticeElement r) {
        PointsToLattice other = (PointsToLattice) r;
        PointsToLattice result = this.deepCopy();

        for (Map.Entry<String, TreeSet<String>> entry : other.pointsToMap.entrySet()) {
            String key = entry.getKey();
            TreeSet<String> otherSet = entry.getValue();

            if (!result.pointsToMap.containsKey(key)) {
                result.pointsToMap.put(key, new TreeSet<>(otherSet));
            } else {
                result.pointsToMap.get(key).addAll(otherSet);
            }
        }
        return result;
    }

    // Equality check between lattice elements (structural equality of maps)
    @Override
    public boolean equals(LatticeElement r) {
        if (!(r instanceof PointsToLattice)) return false;
        PointsToLattice other = (PointsToLattice) r;
        return this.pointsToMap.equals(other.pointsToMap);
    }

    // Transfer function for conditional statements. Only handles if-statements
    // and specifically equality/inequality expressions between locals and null.
    @Override
    public LatticeElement tf_cond(boolean branch, Stmt st) {
        if (!(st instanceof IfStmt)) {
            return this.deepCopy();
        }

        IfStmt ifStmt = (IfStmt) st;
        Value cond = ifStmt.getCondition();

        if (cond instanceof EqExpr) {
            // If condition is equality, pass mustEqual = branch (true/false)
            return handleEquality((EqExpr) cond, branch);
        } else if (cond instanceof NeExpr) {
            // Inequality: invert the branch sense for handling
            return handleEquality((NeExpr) cond, !branch);
        }

        return this.deepCopy();
    }

    // Handle equality/inequality binary expressions. The boolean mustEqual indicates
    // whether we are on the path where the two operands must be equal.
    private LatticeElement handleEquality(BinopExpr expr, boolean mustEqual) {
        Value op1 = expr.getOp1();
        Value op2 = expr.getOp2();

        // Only handle comparisons involving locals or null constants
        if (!(op1 instanceof Local) && !(op1 instanceof NullConstant)) return this.deepCopy();
        if (!(op2 instanceof Local) && !(op2 instanceof NullConstant)) return this.deepCopy();

        PointsToLattice result = this.deepCopy();
        
        TreeSet<String> s1 = getSet(result, op1);
        TreeSet<String> s2 = getSet(result, op2);

        if (mustEqual) {
            // True branch: both operands must point to a common object -> intersection
            TreeSet<String> intersection = new TreeSet<>(s1);
            intersection.retainAll(s2);

            // If intersection is empty, the branch is infeasible -> return Bottom (empty map)
            if (intersection.isEmpty()) {
                return new PointsToLattice(this.unitIndices); // Bottom
            }

            // Strongly update both operands to the intersection
            updateSet(result, op1, intersection);
            updateSet(result, op2, intersection);
        } else {
            // False branch: current implementation only performs null-pruning 
            // If one side is definitely null and the other is definitely null,
            // x != y is impossible -> Bottom. Otherwise remove null from the other.
            boolean s1IsNull = s1.size() == 1 && s1.contains("null");
            boolean s2IsNull = s2.size() == 1 && s2.contains("null");

            if (s1IsNull && s2IsNull) {
                return new PointsToLattice(this.unitIndices); // Bottom
            } else if (s1IsNull) {
                TreeSet<String> newS2 = new TreeSet<>(s2);
                if (newS2.remove("null") && !newS2.isEmpty()) {
                    updateSet(result, op2, newS2);
                }
            } else if (s2IsNull) {
                TreeSet<String> newS1 = new TreeSet<>(s1);
                if (newS1.remove("null") && !newS1.isEmpty()) {
                    updateSet(result, op1, newS1);
                }
            }
        }
        return result;
    }

    // Helper: get the points-to set for a value in the given PointsToLattice.
    // For NullConstant, return the singleton {"null"}. For unknown locals return empty set.
    private TreeSet<String> getSet(PointsToLattice ptl, Value v) {
        if (v instanceof NullConstant) {
            TreeSet<String> s = new TreeSet<>();
            s.add("null");
            return s;
        }
        if (v instanceof Local) {
            String name = v.toString();
            if (ptl.pointsToMap.containsKey(name)) {
                return ptl.pointsToMap.get(name);
            }
        }
        return new TreeSet<>();
    }

    // Helper: update the map for a local value with a new set (strong update).
    private void updateSet(PointsToLattice ptl, Value v, TreeSet<String> newSet) {
        if (v instanceof Local) {
            ptl.pointsToMap.put(v.toString(), newSet);
        }
    }

    // Transfer function for assignments. Handles allocation, copy, null,
    // loads (x = y.f) and stores (x.f = y) with appropriate strong/weak updates.
    @Override
    public LatticeElement tf_assign(Stmt st) {
        if (!(st instanceof AssignStmt)) {
            return this.deepCopy();
        }

        PointsToLattice result = this.deepCopy();
        AssignStmt ast = (AssignStmt) st;
        Value leftOp = ast.getLeftOp();
        Value rightOp = ast.getRightOp();

        // Only consider pointer-typed assignments
        if (!isPointer(leftOp.getType())) {
            return result; 
        }

        // Case 1: x = new T() OR array/newinvoke allocation
        if (rightOp instanceof NewExpr || rightOp instanceof NewArrayExpr || rightOp instanceof InvokeExpr) {
            if (leftOp instanceof Local) {
                String var = leftOp.toString();
                // Create allocation site name using the unit index
                String allocSite = "new" + String.format("%02d", unitIndices.get(st));
                TreeSet<String> newSet = new TreeSet<>();
                newSet.add(allocSite);
                // Strong update: overwrite lhs with singleton {allocSite}
                result.pointsToMap.put(var, newSet);
            }
        }
        // Case 2: x = y (copy)
        else if (rightOp instanceof Local && leftOp instanceof Local) {
            String lhs = leftOp.toString();
            String rhs = rightOp.toString();
            TreeSet<String> rhsSet = result.pointsToMap.get(rhs);
            if (rhsSet != null) {
                // Strong update: copy rhs set to lhs
                result.pointsToMap.put(lhs, new TreeSet<>(rhsSet));
            } else {
                // If rhs has no info, remove lhs entry (be conservative / unknown)
                result.pointsToMap.remove(lhs);
            }
        }
        // Case 3: x = null
        else if (rightOp instanceof NullConstant && leftOp instanceof Local) {
            String lhs = leftOp.toString();
            TreeSet<String> nullSet = new TreeSet<>();
            nullSet.add("null");
            result.pointsToMap.put(lhs, nullSet);
        }
        // Case 4: x = y.f (Load) 
        else if (rightOp instanceof InstanceFieldRef && leftOp instanceof Local) {
            String lhs = leftOp.toString();
            InstanceFieldRef fieldRef = (InstanceFieldRef) rightOp;
            String baseVar = fieldRef.getBase().toString();
            String fieldName = fieldRef.getField().getName();
            
            TreeSet<String> baseObjects = result.pointsToMap.get(baseVar);

            // Dereference check: if base is unknown/null-only, the load is infeasible -> Bottom
            if (baseObjects == null || (baseObjects.size() == 1 && baseObjects.contains("null"))) {
                return new PointsToLattice(this.unitIndices); // Bottom
            }

            // Collect all targets from the abstract fields of each possible base object
            TreeSet<String> newLhsSet = new TreeSet<>();
            for (String obj : baseObjects) {
                if (obj.equals("null")) continue;
                String fieldKey = obj + "." + fieldName;
                TreeSet<String> pointedTo = result.pointsToMap.get(fieldKey);
                if (pointedTo != null) {
                    newLhsSet.addAll(pointedTo);
                }
            }
            
            // Strong update: overwrite lhs with the collected set (or remove if empty)
            if (newLhsSet.isEmpty()) {
                result.pointsToMap.remove(lhs);
            } else {
                result.pointsToMap.put(lhs, newLhsSet);
            }
        }
        // Case 5: x.f = y (Store) 
        else if (leftOp instanceof InstanceFieldRef && (rightOp instanceof Local || rightOp instanceof NullConstant)) {
            InstanceFieldRef fieldRef = (InstanceFieldRef) leftOp;
            String baseVar = fieldRef.getBase().toString();
            String fieldName = fieldRef.getField().getName();
            
            TreeSet<String> baseObjects = result.pointsToMap.get(baseVar);

            // Dereference check: if base is unknown/null-only, store is infeasible -> Bottom
            if (baseObjects == null || (baseObjects.size() == 1 && baseObjects.contains("null"))) {
                return new PointsToLattice(this.unitIndices); // Bottom
            }

            // Determine the set of values to write to the abstract fields
            TreeSet<String> valuesToAssign = new TreeSet<>();
            if (rightOp instanceof NullConstant) {
                valuesToAssign.add("null");
            } else {
                TreeSet<String> rhsSet = result.pointsToMap.get(rightOp.toString());
                if (rhsSet != null) valuesToAssign.addAll(rhsSet);
            }

            // Weak update: for each possible base object, union the values into obj.field
            if (!valuesToAssign.isEmpty()) {
                for (String obj : baseObjects) {
                    if (obj.equals("null")) continue;
                    String fieldKey = obj + "." + fieldName;
                    if (!result.pointsToMap.containsKey(fieldKey)) {
                        result.pointsToMap.put(fieldKey, new TreeSet<>());
                    }
                    result.pointsToMap.get(fieldKey).addAll(valuesToAssign);
                }
            }
        }

        return result;
    }

    // Determine whether a type should be treated as a pointer/reference (including arrays and null)
    private boolean isPointer(soot.Type t) {
        return (t instanceof RefType) || (t instanceof ArrayType) || (t instanceof NullType);
    }
}