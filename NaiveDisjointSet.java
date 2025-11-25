import java.util.*;

public class NaiveDisjointSet<T> {
    HashMap<T, T> parentMap = new HashMap<>();
    HashMap<T, Integer> rankMap = new HashMap<>();

    void add(T element) {
        parentMap.put(element, element);
        rankMap.put(element, 0);
    }

    T find(T a) {
        T parent = parentMap.get(a);
        if (!parent.equals(a)) {
            T rep = find(parent);
            parentMap.put(a, rep);
            return rep;
        }
        return parent;
    }

    // union by rank
    void union(T a, T b) {
        T repA = find(a);
        T repB = find(b);

        if (!(repA.equals(repB))) {
            int rankA = rankMap.get(repA);
            int rankB = rankMap.get(repB);

            if (rankA < rankB) {
                parentMap.put(repA, repB);
            }
            else if (rankA > rankB) {
                parentMap.put(repB, repA);
            }
            else {
                parentMap.put(repB, repA);
                rankMap.put(repA, rankA + 1);
            }
        }
    }
}
