# **PAV 2025 – Intra-Procedural Points-to Analysis Tool**

This repository implements an **intra-procedural, flow-sensitive, may-points-to analysis** for Java programs using the **Soot** static analysis framework.

The tool computes:

* **Jimple IR**
* **Control-Flow Graphs (CFGs)**
* **Points-to information at every program point**, computed using **Kildall’s fixpoint algorithm**

---

## **1. Objective**

Develop a static tool to compute **intra-procedural may-points-to information** for Java programs.
This requires:

* Building CFGs
* Defining a points-to lattice
* Implementing transfer functions for pointer-related statements
* Running Kildall’s algorithm to compute a least fixpoint

---

## **2. Pre-Requisites**

Ensure your system has:

```bash
Java 21
Maven
Graphviz
```

(Ubuntu example: `sudo apt install openjdk-21-jdk maven graphviz`)

---


## **3. Testcases**

Public testcases are located at:

```
src/main/java/test/Test.java
```

Expected outputs:

```
output/*.output-expected.txt
```

You may add new testcases inside the `Test` class.

---

## **4. Running the Tool**

From the folder containing `pom.xml`, run:

```bash
mvn clean package exec:java -q
```

This will:

* print the **Jimple IR** of methods in `Test`,
* generate **CFG dot files** in `output/`,
* generate PNGs (if Graphviz is installed).

---

# **5. Algorithm**

This project uses **Kildall’s Algorithm**, a classic worklist-based fixpoint algorithm used for monotone data-flow analyses.

---

## **5.1 Overview of Kildall’s Algorithm**

Given:

* a **lattice** with a partial order and join operation,
* **monotone transfer functions**,
* a CFG with program points,

Kildall computes the **least fixpoint** solution to the data-flow equations.

The algorithm ensures:

* **Termination**, because our lattice (points-to lattice) has finite height
* **Soundness**, because every transfer function over-approximates the concrete semantics
* **Precision** up to the limits of a flow-sensitive may-analysis

---

## **5.2 Algorithm Steps (as implemented in `Analysis.java`)**

**1. Initialization**

* Every program point is assigned ⊥ (bottom of the lattice)
* The entry point receives the initial state
* All points are marked for processing

**2. Iterative Propagation**
While there are marked nodes:

For a marked node **M**:

* Unmark **M**
* For each successor **N**:

  1. Compute the new value

     ```
     newValue = oldValue[N] ⊔ transfer(M → N, value[M])
     ```
  2. If `newValue` is strictly larger than `oldValue[N]`, update it and mark **N**

**3. Termination**

* The algorithm stops when no changes occur
* The resulting mapping is the **least fixpoint**

---

# **6. Points-to Analysis**

This section explains the theory behind the lattice and transfer functions implemented in `PointsToLattice.java`.

---

## **6.1 What Points-to Analysis Computes**

For every program point, compute:

```
MayPT(v) = set of variables (or null) that v may point to
```

Example semantics:

* `p = &x` → p may point to {x}
* `p = q` → p may point to anything q may point to
* `x = *p` → x may point to anything pointed to by any target of p
* `*p = y` → any location p may refer to may now point to everything y may point to

This is **flow-sensitive** and **intra-procedural**.

---

## **6.2 The Points-to Lattice**

A state is a map:

```
Var → ℘(Var ∪ {null})
```

### **Ordering**

```
s1 ≤ s2    iff    ∀v. s1(v) ⊆ s2(v)
```

### **Join**

```
(s1 ⊔ s2)(v) = s1(v) ∪ s2(v)
```

This ordering guarantees finite height → fixpoint exists.

---

## **6.3 Transfer Functions (as in `PointsToLattice.java`)**

### Why weak update?

* May-analysis must conservatively assume *all* possible targets are modified.
* Strong update is unsafe when aliasing and malloc is possible.

---

## **6.4 Soundness and Behavior**

* The lattice over-approximates all concrete states.
* Transfer functions ensure safe over-approximation.
* Kildall’s algorithm computes the least safe over-approximation.

---

# **7. Python Output Comparator**

A script `compare_outputs.py` is provided to verify your implementation.

---

## **7.1 Purpose**

Compares your generated output with the expected output for public testcases.

---

## **7.2 Usage**

Run:

```bash
python3 compare_outputs.py your_output.txt expected_output.txt
```

---

## **7.3 What the Script Does**

* Reads both files line-by-line
* Normalizes whitespace
* Reports:

  * first differing line, or
  * success if files match exactly

This ensures:

* your CFG node ordering,
* your points-to information,
* and your printed format

match the expected solution.

---