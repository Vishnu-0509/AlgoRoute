import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.Queue;
import java.util.stream.Collectors;

public class BangaloreRouteFinder extends JPanel {

    // ============================
    // Data Model
    // ============================
    static class Node {
        String name;
        double lat, lon;
        List<Edge> edges = new ArrayList<>();
        int x, y;

        Node(String n, double la, double lo, int x, int y) {
            name = n;
            lat = la;
            lon = lo;
            this.x = x;
            this.y = y;
        }
    }

    static class Edge {
        Node target;
        double distance;
        double trafficMultiplier;

        Edge(Node t, double d) {
            target = t;
            distance = d;
            trafficMultiplier = 1.0;
        }

        double getEffectiveDistance() {
            return distance * trafficMultiplier;
        }
    }

    static class Graph {
        Map<String, Node> nodes = new LinkedHashMap<>();

        Node addNode(String n, double la, double lo, int x, int y) {
            Node node = new Node(n, la, lo, x, y);
            nodes.put(n, node);
            return node;
        }

        void addEdge(String a, String b, double km) {
            Node n1 = nodes.get(a), n2 = nodes.get(b);
            if (n1 != null && n2 != null) {
                if (!hasEdge(n1, n2)) n1.edges.add(new Edge(n2, km));
                if (!hasEdge(n2, n1)) n2.edges.add(new Edge(n1, km));
            }
        }

        boolean hasEdge(Node a, Node b) {
            for (Edge e : a.edges) {
                if (e.target == b) return true;
            }
            return false;
        }
    }

    // ============================
    // Render State
    // ============================
    private final Graph g = new Graph();
    private final List<Node[]> exploredEdgeList = new ArrayList<>();
    private final Set<Node> exploredNodeSet = new LinkedHashSet<>();
    private List<Node> finalPath = null;

    private Node startNode, endNode;
    private String statusText = "Ready";

    // Edit mode state
    private boolean addNodeMode = false;
    private boolean addEdgeMode = false;
    private Node selectedNodeForEdge = null;
    private Node selectedNodeForRemove = null;

    // New features
    private boolean selectingStart = true;
    private Node hoveredNode = null;
    private boolean darkMode = false;

