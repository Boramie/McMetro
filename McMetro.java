import java.util.*;

public class McMetro {
    // Helper class: edge to build graph for max passengers
    private class Edge {
        Track track;
        int capacity;
        int flow;
        Edge backEdge;

        private Edge(Track track, int capacity) {
            this.track = track;
            this.capacity = capacity;
            this.flow = 0;
        }

        private int getResidual() {
            int residual = this.capacity - this.flow;
            return residual;
        }
    }

    // Helper class: trie for passenger names
    private class TrieNode {
        HashMap<Character, TrieNode> children = new HashMap<>();
        boolean isName = false;
    }

    protected Track[] tracks;
    protected HashMap<BuildingID, Building> buildingTable = new HashMap<>();
    private Map<BuildingID, List<Edge>> adjList = new HashMap<>();
    private TrieNode root;

    // You may initialize anything you need in the constructor
    McMetro(Track[] tracks, Building[] buildings) {
        // no tracks, empty list
        if (tracks == null) {
            this.tracks = new Track[0];
        }
        else {
            this.tracks = tracks;
        }

        // Populate buildings table
        for (Building building : buildings) {
            buildingTable.putIfAbsent(building.id(), building);
        }

        // populate adjacency list
        if (this.tracks.length > 0) {
            for (Track track: this.tracks) {
                BuildingID start = track.startBuildingId();
                BuildingID end = track.endBuildingId();

                // add forward and back edges
                Edge fwd = new Edge(track, track.capacity());
                Edge back = new Edge(track, 0);

                fwd.backEdge = back;
                back.backEdge = fwd;

                adjList.computeIfAbsent(start, b -> new ArrayList<>()).add(fwd);
                adjList.computeIfAbsent(end, b -> new ArrayList<>()).add(back);
            }
        }

        root = new TrieNode();
    }

