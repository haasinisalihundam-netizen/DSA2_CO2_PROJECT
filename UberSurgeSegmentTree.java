/**
 * Uber Bengaluru – Surge Multiplier on Geofenced Zones
 *
 * City divided into n = 16 zones, indexed 0..15, initial multiplier 1.0.
 * Two operations:
 *   - update [l, r] += delta  (range add, lazy segment tree)
 *   - query  max  [l, r]      (range max)
 *
 * This program covers:
 * (a) A full trace of the segment tree state after each operation,
 *     showing which internal nodes receive a lazy marker, which have
 *     their max value updated immediately, and the visited nodes + answer
 *     for each query.
 * (b) The completed updateRange() method, plus the worst‑case number of
 *     visited internal nodes per operation.
 * (c) An explanation of why a Fenwick tree (BIT) and a sparse table are
 *     unsuitable for this workload.
 */
public class UberSurgeSegmentTree {

    // ==================== Segment Tree with Lazy Propagation ====================
    static class SegTreeLazy {
        int n;
        double[] tree;   // max value in the segment
        double[] lazy;   // pending addition for the whole segment

        SegTreeLazy(int n) {
            this.n = n;
            // Allocate 4*n cells for a complete binary tree (node index 1-based)
            tree = new double[4 * n];
            lazy = new double[4 * n];
            build(1, 0, n - 1);
        }

        // Initialise all leaves to 1.0, internal nodes to max of children
        private void build(int node, int lo, int hi) {
            if (lo == hi) {
                tree[node] = 1.0;
            } else {
                int mid = (lo + hi) / 2;
                build(2 * node, lo, mid);
                build(2 * node + 1, mid + 1, hi);
                tree[node] = Math.max(tree[2 * node], tree[2 * node + 1]);
            }
        }

        // Push pending lazy addition down to children (as given in the problem)
        void pushDown(int node) {
            if (lazy[node] != 0.0) {
                tree[2 * node]     += lazy[node];
                lazy[2 * node]     += lazy[node];
                tree[2 * node + 1] += lazy[node];
                lazy[2 * node + 1] += lazy[node];
                lazy[node] = 0.0;
            }
        }

        // ---------- PART (b) : updateRange (range add) ----------
        /**
         * Adds `delta` to every element in the closed interval [l, r].
         * Current node covers segment [lo, hi].
         *
         * Worst‑case nodes visited per operation: O(log n).
         * At each level the recursion can touch at most 4 partial‑overlap nodes;
         * the rest are full‑overlap (lazy mark) or no‑overlap (immediate return).
         * For n = 16, log₂(16) = 4 levels, so ≤ 4 × 4 = 16 internal nodes visited.
         */
        void updateRange(int node, int lo, int hi, int l, int r, double delta) {
            // 1. No overlap – nothing to do
            if (r < lo || l > hi) return;

            // 2. Total overlap – apply lazy and return (no further recursion needed)
            if (l <= lo && hi <= r) {
                tree[node] += delta;
                lazy[node] += delta;
                return;
            }

            // 3. Partial overlap – push down any pending lazy, recurse both halves, then update max
            pushDown(node);
            int mid = (lo + hi) / 2;
            updateRange(2 * node, lo, mid, l, r, delta);
            updateRange(2 * node + 1, mid + 1, hi, l, r, delta);
            tree[node] = Math.max(tree[2 * node], tree[2 * node + 1]);
        }

        // ---------- Query max in [l, r] with detailed visit trace ----------
        double queryMax(int node, int lo, int hi, int l, int r, int depth) {
            String indent = "  ".repeat(depth);
            System.out.print(indent + "visit node " + node + " [" + lo + ", " + hi + "]");

            // No overlap
            if (r < lo || l > hi) {
                System.out.println(" -> NO overlap, return -inf");
                return Double.NEGATIVE_INFINITY;
            }

            // Total overlap – answer directly from tree[node] (no pushDown needed because
            // the value stored is already correct for the whole segment after lazy updates)
            if (l <= lo && hi <= r) {
                System.out.println(" -> FULL cover, max = " + tree[node]);
                return tree[node];
            }

            // Partial overlap – push down lazy, combine results from children
            pushDown(node);
            int mid = (lo + hi) / 2;
            double left  = queryMax(2 * node, lo, mid, l, r, depth + 1);
            double right = queryMax(2 * node + 1, mid + 1, hi, l, r, depth + 1);
            double res = Math.max(left, right);
            System.out.println(indent + "node " + node + " combine -> max = " + res);
            return res;
        }

        // Helper to perform a query and print the result
        double queryWithTrace(int l, int r) {
            System.out.println("\n>>> Query max [" + l + ", " + r + "]");
            double ans = queryMax(1, 0, n - 1, l, r, 0);
            System.out.println(">>> Answer = " + ans + "\n");
            return ans;
        }
    }

