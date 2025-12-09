#!/usr/bin/env python3

def normalize(line):
    return " ".join(line.strip().split())

def parse_block(text):
    lines = [line.rstrip() for line in text.splitlines() if line.strip()]
    return [(i + 1, line, normalize(line)) for i, line in enumerate(lines)]

def compare():
    print("=== Paste FIRST output, then press Enter twice ===\n")
    block1 = ""
    while True:
        try:
            line = input()
        except EOFError:
            break
        if line == "" and block1.endswith("\n\n"):
            block1 = block1.rstrip("\n")
            break
        block1 += line + "\n"

    print("\n=== Paste SECOND output, then press Enter twice ===\n")
    block2 = ""
    empty_count = 0
    while True:
        try:
            line = input()
        except EOFError:
            break
        if line == "":
            empty_count += 1
            if empty_count == 2:
                break
        else:
            empty_count = 0
        block2 += line + "\n"
    block2 = block2.rstrip("\n")

    lines1 = parse_block(block1)
    lines2 = parse_block(block2)

    print(f"\nRun 1: {len(lines1)} lines")
    print(f"Run 2: {len(lines2)} lines\n")

    if len(lines1) != len(lines2):
        print("VIOLATION: Different number of lines!\n")
    else:
        diffs = []
        for (n1, orig1, norm1), (n2, orig2, norm2) in zip(lines1, lines2):
            if norm1 != norm2:
                diffs.append((n1, orig1, orig2))

        if not diffs:
            print("🎉 No violations → The two runs are IDENTICAL")
            return

        print(f"Found {len(diffs)} violation(s):\n")
        for num, r1, r2 in diffs:
            print(f"Line {num}:")
            print(f"   Run1 → {r1}")
            print(f"   Run2 → {r2}\n")
        return

    # If line count differs, show first mismatch or extra lines
    min_len = min(len(lines1), len(lines2))
    for i in range(min_len):
        if lines1[i][2] != lines2[i][2]:
            num = lines1[i][0]
            print(f"First difference at line {num}:")
            print(f"   Run1 → {lines1[i][1]}")
            print(f"   Run2 → {lines2[i][1]}\n")
            break
    else:
        i = min_len
        if len(lines1) > len(lines2):
            print(f"Run1 has extra lines starting from line {lines1[i][0]}")
        else:
            print(f"Run2 has extra lines starting from line {lines2[i][0]}")

if __name__ == "__main__":
    compare()