    // Helper method: BFS to find paths and get bottleneck
    // Source: https://github.com/isabek/isabek.github.io/blob/master/js/max-flow.js
    private int bfsFlow(BuildingID start, BuildingID end,
                        Map<BuildingID, Edge> parent) {
        Queue<BuildingID> queue = new ArrayDeque<>();
        Set<BuildingID> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            BuildingID current = queue.poll();

            if (current.equals(end)) {
                // find bottleneck
                int bottleneck = Integer.MAX_VALUE;
                current = end;

                while (!current.equals(start)) {
                    Edge edge = parent.get(current);
                    bottleneck = Math.min(bottleneck, edge.getResidual());
                    current = edge.track.startBuildingId(); // backtrack
                }
                return bottleneck;
            }

            // explore neighbours
            if (adjList.containsKey(current)) {
                List<Edge> edges = adjList.get(current);
                for (Edge edge: edges) {
                    BuildingID neighbour = edge.track.endBuildingId();

                    // visit unvisited and positive residual neighbour
                    if (!visited.contains(neighbour) && edge.getResidual() > 0) {
                        queue.add(neighbour);
                        visited.add(neighbour);
                        parent.put(neighbour, edge);
                    }
                }
            }
        }
        // no path
        return 0;
    }

    // Helper method: find maximum flow
    // Source: https://github.com/isabek/isabek.github.io/blob/master/js/max-flow.js
    private int getMaxFlow(BuildingID start, BuildingID end) {
        Map<BuildingID, Edge> parent = new HashMap<>();
        int maxFlow = 0;

        // augment path
        while (true) {
            int currFlow = bfsFlow(start, end, parent);
            if (currFlow == 0) {
                break;
            }

            // update flows
            BuildingID current = end;
            while (!current.equals(start)) {
                Edge edge = parent.get(current);
                edge.flow += currFlow;
                edge.backEdge.flow -= currFlow;

                current = edge.track.startBuildingId(); // backtrack
            }
            maxFlow += currFlow;
        }
        return maxFlow;
    }

    // Maximum number of passengers that can be transported from start to end
    int maxPassengers(BuildingID start, BuildingID end) {
        // Edmonds-Karp
        int maxFlow = getMaxFlow(start, end);
        int startCapacity = buildingTable.get(start).occupants();
        int endCapacity = buildingTable.get(end).occupants();

        int maxPassengers = Math.min(Math.min(startCapacity, endCapacity),
                maxFlow);
        return maxPassengers;
    }

    // Helper method: track goodness for best metro system
    private double getTrackGoodness(Track track) {
        Building start = buildingTable.get(track.startBuildingId());
        Building end = buildingTable.get(track.endBuildingId());

        if (start == null || end == null) {
            return 0.0;
        }

        int capacity = track.capacity();
        int startCapacity = start.occupants();
        int endCapacity = end.occupants();

        double goodness = Math.min(Math.min(startCapacity, endCapacity),
                capacity);
        goodness = Math.floor(goodness / track.cost());
        return goodness;
    }

    // Returns a list of trackIDs that connect to every building maximizing
    // total network capacity taking cost into account
    TrackID[] bestMetroSystem() {
        // no tracks, return empty list
        if (tracks == null || tracks.length == 0) {
            return new TrackID[0];
        }

        // sort tracks by decreasing goodness
        Arrays.sort(tracks, Comparator.comparingDouble(this::getTrackGoodness).reversed());

        // initialize disjoint set
        NaiveDisjointSet<BuildingID> network = new NaiveDisjointSet<>();
        for (BuildingID building: buildingTable.keySet()) {
            network.add(building);
        }

        // Kruskal: find maximum spanning tree (merge tracks)
        ArrayList<TrackID> metroSystem = new ArrayList<>();
        for (Track track: tracks) {
            BuildingID start = track.startBuildingId();
            BuildingID end = track.endBuildingId();

            // add if no cycle
            if (!network.find(start).equals(network.find(end))) {
                network.union(start, end);
                metroSystem.add(track.id());
            }
        }
        return metroSystem.toArray(new TrackID[0]);
    }

    // Adds a passenger to the system
    // Source: https://www.youtube.com/watch?v=7D49ZMuWd1o&ab_channel=EricProgramming
    void addPassenger(String name) {
        TrieNode current = root;
        name = name.toLowerCase();

        // populate tree
        for (char c: name.toCharArray()) {
            current.children.putIfAbsent(c, new TrieNode());
            current = current.children.get(c);
        }

        // reach end of name
        current.isName = true;
    }

    // Do not change this
    void addPassengers(String[] names) {
        for (String s : names) {
            addPassenger(s);
        }
    }

    // Helper method: collect all names with same prefix
    private void getPassengerNames(TrieNode node, StringBuilder firstLetters,
                                   ArrayList<String> passengerList) {
        if (node.isName) {
            passengerList.add(firstLetters.toString());
        }

        for (Character c: node.children.keySet()) {
            firstLetters.append(c); // add next letter in name
            getPassengerNames(node.children.get(c), firstLetters, passengerList);
            firstLetters.deleteCharAt(firstLetters.length() - 1); // backtrack
        }
    }

    // Returns all passengers in the system whose names start with firstLetters
    // Source: https://www.youtube.com/watch?v=7D49ZMuWd1o&ab_channel=EricProgramming
    ArrayList<String> searchForPassengers(String firstLetters) {
        TrieNode current = root;
        firstLetters = firstLetters.toLowerCase();
        ArrayList<String> passengerList = new ArrayList<>();
        ArrayList<String> finalPassengerList = new ArrayList<>();

        // find prefix
        for (char c: firstLetters.toCharArray()) {
            current = current.children.get(c);
            if (current == null) { // does not exist
                return passengerList;
            }
        }

        // current: last letter of prefix
        // collect all names with prefix
        getPassengerNames(current, new StringBuilder(firstLetters), passengerList);

        // capitalize and sort alphabetically
        for (String name: passengerList) {
            name = name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
            finalPassengerList.add(name);
        }
        Collections.sort(finalPassengerList);

        return finalPassengerList;
    }

    // Return how many ticket checkers will be hired
    static int hireTicketCheckers(int[][] schedule) {
        int maxTicketCheckers = 0;

        // sort intervals by end time
        Arrays.sort(schedule, (a, b) -> Integer.compare(a[1], b[1]));
        int lastEnd = Integer.MIN_VALUE;

        for (int[] interval: schedule) {
            if (interval[0] >= lastEnd) {
                maxTicketCheckers++;
                lastEnd = interval[1];
            }
        }
        return maxTicketCheckers;
    }
}