    // ============================
    // Constructor
    // ============================
    public BangaloreRouteFinder() {
        buildGraph();
        setPreferredSize(new Dimension(1400, 900));
        setBackground(Color.WHITE);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMapClick(e.getX(), e.getY());
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoveredNode = findNodeAt(e.getX(), e.getY());
                repaint();
            }
        });
    }

    // ============================
    // Graph Definition
    // ============================
    private void buildGraph() {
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

        g.addNode("Jayanagar", 12.9250, 77.5938, 520, 470);
        g.addNode("JP Nagar", 12.9077, 77.5850, 500, 540);
        g.addNode("Yelahanka", 13.1007, 77.5963, 620, 70);
        g.addNode("Sarjapur", 12.9136, 77.6826, 920, 520);
        g.addNode("Bellandur", 12.9255, 77.6760, 830, 460);
        g.addNode("Silk Board", 12.9175, 77.6222, 650, 540);
        g.addNode("Rajajinagar", 12.9915, 77.5544, 380, 280);
        g.addNode("Majestic", 12.9763, 77.5713, 470, 320);
        g.addNode("KR Puram", 13.0080, 77.6950, 920, 280);
        g.addNode("Ulsoor", 12.9842, 77.6245, 700, 300);
        g.addNode("Domlur", 12.9600, 77.6387, 760, 380);
        g.addNode("Airport", 13.1986, 77.7066, 1050, 40);

        g.addEdge("MG Road", "Indiranagar", 4.0);
        g.addEdge("Indiranagar", "Marathahalli", 6.0);
        g.addEdge("Marathahalli", "Whitefield", 8.0);
        g.addEdge("MG Road", "Koramangala", 6.0);
        g.addEdge("Koramangala", "HSR Layout", 4.0);
        g.addEdge("HSR Layout", "Electronic City", 10.0);
        g.addEdge("Koramangala", "BTM Layout", 3.0);
        g.addEdge("BTM Layout", "HSR Layout", 2.5);
        g.addEdge("MG Road", "Malleshwaram", 6.5);
        g.addEdge("Malleshwaram", "Yeshwanthpur", 4.0);
        g.addEdge("Yeshwanthpur", "Hebbal", 5.0);
        g.addEdge("MG Road", "Hebbal", 9.0);
        g.addEdge("Indiranagar", "HSR Layout", 5.5);
        g.addEdge("HSR Layout", "Marathahalli", 6.5);
        g.addEdge("Hebbal", "Marathahalli", 19.5);
        g.addEdge("BTM Layout", "Banashankari", 3.5);
        g.addEdge("Banashankari", "Kanakapura Road", 4.0);
        g.addEdge("Kanakapura Road", "Kengeri", 10.0);
        g.addEdge("Kengeri", "Madavara", 14.0);
        g.addEdge("Madavara", "Yeshwanthpur", 9.0);
        g.addEdge("Electronic City", "Bannerghatta Road", 10.0);
        g.addEdge("Bannerghatta Road", "Kanakapura Road", 5.0);
        g.addEdge("Madavara", "Hebbal", 12.0);

        g.addEdge("Jayanagar", "JP Nagar", 3.0);
        g.addEdge("Jayanagar", "BTM Layout", 2.5);
        g.addEdge("Jayanagar", "Banashankari", 3.5);
        g.addEdge("JP Nagar", "Banashankari", 4.0);
        g.addEdge("JP Nagar", "Bannerghatta Road", 4.5);
        g.addEdge("Silk Board", "BTM Layout", 2.0);
        g.addEdge("Silk Board", "HSR Layout", 2.5);
        g.addEdge("Silk Board", "Bellandur", 5.0);
        g.addEdge("Bellandur", "Marathahalli", 4.0);
        g.addEdge("Bellandur", "Sarjapur", 5.5);
        g.addEdge("Sarjapur", "Electronic City", 9.0);
        g.addEdge("Rajajinagar", "Majestic", 3.0);
        g.addEdge("Majestic", "Malleshwaram", 3.0);
        g.addEdge("Majestic", "MG Road", 5.0);
        g.addEdge("Rajajinagar", "Yeshwanthpur", 5.0);
        g.addEdge("Ulsoor", "MG Road", 2.5);
        g.addEdge("Ulsoor", "Indiranagar", 3.0);
        g.addEdge("Ulsoor", "Domlur", 2.5);
        g.addEdge("Domlur", "Indiranagar", 2.5);
        g.addEdge("Domlur", "Bellandur", 7.0);
        g.addEdge("KR Puram", "Marathahalli", 5.0);
        g.addEdge("KR Puram", "Whitefield", 6.0);
        g.addEdge("KR Puram", "Yelahanka", 13.0);
        g.addEdge("Yelahanka", "Hebbal", 7.0);
        g.addEdge("Yelahanka", "Airport", 12.0);
        g.addEdge("Airport", "Hebbal", 20.0);
    }

    // ============================
    // Step Record
    // ============================
    static class Step {
        Node node;
        Node parent;

        Step(Node n, Node p) {
            node = n;
            parent = p;
        }
    }

    // ============================
    // Algorithms
    // ============================
    private List<Node> bfs(Node start, Node end, List<Step> log) {
        Queue<List<Node>> q = new LinkedList<>();
        Set<Node> visited = new LinkedHashSet<>();

        List<Node> startPath = new ArrayList<>();
        startPath.add(start);
        q.add(startPath);

        while (!q.isEmpty()) {
            List<Node> path = q.poll();
            Node last = path.get(path.size() - 1);

            if (!visited.add(last)) continue;

            Node parent = path.size() > 1 ? path.get(path.size() - 2) : null;
            log.add(new Step(last, parent));

            if (last == end) return path;

            for (Edge e : last.edges) {
                if (!visited.contains(e.target)) {
                    List<Node> np = new ArrayList<>(path);
                    np.add(e.target);
                    q.add(np);
                }
            }
        }
        return null;
    }

    private List<Node> dfs(Node start, Node end, List<Step> log) {
        Stack<List<Node>> st = new Stack<>();
        Set<Node> visited = new LinkedHashSet<>();

        List<Node> startPath = new ArrayList<>();
        startPath.add(start);
        st.push(startPath);

        while (!st.isEmpty()) {
            List<Node> path = st.pop();
            Node last = path.get(path.size() - 1);

            if (!visited.add(last)) continue;

            Node parent = path.size() > 1 ? path.get(path.size() - 2) : null;
            log.add(new Step(last, parent));

            if (last == end) return path;

            for (Edge e : last.edges) {
                if (!visited.contains(e.target)) {
                    List<Node> np = new ArrayList<>(path);
                    np.add(e.target);
                    st.push(np);
                }
            }
        }
        return null;
    }

    private List<Node> dijkstra(Node start, Node end, List<Step> log) {
        Map<Node, Double> dist = new HashMap<>();
        Map<Node, Node> prev = new HashMap<>();
        Set<Node> settled = new LinkedHashSet<>();

        for (Node n : g.nodes.values()) {
            dist.put(n, Double.MAX_VALUE);
        }

        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingDouble(dist::get));
        dist.put(start, 0.0);
        pq.add(start);

        while (!pq.isEmpty()) {
            Node u = pq.poll();
            if (!settled.add(u)) continue;

            log.add(new Step(u, prev.get(u)));

            if (u == end) break;

            for (Edge e : u.edges) {
                double nd = dist.get(u) + e.getEffectiveDistance();
                if (nd < dist.get(e.target)) {
                    dist.put(e.target, nd);
                    prev.put(e.target, u);
                    pq.add(e.target);
                }
            }
        }

        List<Node> path = new ArrayList<>();
        for (Node at = end; at != null; at = prev.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);

        if (!path.isEmpty() && path.get(0) == start) return path;
        return null;
    }

    // ============================
    // Traffic Simulation
    // ============================
    private void simulateTraffic(String level) {
        Random rand = new Random();

        for (Node n : g.nodes.values()) {
            for (Edge e : n.edges) {
                if ("Low".equals(level)) {
                    e.trafficMultiplier = 1.0 + rand.nextDouble() * 0.2;
                } else if ("Medium".equals(level)) {
                    e.trafficMultiplier = 1.2 + rand.nextDouble() * 0.5;
                } else if ("High".equals(level)) {
                    e.trafficMultiplier = 1.5 + rand.nextDouble() * 1.0;
                } else {
                    e.trafficMultiplier = 1.0;
                }
            }
        }
    }

    // ============================
    // Distance Helper
    // ============================
    private double totalDistance(List<Node> path) {
        double sum = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            Node a = path.get(i), b = path.get(i + 1);
            for (Edge e : a.edges) {
                if (e.target == b) {
                    sum += e.getEffectiveDistance();
                    break;
                }
            }
        }
        return sum;
    }

    private double getEdgeDistance(Node a, Node b) {
        for (Edge e : a.edges) {
            if (e.target == b) return e.getEffectiveDistance();
        }
        return 0;
    }

    // ============================
    // Node / Edge Editing
    // ============================
    private Node findNodeAt(int x, int y) {
        for (Node n : g.nodes.values()) {
            if (Math.hypot(n.x - x, n.y - y) <= 14) {
                return n;
            }
        }
        return null;
    }

    private void removeNode(String name) {
        Node toRemove = g.nodes.get(name);
        if (toRemove == null) return;

        for (Node n : g.nodes.values()) {
            n.edges.removeIf(e -> e.target == toRemove);
        }

        g.nodes.remove(name);

        if (startNode == toRemove) startNode = null;
        if (endNode == toRemove) endNode = null;
        if (selectedNodeForEdge == toRemove) selectedNodeForEdge = null;
        if (selectedNodeForRemove == toRemove) selectedNodeForRemove = null;

        repaint();
    }

    private void resetRoute() {
        exploredNodeSet.clear();
        exploredEdgeList.clear();
        finalPath = null;
        startNode = null;
        endNode = null;
        selectedNodeForEdge = null;
        selectedNodeForRemove = null;
        selectingStart = true;
        statusText = "Reset complete";
        repaint();
    }

    private void handleMapClick(int x, int y) {
        if (addNodeMode) {
            String nodeName = JOptionPane.showInputDialog(
                    this,
                    "Enter locality name:",
                    "Add New Node",
                    JOptionPane.PLAIN_MESSAGE
            );

            if (nodeName != null && !nodeName.trim().isEmpty()) {
                nodeName = nodeName.trim();
                if (g.nodes.containsKey(nodeName)) {
                    statusText = "Node already exists!";
                } else {
                    g.addNode(nodeName, 0, 0, x, y);
                    statusText = "Added node: " + nodeName;
                }
                repaint();
            }
            return;
        }

        if (addEdgeMode) {
            Node clicked = findNodeAt(x, y);
            if (clicked != null) {
                if (selectedNodeForEdge == null) {
                    selectedNodeForEdge = clicked;
                    statusText = "Selected first node for edge: " + clicked.name;
                } else if (selectedNodeForEdge != clicked) {
                    String distStr = JOptionPane.showInputDialog(
                            this,
                            "Enter distance (km):",
                            "Add Edge",
                            JOptionPane.PLAIN_MESSAGE
                    );

                    try {
                        if (distStr != null) {
                            double dist = Double.parseDouble(distStr);
                            g.addEdge(selectedNodeForEdge.name, clicked.name, dist);
                            statusText = "Edge added: " + selectedNodeForEdge.name + " <-> " + clicked.name;
                        }
                    } catch (Exception ex) {
                        statusText = "Invalid distance!";
                    }

                    selectedNodeForEdge = null;
                    repaint();
                }
            }
            return;
        }

        Node clicked = findNodeAt(x, y);
        if (clicked != null) {
            if (SwingUtilities.isRightMouseButton(new MouseEvent(this, 0, 0, 0, x, y, 1, false, MouseEvent.BUTTON3))) {
                selectedNodeForRemove = clicked;
                statusText = "Selected node for removal: " + clicked.name;
            } else {
                if (selectingStart) {
                    startNode = clicked;
                    statusText = "Start selected: " + clicked.name;
                } else {
                    endNode = clicked;
                    statusText = "End selected: " + clicked.name;
                }
                selectingStart = !selectingStart;
            }
            repaint();
        }
    }

    // ============================
    // Paint Component
    // ============================
    @Override
    protected void paintComponent(Graphics g2) {
        super.paintComponent(g2);
        Graphics2D g = (Graphics2D) g2;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        setBackground(darkMode ? new Color(18, 18, 18) : Color.WHITE);

        // Background edges
        Set<String> drawnEdges = new HashSet<>();
        g.setColor(darkMode ? new Color(90, 90, 90) : new Color(210, 210, 210));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        for (Node n : this.g.nodes.values()) {
            for (Edge e : n.edges) {
                String key1 = n.name + "-" + e.target.name;
                String key2 = e.target.name + "-" + n.name;
                if (!drawnEdges.contains(key1) && !drawnEdges.contains(key2)) {
                    g.drawLine(n.x, n.y, e.target.x, e.target.y);
                    drawnEdges.add(key1);
                }
            }
        }

        // Explored edges
        g.setColor(new Color(255, 150, 0, 210));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Node[] pair : exploredEdgeList) {
            if (pair[1] != null) {
                g.drawLine(pair[0].x, pair[0].y, pair[1].x, pair[1].y);
            }
        }

        // Final path
        if (finalPath != null && finalPath.size() > 1) {
            g.setColor(new Color(220, 30, 30));
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < finalPath.size() - 1; i++) {
                Node a = finalPath.get(i);
                Node b = finalPath.get(i + 1);
                g.drawLine(a.x, a.y, b.x, b.y);

                double d = getEdgeDistance(a, b);
                int mx = (a.x + b.x) / 2;
                int my = (a.y + b.y) / 2;

                g.setColor(new Color(255, 255, 200));
                g.fillRoundRect(mx - 24, my - 12, 50, 18, 8, 8);
                g.setColor(Color.BLACK);
                g.setFont(new Font("SansSerif", Font.BOLD, 10));
                g.drawString(String.format("%.1f km", d), mx - 18, my);
                g.setColor(new Color(220, 30, 30));
            }
        }

        // Nodes
        for (Node n : this.g.nodes.values()) {
            Color fill;

            if (n == startNode) fill = new Color(34, 197, 94);
            else if (n == endNode) fill = new Color(239, 68, 68);
            else if (n == selectedNodeForEdge) fill = new Color(168, 85, 247);
            else if (n == selectedNodeForRemove) fill = Color.BLACK;
            else if (n == hoveredNode) fill = new Color(255, 215, 0);
            else if (finalPath != null && finalPath.contains(n)) fill = new Color(220, 30, 30);
            else if (exploredNodeSet.contains(n)) fill = new Color(255, 150, 0);
            else fill = darkMode ? new Color(100, 180, 255) : new Color(59, 130, 246);

            int r = (n == startNode || n == endNode) ? 10 : 7;
            if (n == selectedNodeForEdge || n == selectedNodeForRemove || n == hoveredNode) r = 9;

            g.setStroke(new BasicStroke(2f));
            g.setColor(fill);
            g.fillOval(n.x - r, n.y - r, r * 2, r * 2);
            g.setColor(Color.WHITE);
            g.drawOval(n.x - r, n.y - r, r * 2, r * 2);

            g.setColor(darkMode ? Color.WHITE : Color.BLACK);
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.drawString(n.name, n.x - 38, n.y - 12);
        }

        // Status bar
        g.setColor(darkMode ? new Color(10, 10, 10) : new Color(30, 30, 30));
        g.fillRect(0, getHeight() - 32, getWidth(), 32);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 13));
        g.drawString(statusText, 15, getHeight() - 10);
    }

    // ============================
    // Animation Driver
    // ============================
    private void animateSteps(List<Step> steps, List<Node> path,
                              String algo, double dist, double speed,
                              long runtime, JTextArea output,
                              JButton findBtn, int delayMs) {

        exploredNodeSet.clear();
        exploredEdgeList.clear();
        finalPath = null;
        statusText = "Exploring...";
        repaint();

        final int[] idx = {0};

        javax.swing.Timer timer = new javax.swing.Timer(delayMs, null);
        timer.addActionListener(ev -> {
            if (idx[0] < steps.size()) {
                Step s = steps.get(idx[0]++);
                exploredNodeSet.add(s.node);
                exploredEdgeList.add(new Node[]{s.node, s.parent});

                statusText = String.format("Exploring: %-22s  [%d / %d]",
                        s.node.name, idx[0], steps.size());
                repaint();
            } else {
                timer.stop();

                finalPath = path;
                double timeMin = (dist / speed) * 60.0;

                statusText = String.format(
                        "%s | Distance: %.2f km | Time: %.1f min | Explored: %d nodes",
                        algo, dist, timeMin, steps.size());
                repaint();

                String turns = path.stream()
                        .map(n -> n.name)
                        .collect(Collectors.joining(" -> "));

                StringBuilder table = new StringBuilder();
                table.append("Algorithm : ").append(algo).append("\n");
                table.append("Distance  : ").append(String.format("%.2f km", dist)).append("\n");
                table.append("Est. Time : ").append(String.format("%.1f min", timeMin)).append("\n");
                table.append("Runtime   : ").append(runtime).append(" ms\n");
                table.append("Explored  : ").append(steps.size()).append(" nodes\n\n");
                table.append("Route Segments:\n");
                table.append("--------------------------------------\n");

                for (int i = 0; i < path.size() - 1; i++) {
                    Node a = path.get(i);
                    Node b = path.get(i + 1);
                    double d = getEdgeDistance(a, b);
                    table.append(String.format("%d. %s -> %s : %.2f km%n", i + 1, a.name, b.name, d));
                }

                table.append("\nFull Route:\n").append(turns);
                output.setText(table.toString());

                findBtn.setEnabled(true);
            }
        });
        timer.start();
    }

    // ============================
    // Main GUI
    // ============================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("GraphNav - Bangalore Route Finder");
            BangaloreRouteFinder map = new BangaloreRouteFinder();

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1450, 950);
            frame.setLayout(new BorderLayout(8, 8));

            JScrollPane scroll = new JScrollPane(map);
            frame.add(scroll, BorderLayout.CENTER);

            JPanel ctrl = new JPanel();
            ctrl.setLayout(new BoxLayout(ctrl, BoxLayout.Y_AXIS));
            ctrl.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            ctrl.setBackground(new Color(245, 245, 250));
            ctrl.setPreferredSize(new Dimension(300, 900));

            String[] names = map.g.nodes.keySet().toArray(new String[0]);
            JComboBox<String> startBox = new JComboBox<>(names);
            JComboBox<String> endBox = new JComboBox<>(names);
            endBox.setSelectedIndex(Math.min(4, names.length - 1));

            JComboBox<String> algoBox = new JComboBox<>(new String[]{"Dijkstra", "BFS", "DFS"});
            JComboBox<String> trafficBox = new JComboBox<>(new String[]{"Low", "Medium", "High"});
            JSpinner speedSpin = new JSpinner(new SpinnerNumberModel(40.0, 10.0, 120.0, 5.0));

            JSlider animSlider = new JSlider(30, 700, 250);
            animSlider.setBackground(new Color(245, 245, 250));
            JLabel animLabel = new JLabel("Animation: Medium");

            animSlider.addChangeListener(e -> {
                int v = animSlider.getValue();
                animLabel.setText("Animation: " + (v < 150 ? "Fast" : v < 450 ? "Medium" : "Slow"));
            });

            JButton findBtn = new JButton("Find Route");
            stylePrimaryButton(findBtn);

            JButton resetBtn = new JButton("Reset");
            styleSecondaryButton(resetBtn);

            JButton compareBtn = new JButton("Compare Algorithms");
            styleSecondaryButton(compareBtn);

            JToggleButton darkToggle = new JToggleButton("Dark Mode");
            styleSecondaryButton(darkToggle);

            JToggleButton addNodeBtn = new JToggleButton("Add Node Mode");
            JToggleButton addEdgeBtn = new JToggleButton("Add Edge Mode");
            JButton removeBtn = new JButton("Remove Selected Node");

            styleSecondaryButton(addNodeBtn);
            styleSecondaryButton(addEdgeBtn);
            styleDangerButton(removeBtn);

            JTextArea output = new JTextArea(16, 24);
            output.setFont(new Font("Monospaced", Font.PLAIN, 12));
            output.setEditable(false);
            output.setBackground(new Color(250, 250, 250));
            output.setLineWrap(true);
            output.setWrapStyleWord(true);

            JPanel legend = new JPanel(new GridLayout(8, 1, 2, 4));
            legend.setBorder(BorderFactory.createTitledBorder("Legend"));
            legend.setBackground(new Color(245, 245, 250));
            legend.add(colourLabel("Start node", new Color(34, 197, 94)));
            legend.add(colourLabel("End node", new Color(239, 68, 68)));
            legend.add(colourLabel("Hovered node", new Color(255, 215, 0)));
            legend.add(colourLabel("Explored node", new Color(255, 150, 0)));
            legend.add(colourLabel("Final path", new Color(220, 30, 30)));
            legend.add(colourLabel("Selected for edge", new Color(168, 85, 247)));
            legend.add(colourLabel("Selected node", Color.BLACK));
            legend.add(colourLabel("Gray lines = roads", new Color(120, 120, 120)));

            ctrl.add(lbl("Start (Dropdown):"));
            ctrl.add(startBox);
            ctrl.add(Box.createVerticalStrut(6));

            ctrl.add(lbl("End (Dropdown):"));
            ctrl.add(endBox);
            ctrl.add(Box.createVerticalStrut(6));

            ctrl.add(lbl("Tip: You can also click nodes on map"));
            ctrl.add(Box.createVerticalStrut(10));

            ctrl.add(lbl("Algorithm:"));
            ctrl.add(algoBox);
            ctrl.add(Box.createVerticalStrut(6));

            ctrl.add(lbl("Traffic Level:"));
            ctrl.add(trafficBox);
            ctrl.add(Box.createVerticalStrut(6));

            ctrl.add(lbl("Avg speed (km/h):"));
            ctrl.add(speedSpin);
            ctrl.add(Box.createVerticalStrut(10));

            ctrl.add(animLabel);
            ctrl.add(animSlider);
            ctrl.add(Box.createVerticalStrut(10));

            ctrl.add(findBtn);
            ctrl.add(Box.createVerticalStrut(6));
            ctrl.add(compareBtn);
            ctrl.add(Box.createVerticalStrut(6));
            ctrl.add(darkToggle);
            ctrl.add(Box.createVerticalStrut(6));
            ctrl.add(resetBtn);
            ctrl.add(Box.createVerticalStrut(10));

            ctrl.add(addNodeBtn);
            ctrl.add(Box.createVerticalStrut(6));
            ctrl.add(addEdgeBtn);
            ctrl.add(Box.createVerticalStrut(6));
            ctrl.add(removeBtn);
            ctrl.add(Box.createVerticalStrut(10));

            ctrl.add(legend);
            ctrl.add(Box.createVerticalStrut(10));
            ctrl.add(new JScrollPane(output));

            frame.add(ctrl, BorderLayout.WEST);
            frame.setVisible(true);

            // Toggle modes
            addNodeBtn.addActionListener(e -> {
                map.addNodeMode = addNodeBtn.isSelected();
                if (map.addNodeMode) {
                    map.addEdgeMode = false;
                    addEdgeBtn.setSelected(false);
                    map.selectedNodeForEdge = null;
                    map.statusText = "Add Node Mode ON - Click map to add a node";
                } else {
                    map.statusText = "Add Node Mode OFF";
                }
                map.repaint();
            });

            addEdgeBtn.addActionListener(e -> {
                map.addEdgeMode = addEdgeBtn.isSelected();
                if (map.addEdgeMode) {
                    map.addNodeMode = false;
                    addNodeBtn.setSelected(false);
                    map.statusText = "Add Edge Mode ON - Click two nodes";
                } else {
                    map.selectedNodeForEdge = null;
                    map.statusText = "Add Edge Mode OFF";
                }
                map.repaint();
            });

            removeBtn.addActionListener(e -> {
                if (map.selectedNodeForRemove != null) {
                    String name = map.selectedNodeForRemove.name;
                    int confirm = JOptionPane.showConfirmDialog(
                            frame,
                            "Remove node '" + name + "' ?",
                            "Confirm Delete",
                            JOptionPane.YES_NO_OPTION
                    );

                    if (confirm == JOptionPane.YES_OPTION) {
                        map.removeNode(name);
                        map.statusText = "Removed node: " + name;
                        map.selectedNodeForRemove = null;
                        refreshComboBoxes(startBox, endBox, map);
                    }
                } else {
                    map.statusText = "No node selected for removal.";
                }
                map.repaint();
            });

            resetBtn.addActionListener(e -> {
                map.resetRoute();
                output.setText("Route cleared.");
                if (startBox.getItemCount() > 0) startBox.setSelectedIndex(0);
                if (endBox.getItemCount() > 1) endBox.setSelectedIndex(Math.min(4, endBox.getItemCount() - 1));
            });

            darkToggle.addActionListener(e -> {
                map.darkMode = darkToggle.isSelected();

                ctrl.setBackground(map.darkMode ? new Color(28, 28, 28) : new Color(245, 245, 250));
                output.setBackground(map.darkMode ? new Color(40, 40, 40) : new Color(250, 250, 250));
                output.setForeground(map.darkMode ? Color.WHITE : Color.BLACK);
                legend.setBackground(map.darkMode ? new Color(28, 28, 28) : new Color(245, 245, 250));

                Component[] comps = ctrl.getComponents();
                for (Component c : comps) {
                    if (c instanceof JLabel) {
                        c.setForeground(map.darkMode ? Color.WHITE : Color.BLACK);
                    }
                }

                map.repaint();
            });

            compareBtn.addActionListener(e -> {
                Node s = map.startNode != null ? map.startNode : map.g.nodes.get((String) startBox.getSelectedItem());
                Node t = map.endNode != null ? map.endNode : map.g.nodes.get((String) endBox.getSelectedItem());

                if (s == null || t == null || s == t) {
                    output.setText("Select valid start and end nodes first.");
                    return;
                }

                StringBuilder result = new StringBuilder();
                result.append("Algorithm Comparison\n");
                result.append("--------------------------------------\n");

                String[] algos = {"BFS", "DFS", "Dijkstra"};

                for (String algo : algos) {
                    List<Step> steps = new ArrayList<>();
                    long t0 = System.currentTimeMillis();

                    List<Node> path;
                    if ("BFS".equals(algo)) path = map.bfs(s, t, steps);
                    else if ("DFS".equals(algo)) path = map.dfs(s, t, steps);
                    else path = map.dijkstra(s, t, steps);

                    long t1 = System.currentTimeMillis();

                    if (path != null) {
                        double dist = map.totalDistance(path);
                        result.append(String.format("%-10s -> Distance: %-8.2f km | Runtime: %d ms | Explored: %d nodes%n",
                                algo, dist, (t1 - t0), steps.size()));
                    } else {
                        result.append(algo).append(" -> No path found\n");
                    }
                }

                output.setText(result.toString());
            });

            // Find route
            findBtn.addActionListener((ActionEvent ev) -> {
                Node s = map.startNode != null ? map.startNode : map.g.nodes.get((String) startBox.getSelectedItem());
                Node t = map.endNode != null ? map.endNode : map.g.nodes.get((String) endBox.getSelectedItem());

                if (s == null || t == null) {
                    output.setText("Invalid start or end node.");
                    return;
                }

                if (s == t) {
                    output.setText("Start and End are the same.");
                    return;
                }

                map.startNode = s;
                map.endNode = t;
                map.exploredNodeSet.clear();
                map.exploredEdgeList.clear();
                map.finalPath = null;
                map.statusText = "Running...";
                map.repaint();

                String trafficLevel = (String) trafficBox.getSelectedItem();
                map.simulateTraffic(trafficLevel);

                String algo = (String) algoBox.getSelectedItem();
                List<Step> steps = new ArrayList<>();

                long t0 = System.currentTimeMillis();
                List<Node> path;

                if ("BFS".equals(algo)) {
                    path = map.bfs(s, t, steps);
                } else if ("DFS".equals(algo)) {
                    path = map.dfs(s, t, steps);
                } else {
                    path = map.dijkstra(s, t, steps);
                }
                long t1 = System.currentTimeMillis();

                if (path == null || path.size() < 2) {
                    output.setText("No path found.");
                    map.finalPath = null;
                    map.statusText = "No path found.";
                    map.repaint();
                    return;
                }

                double dist = map.totalDistance(path);
                double speed = ((Number) speedSpin.getValue()).doubleValue();
                int delay = animSlider.getValue();

                findBtn.setEnabled(false);
                map.animateSteps(steps, path, algo, dist, speed, t1 - t0, output, findBtn, delay);
            });
        });
    }

    // ============================
    // UI Helpers
    // ============================
    private static JLabel lbl(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        return l;
    }

    private static JLabel colourLabel(String t, Color c) {
        JLabel l = new JLabel(t);
        l.setForeground(c);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        return l;
    }

    private static void stylePrimaryButton(AbstractButton btn) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setBackground(new Color(37, 99, 235));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(240, 36));
    }

    private static void styleSecondaryButton(AbstractButton btn) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(new Color(99, 102, 241));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(240, 34));
    }

    private static void styleDangerButton(AbstractButton btn) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(new Color(220, 38, 38));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(240, 34));
    }

    private static void refreshComboBoxes(JComboBox<String> startBox, JComboBox<String> endBox, BangaloreRouteFinder map) {
        String prevStart = (String) startBox.getSelectedItem();
        String prevEnd = (String) endBox.getSelectedItem();

        startBox.removeAllItems();
        endBox.removeAllItems();

        for (String name : map.g.nodes.keySet()) {
            startBox.addItem(name);
            endBox.addItem(name);
        }

        if (prevStart != null && map.g.nodes.containsKey(prevStart)) {
            startBox.setSelectedItem(prevStart);
        }
        if (prevEnd != null && map.g.nodes.containsKey(prevEnd)) {
            endBox.setSelectedItem(prevEnd);
        }
    }
}