    // ==================== Utility to print the whole tree ====================
    static void printTree(SegTreeLazy seg, int node, int lo, int hi, int depth) {
        String indent = "  ".repeat(depth);
        System.out.printf("%sNode %2d [%2d, %2d]   max = %5.1f   lazy = %5.1f%n",
                          indent, node, lo, hi, seg.tree[node], seg.lazy[node]);
        if (lo == hi) return;               // leaf reached
        int mid = (lo + hi) / 2;
        printTree(seg, 2 * node, lo, mid, depth + 1);
        printTree(seg, 2 * node + 1, mid + 1, hi, depth + 1);
    }

    static void printTree(SegTreeLazy seg) {
        System.out.println("\n--- Current Segment Tree (max, lazy) ---");
        printTree(seg, 1, 0, seg.n - 1, 0);
        System.out.println();
    }

    // ==================== Main: execute the trace scenario ====================
    public static void main(String[] args) {
        int n = 16;
        SegTreeLazy seg = new SegTreeLazy(n);

        System.out.println("Initial tree (all zones surge = 1.0)");
        printTree(seg);

        // ---------- Operation 1: update [3, 9] += 0.5 (M.G. Road event ends) ----------
        System.out.println("=== Op 1: update [3, 9] += 0.5 ===");
        seg.updateRange(1, 0, n - 1, 3, 9, 0.5);
        printTree(seg);

        // ---------- Operation 2: update [7, 14] += 0.3 (Whitefield IT shift ends) ----------
        System.out.println("=== Op 2: update [7, 14] += 0.3 ===");
        seg.updateRange(1, 0, n - 1, 7, 14, 0.3);
        printTree(seg);

        // ---------- Operation 3: query max [0, 15] ----------
        System.out.println("=== Op 3: query max [0, 15] ===");
        seg.queryWithTrace(0, 15);
        // Query may have pushed lazy markers down; show the resulting tree for completeness
        System.out.println("Tree state after query (lazy may have been pushed down):");
        printTree(seg);

        // ---------- Operation 4: update [2, 6] += 0.7 (cricket stadium emptying) ----------
        System.out.println("=== Op 4: update [2, 6] += 0.7 ===");
        seg.updateRange(1, 0, n - 1, 2, 6, 0.7);
        printTree(seg);

        // ---------- Operation 5: query max [4, 10] ----------
        System.out.println("=== Op 5: query max [4, 10] ===");
        seg.queryWithTrace(4, 10);
        // Final tree state
        System.out.println("Final tree after all operations:");
        printTree(seg);

        // ==================== Part (b) worst-case complexity ====================
        System.out.println("==================================================");
        System.out.println("PART (b) – Worst‑case internal nodes visited");
        System.out.println("Each range update or range max query touches at most");
        System.out.println("4 * ceil(log2(n)) internal nodes.");
        System.out.println("For n = 16: log2(16) = 4  =>  ≤ 4 × 4 = 16 nodes.");
        System.out.println("With ~200 ns per node visit, one operation takes ~3.2 µs,");
        System.out.println("yielding a throughput of >300 K operations per second –");
        System.out.println("more than enough for an 'every few seconds' workload.");
        System.out.println();

        // ==================== Part (c) explanation ====================
        System.out.println("PART (c) – Why Fenwick tree and sparse table are unsuitable");
        System.out.println("--------------------------------------------------------------");
        System.out.println("Fenwick tree (Binary Indexed Tree) supports:");
        System.out.println("  • point update + prefix sum/prefix max (if max is invertible)");
        System.out.println("  • range update + point query (difference‑array trick)");
        System.out.println("It does NOT support range update + range max in O(log n).");
        System.out.println("The reason: ‘max’ is a non‑invertible operation. From prefix");
        System.out.println("maxes you cannot reconstruct the max of an arbitrary interval.");
        System.out.println("To serve our workload, a Fenwick tree would need to be replaced");
        System.out.println("with a segment tree (or similar) that can lazily propagate");
        System.out.println("additions and maintain interval maxima.");
        System.out.println();
        System.out.println("Sparse table is built for static arrays; it answers range‑max");
        System.out.println("queries in O(1) after O(n log n) preprocessing, but it cannot");
        System.out.println("handle updates. Every ‘update’ would require a full rebuild of");
        System.out.println("the O(n log n) table. Even with only occasional updates (every");
        System.out.println("few seconds), the cost is prohibitive for large n (e.g. 10⁴ zones).");
        System.out.println("The segment tree, on the other hand, supports both updates and");
        System.out.println("queries in O(log n) time without rebuilding.");
        System.out.println("==================================================");
    }
}