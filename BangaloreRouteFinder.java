import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class BangaloreRouteFinder extends JPanel {

    static class Node {
        String name;
        double lat, lon;
        List<Edge> edges = new ArrayList<>();
        int x, y;
        Node(String n, double la, double lo, int x, int y) {
            name = n; lat = la; lon = lo; this.x = x; this.y = y;
        }
    }

    static class Edge {
        Node target;
        double distance;
        Edge(Node t, double d) { target = t; distance = d; }
    }

    static class Graph {
        Map<String, Node> nodes = new HashMap<>();
        Node addNode(String n, double la, double lo, int x, int y) {
            Node node = new Node(n, la, lo, x, y);
            nodes.put(n, node);
            return node;
        }
        void addEdge(String a, String b, double km) {
            Node n1 = nodes.get(a), n2 = nodes.get(b);
            if (n1 != null && n2 != null) {
                n1.edges.add(new Edge(n2, km));
                n2.edges.add(new Edge(n1, km));
            }
        }
    }

    private final Graph g = new Graph();
    private List<Node> currentPath = null;
    private String statusText = "";

    public BangaloreRouteFinder() {
        buildGraph();
        setPreferredSize(new Dimension(1200, 800)); // larger map canvas
        setBackground(Color.white);
    }

    private void buildGraph() {
        // Spread out coordinates for clear visualization
        g.addNode("Madavara", 13.0544, 77.4840, 200, 100);
        g.addNode("Yeshwanthpur", 13.0280, 77.5400, 350, 180);
        g.addNode("Hebbal", 13.0350, 77.5970, 550, 150);
        g.addNode("Malleshwaram", 13.0007, 77.5697, 420, 230);
        g.addNode("MG Road", 12.9750, 77.6050, 600, 350);
        g.addNode("Indiranagar", 12.9719, 77.6412, 750, 340);
        g.addNode("Koramangala", 12.9352, 77.6245, 600, 460);
        g.addNode("HSR Layout", 12.9121, 77.6446, 720, 520);
        g.addNode("BTM Layout", 12.9166, 77.6101, 580, 500);
        g.addNode("Banashankari", 12.9184, 77.5735, 460, 520);
        g.addNode("Bannerghatta Road", 12.8885, 77.5993, 600, 580);
        g.addNode("Kanakapura Road", 12.8824, 77.5660, 480, 580);
        g.addNode("Kengeri", 12.9141, 77.4865, 300, 600);
        g.addNode("Marathahalli", 12.9568, 77.7010, 900, 400);
        g.addNode("Whitefield", 12.9698, 77.7499, 1000, 380);
        g.addNode("Electronic City", 12.8390, 77.6770, 850, 650);

        // Connections
        g.addEdge("MG Road", "Indiranagar", 4);
        g.addEdge("Indiranagar", "Marathahalli", 6);
        g.addEdge("Marathahalli", "Whitefield", 8);
        g.addEdge("MG Road", "Koramangala", 6);
        g.addEdge("Koramangala", "HSR Layout", 4);
        g.addEdge("HSR Layout", "Electronic City", 10);
        g.addEdge("Koramangala", "BTM Layout", 3);
        g.addEdge("BTM Layout", "HSR Layout", 2.5);
        g.addEdge("MG Road", "Malleshwaram", 6.5);
        g.addEdge("Malleshwaram", "Yeshwanthpur", 4);
        g.addEdge("Yeshwanthpur", "Hebbal", 5);
        g.addEdge("MG Road", "Hebbal", 9);
        g.addEdge("Indiranagar", "HSR Layout", 5.5);
        g.addEdge("HSR Layout", "Marathahalli", 6.5);
        g.addEdge("Hebbal", "Marathahalli", 19.5);

        // Ring Road (West + South)
        g.addEdge("BTM Layout", "Banashankari", 3.5);
        g.addEdge("Banashankari", "Kanakapura Road", 4);
        g.addEdge("Kanakapura Road", "Kengeri", 10);
        g.addEdge("Kengeri", "Madavara", 14);
        g.addEdge("Madavara", "Yeshwanthpur", 9);

        // NICE Road
        g.addEdge("Electronic City", "Bannerghatta Road", 10);
        g.addEdge("Bannerghatta Road", "Kanakapura Road", 5);
        g.addEdge("Kanakapura Road", "Kengeri", 10);
        g.addEdge("Kengeri", "Madavara", 15);
        g.addEdge("Madavara", "Hebbal", 12);
    }

    // ---------- Algorithms ----------
    private List<Node> bfs(Node start, Node end) {
        Queue<List<Node>> q = new LinkedList<>();
        Set<Node> visited = new HashSet<>();
        q.add(List.of(start));
        while (!q.isEmpty()) {
            List<Node> path = q.poll();
            Node last = path.get(path.size() - 1);
            if (last == end) return path;
            if (!visited.add(last)) continue;
            for (Edge e : last.edges) {
                List<Node> np = new ArrayList<>(path);
                np.add(e.target);
                q.add(np);
            }
        }
        return null;
    }

    private List<Node> dfs(Node start, Node end) {
        Stack<List<Node>> st = new Stack<>();
        Set<Node> visited = new HashSet<>();
        st.push(List.of(start));
        while (!st.isEmpty()) {
            List<Node> path = st.pop();
            Node last = path.get(path.size() - 1);
            if (last == end) return path;
            if (!visited.add(last)) continue;
            for (Edge e : last.edges) {
                List<Node> np = new ArrayList<>(path);
                np.add(e.target);
                st.push(np);
            }
        }
        return null;
    }

    private List<Node> dijkstra(Node start, Node end) {
        Map<Node, Double> dist = new HashMap<>();
        Map<Node, Node> prev = new HashMap<>();
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingDouble(dist::get));
        for (Node n : g.nodes.values()) dist.put(n, Double.MAX_VALUE);
        dist.put(start, 0.0);
        pq.add(start);
        while (!pq.isEmpty()) {
            Node u = pq.poll();
            if (u == end) break;
            for (Edge e : u.edges) {
                double nd = dist.get(u) + e.distance;
                if (nd < dist.get(e.target)) {
                    dist.put(e.target, nd);
                    prev.put(e.target, u);
                    pq.add(e.target);
                }
            }
        }
        List<Node> path = new ArrayList<>();
        for (Node at = end; at != null; at = prev.get(at)) path.add(at);
        Collections.reverse(path);
        return path;
    }

    private double totalDistance(List<Node> path) {
        double sum = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            Node a = path.get(i), b = path.get(i + 1);
            sum += a.edges.stream().filter(e -> e.target == b)
                    .mapToDouble(e -> e.distance).findFirst().orElse(0);
        }
        return sum;
    }

    @Override
    protected void paintComponent(Graphics g2) {
        super.paintComponent(g2);
        Graphics2D g = (Graphics2D) g2;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(Color.LIGHT_GRAY);
        for (Node n : this.g.nodes.values())
            for (Edge e : n.edges)
                g.drawLine(n.x, n.y, e.target.x, e.target.y);

        if (currentPath != null) {
            g.setStroke(new BasicStroke(3));
            g.setColor(Color.RED);
            for (int i = 0; i < currentPath.size() - 1; i++) {
                Node a = currentPath.get(i), b = currentPath.get(i + 1);
                g.drawLine(a.x, a.y, b.x, b.y);
            }
        }

        for (Node n : this.g.nodes.values()) {
            g.setColor(Color.BLUE);
            g.fillOval(n.x - 5, n.y - 5, 10, 10);
            g.setColor(Color.BLACK);
            g.drawString(n.name, n.x - 45, n.y - 10);
        }

        g.setColor(Color.DARK_GRAY);
        g.drawString(statusText, 20, getHeight() - 20);
    }

    // ---------- GUI ----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Bangalore Route Finder (Scrollable Map)");
            BangaloreRouteFinder mapPanel = new BangaloreRouteFinder();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1100, 750);
            frame.setLayout(new BorderLayout(10, 10));

            // --- Scrollable Map Panel ---
            JScrollPane scrollPane = new JScrollPane(mapPanel);
            scrollPane.setPreferredSize(new Dimension(900, 700));
            frame.add(scrollPane, BorderLayout.CENTER);

            // --- Controls Panel ---
            JPanel controls = new JPanel();
            controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
            controls.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JComboBox<String> startBox = new JComboBox<>(mapPanel.g.nodes.keySet().toArray(new String[0]));
            JComboBox<String> endBox = new JComboBox<>(mapPanel.g.nodes.keySet().toArray(new String[0]));
            JComboBox<String> algoBox = new JComboBox<>(new String[]{"BFS", "DFS", "Dijkstra"});
            JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(40.0, 10.0, 120.0, 5.0));
            JTextArea output = new JTextArea(12, 28);
            output.setFont(new Font("Monospaced", Font.PLAIN, 13));
            output.setEditable(false);
            output.setLineWrap(true);
            output.setWrapStyleWord(true);

            JButton findBtn = new JButton("Find Route");
            findBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
            findBtn.setBackground(new Color(100, 180, 255));

            controls.add(new JLabel("Start:"));
            controls.add(startBox);
            controls.add(Box.createVerticalStrut(5));
            controls.add(new JLabel("End:"));
            controls.add(endBox);
            controls.add(Box.createVerticalStrut(5));
            controls.add(new JLabel("Algorithm:"));
            controls.add(algoBox);
            controls.add(Box.createVerticalStrut(5));
            controls.add(new JLabel("Avg Speed (km/h):"));
            controls.add(speedSpinner);
            controls.add(Box.createVerticalStrut(10));
            controls.add(findBtn);
            controls.add(Box.createVerticalStrut(10));
            controls.add(new JScrollPane(output));

            frame.add(controls, BorderLayout.WEST);
            frame.setVisible(true);

            // --- Button Logic ---
            findBtn.addActionListener((ActionEvent e) -> {
                Node s = mapPanel.g.nodes.get(startBox.getSelectedItem());
                Node t = mapPanel.g.nodes.get(endBox.getSelectedItem());
                if (s == t) { output.setText("Start and End are same."); return; }
                String algo = (String) algoBox.getSelectedItem();
                long st = System.currentTimeMillis();
                List<Node> path = switch (algo) {
                    case "BFS" -> mapPanel.bfs(s, t);
                    case "DFS" -> mapPanel.dfs(s, t);
                    case "Dijkstra" -> mapPanel.dijkstra(s, t);
                    default -> null;
                };
                long et = System.currentTimeMillis();
                if (path == null) { output.setText("No path found."); return; }
                double dist = mapPanel.totalDistance(path);
                double speed = (double) speedSpinner.getValue();
                double timeH = dist / speed;
                String turns = path.stream().map(n -> n.name).collect(Collectors.joining(" → "));
                mapPanel.currentPath = path;
                mapPanel.statusText = String.format("Algorithm: %s | Distance: %.2f km | Time: %.1f min", algo, dist, timeH * 60);
                mapPanel.repaint();
                output.setText(String.format(
                        "Algorithm: %s%nDistance: %.2f km%nEstimated Time: %.1f min%nRuntime: %d ms%n%nTurn-by-turn:%n%s",
                        algo, dist, timeH * 60, et - st, turns));
            });
        });
    }
}

