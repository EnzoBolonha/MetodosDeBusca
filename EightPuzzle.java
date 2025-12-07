import java.awt.*;
import java.util.*;
import javax.swing.*;

public class EightPuzzle extends JFrame {

    static class PuzzleState {
        final int[] tiles;
        final int zeroIndex;

        PuzzleState(int[] tiles) {
            if (tiles.length != 9) {
                throw new IllegalArgumentException("Precisa 9 posicoes");
            }
            this.tiles = tiles.clone();
            int z = -1;
            for (int i = 0; i < this.tiles.length; i++) {
                if (this.tiles[i] == 0) {
                    z = i;
                    break;
                }
            }
            if (z == -1) {
                throw new IllegalArgumentException("Precisa ter um 0");
            }
            this.zeroIndex = z;
        }

        boolean isGoal() {
            int[] goal = {1, 2, 3, 4, 5, 6, 7, 8, 0};
            return Arrays.equals(this.tiles, goal);
        }

        boolean isSolvable() {
            int inv = 0;
            for (int i = 0; i < 9; i++) {
                for (int j = i + 1; j < 9; j++) {
                    int a = tiles[i];
                    int b = tiles[j];
                    if (a != 0 && b != 0 && a > b) {
                        inv++;
                    }
                }
            }
            return inv % 2 == 0;
        }

        java.util.List<PuzzleState> getNeighbors() {
            java.util.List<PuzzleState> viz = new ArrayList<>();
            int r = zeroIndex / 3;
            int c = zeroIndex % 3;

            int[][] direcoes = {
                {r - 1, c},
                {r + 1, c},
                {r, c - 1},
                {r, c + 1}
            };

            for (int[] d : direcoes) {
                int nr = d[0];
                int nc = d[1];
                if (nr >= 0 && nr < 3 && nc >= 0 && nc < 3) {
                    int nPos = nr * 3 + nc;
                    int[] novosTiles = tiles.clone();
                    novosTiles[zeroIndex] = novosTiles[nPos];
                    novosTiles[nPos] = 0;
                    viz.add(new PuzzleState(novosTiles));
                }
            }
            return viz;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PuzzleState)) return false;
            PuzzleState outro = (PuzzleState) o;
            return Arrays.equals(this.tiles, outro.tiles);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(tiles);
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 9; i++) {
                int v = tiles[i];
                sb.append(v == 0 ? "_" : Integer.toString(v));
                if (i % 3 == 2) sb.append('\n');
                else sb.append(' ');
            }
            return sb.toString();
        }
    }

    static class Node implements Comparable<Node> {
        final PuzzleState estado;
        final Node pai;
        final int g;
        final int h;
        final int f;

        Node(PuzzleState estado, Node pai, int g, int h) {
            this.estado = estado;
            this.pai = pai;
            this.g = g;
            this.h = h;
            this.f = g + h;
        }

        java.util.List<PuzzleState> construirCaminho() {
            LinkedList<PuzzleState> caminho = new LinkedList<>();
            Node atual = this;
            while (atual != null) {
                caminho.addFirst(atual.estado);
                atual = atual.pai;
            }
            return caminho;
        }

        @Override
        public int compareTo(Node o) {
            return Integer.compare(this.f, o.f);
        }
    }

    interface Heuristica {
        int h(PuzzleState s);
    }

    static class Resultado {
        final java.util.List<PuzzleState> caminho;
        final int nosVisitados;
        final long tempoMs;

        Resultado(java.util.List<PuzzleState> caminho, int nosVisitados, long tempoMs) {
            this.caminho = caminho;
            this.nosVisitados = nosVisitados;
            this.tempoMs = tempoMs;
        }
    }

    static int hForaLugar(PuzzleState s) {
        int[] tiles = s.tiles;
        int[] goal = {1, 2, 3, 4, 5, 6, 7, 8, 0};
        int cont = 0;
        for (int i = 0; i < 9; i++) {
            if (tiles[i] != 0 && tiles[i] != goal[i]) cont++;
        }
        return cont;
    }

    static int hManhattan(PuzzleState s) {
        int[] tiles = s.tiles;
        int dist = 0;
        for (int i = 0; i < 9; i++) {
            int val = tiles[i];
            if (val == 0) continue;
            int goalIdx = val - 1;
            int r = i / 3, c = i % 3;
            int goalR = goalIdx / 3, goalC = goalIdx % 3;
            dist += Math.abs(r - goalR) + Math.abs(c - goalC);
        }
        return dist;
    }

    static int hAgressivo(PuzzleState s) {
        return 2 * hManhattan(s);
    }

    static Resultado bfs(PuzzleState inicio) {
        long t0 = System.currentTimeMillis();
        Queue<Node> fila = new ArrayDeque<>();
        Set<PuzzleState> visitados = new HashSet<>();

        fila.add(new Node(inicio, null, 0, 0));
        visitados.add(inicio);
        int nosVis = 0;

        while (!fila.isEmpty()) {
            Node atual = fila.poll();
            nosVis++;

            if (atual.estado.isGoal()) {
                long t1 = System.currentTimeMillis();
                return new Resultado(atual.construirCaminho(), nosVis, t1 - t0);
            }

            for (PuzzleState viz : atual.estado.getNeighbors()) {
                if (!visitados.contains(viz)) {
                    visitados.add(viz);
                    fila.add(new Node(viz, atual, atual.g + 1, 0));
                }
            }
        }

        long t1 = System.currentTimeMillis();
        return new Resultado(null, nosVis, t1 - t0);
    }

    static Resultado gulosa(PuzzleState inicio, Heuristica h) {
        long t0 = System.currentTimeMillis();
        PriorityQueue<Node> abertos = new PriorityQueue<>(Comparator.comparingInt(n -> n.h));
        Set<PuzzleState> fechados = new HashSet<>();

        abertos.add(new Node(inicio, null, 0, h.h(inicio)));
        int nosVis = 0;

        while (!abertos.isEmpty()) {
            Node atual = abertos.poll();
            if (fechados.contains(atual.estado)) continue;
            fechados.add(atual.estado);
            nosVis++;

            if (atual.estado.isGoal()) {
                long t1 = System.currentTimeMillis();
                return new Resultado(atual.construirCaminho(), nosVis, t1 - t0);
            }

            for (PuzzleState viz : atual.estado.getNeighbors()) {
                if (!fechados.contains(viz)) {
                    int hVal = h.h(viz);
                    abertos.add(new Node(viz, atual, atual.g + 1, hVal));
                }
            }
        }

        long t1 = System.currentTimeMillis();
        return new Resultado(null, nosVis, t1 - t0);
    }

    static Resultado aStar(PuzzleState inicio, Heuristica h) {
        long t0 = System.currentTimeMillis();
        PriorityQueue<Node> abertos = new PriorityQueue<>();
        Map<PuzzleState, Integer> melhorG = new HashMap<>();

        Node nodeInicio = new Node(inicio, null, 0, h.h(inicio));
        abertos.add(nodeInicio);
        melhorG.put(inicio, 0);

        int nosVis = 0;

        while (!abertos.isEmpty()) {
            Node atual = abertos.poll();

            Integer best = melhorG.get(atual.estado);
            if (best != null && atual.g > best) {
                continue;
            }

            nosVis++;

            if (atual.estado.isGoal()) {
                long t1 = System.currentTimeMillis();
                return new Resultado(atual.construirCaminho(), nosVis, t1 - t0);
            }

            for (PuzzleState viz : atual.estado.getNeighbors()) {
                int novoG = atual.g + 1;
                int oldG = melhorG.getOrDefault(viz, Integer.MAX_VALUE);
                if (novoG < oldG) {
                    melhorG.put(viz, novoG);
                    int hVal = h.h(viz);
                    abertos.add(new Node(viz, atual, novoG, hVal));
                }
            }
        }

        long t1 = System.currentTimeMillis();
        return new Resultado(null, nosVis, t1 - t0);
    }

    private JPanel painelPuzzle;
    private JButton[][] botoes;
    private JLabel lblInfo;
    private JTextArea txtResultado;
    private JButton btnResolver;
    private JButton btnResetar;
    private JButton btnAleatorio;
    private JComboBox<String> cmbAlgoritmo;
    private JButton btnEntrada;

    private PuzzleState estado;
    private boolean jogando = true;

    public EightPuzzle() {
        setTitle("8-Puzzle");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null);
        setResizable(false);

        montarInterface();
        estadoInicial();
    }

    private void montarInterface() {
        JPanel principal = new JPanel(new BorderLayout(10, 10));
        principal.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel esquerda = new JPanel(new BorderLayout(10, 10));

        painelPuzzle = new JPanel(new GridLayout(3, 3, 5, 5));
        painelPuzzle.setBackground(Color.DARK_GRAY);
        painelPuzzle.setPreferredSize(new Dimension(300, 300));
        botoes = new JButton[3][3];

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                JButton btn = new JButton();
                btn.setFont(new Font("Arial", Font.BOLD, 32));
                btn.setFocusPainted(false);
                btn.setBackground(Color.BLUE);
                btn.setForeground(Color.WHITE);

                final int x = i;
                final int y = j;
                btn.addActionListener(e -> clicouBotao(x, y));

                painelPuzzle.add(btn);
                botoes[i][j] = btn;
            }
        }

        esquerda.add(painelPuzzle, BorderLayout.NORTH);

        JPanel controles = new JPanel(new GridLayout(3, 2, 5, 5));
        controles.setBorder(BorderFactory.createTitledBorder("Controles"));

        btnEntrada = new JButton("Entrada Manual");
        btnEntrada.addActionListener(e -> entradaManual());
        controles.add(btnEntrada);

        btnAleatorio = new JButton("Aleatorio");
        btnAleatorio.addActionListener(e -> gerarAleatorio());
        controles.add(btnAleatorio);

        btnResetar = new JButton("Resetar");
        btnResetar.addActionListener(e -> estadoInicial());
        controles.add(btnResetar);

        lblInfo = new JLabel("Clique nos numeros");
        lblInfo.setHorizontalAlignment(SwingConstants.CENTER);
        controles.add(lblInfo);

        esquerda.add(controles, BorderLayout.CENTER);

        JPanel direita = new JPanel(new BorderLayout(10, 10));
        direita.setBorder(BorderFactory.createTitledBorder("Resolver"));

        JPanel opcoes = new JPanel(new GridLayout(3, 2, 5, 5));
        opcoes.setBorder(BorderFactory.createTitledBorder("Algoritmo"));

        opcoes.add(new JLabel("Escolha:"));
        cmbAlgoritmo = new JComboBox<>(new String[]{
            "BFS",
            "Gulosa",
            "A* (Comparar 3 Heuristicas)"
        });
        cmbAlgoritmo.setSelectedIndex(0);
        opcoes.add(cmbAlgoritmo);

        btnResolver = new JButton("Resolver");
        btnResolver.setFont(new Font("Arial", Font.BOLD, 14));
        btnResolver.addActionListener(e -> resolver());
        opcoes.add(btnResolver);

        JButton limpar = new JButton("Limpar");
        limpar.addActionListener(e -> txtResultado.setText(""));
        opcoes.add(limpar);

        direita.add(opcoes, BorderLayout.NORTH);

        txtResultado = new JTextArea();
        txtResultado.setFont(new Font("Courier New", Font.PLAIN, 11));
        txtResultado.setEditable(false);
        JScrollPane scroll = new JScrollPane(txtResultado);
        direita.add(scroll, BorderLayout.CENTER);

        principal.add(esquerda, BorderLayout.WEST);
        principal.add(direita, BorderLayout.CENTER);

        add(principal);
    }

    private void estadoInicial() {
        int[] tiles = {1, 2, 3, 4, 5, 6, 7, 8, 0};
        estado = new PuzzleState(tiles);
        atualizarTela();
        jogando = true;
        lblInfo.setText("Estado inicial");
        txtResultado.setText("");
    }

    private void gerarAleatorio() {
        int[] tiles = {1, 2, 3, 4, 5, 6, 7, 8, 0};
        for (int i = tiles.length - 1; i > 0; i--) {
            int j = (int) (Math.random() * (i + 1));
            int temp = tiles[i];
            tiles[i] = tiles[j];
            tiles[j] = temp;
        }

        try {
            estado = new PuzzleState(tiles);
            if (!estado.isSolvable()) {
                lblInfo.setText("Nao solucionavel");
                gerarAleatorio();
                return;
            }
            atualizarTela();
            jogando = true;
            lblInfo.setText("Novo estado");
            txtResultado.setText("");
        } catch (IllegalArgumentException e) {
            lblInfo.setText("Erro");
        }
    }

    private void entradaManual() {
        JDialog dlg = new JDialog(this, "Entrada", true);
        dlg.setSize(400, 200);
        dlg.setLocationRelativeTo(this);

        JPanel pnl = new JPanel(new BorderLayout(10, 10));
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextArea txt = new JTextArea("Digite 9 numeros de 0 a 8\n0 = espaco vazio\nExemplo: 1 2 3 4 5 6 7 8 0");
        txt.setEditable(false);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);

        JTextField input = new JTextField();
        input.setText("1 2 3 4 5 6 7 8 0");

        JPanel btnPnl = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancelar");

        ok.addActionListener(e -> {
            try {
                String[] partes = input.getText().trim().split("\\s+");
                if (partes.length != 9) {
                    JOptionPane.showMessageDialog(dlg, "9 numeros!");
                    return;
                }

                int[] tiles = new int[9];
                for (int i = 0; i < 9; i++) {
                    tiles[i] = Integer.parseInt(partes[i]);
                }

                estado = new PuzzleState(tiles);
                if (!estado.isSolvable()) {
                    lblInfo.setText("Nao solucionavel");
                } else {
                    atualizarTela();
                    jogando = true;
                    lblInfo.setText("Entrada manual");
                    txtResultado.setText("");
                }
                dlg.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dlg, "Numeros invalidos!");
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage());
            }
        });

        cancel.addActionListener(e -> dlg.dispose());

        btnPnl.add(ok);
        btnPnl.add(cancel);

        pnl.add(new JScrollPane(txt), BorderLayout.NORTH);
        pnl.add(input, BorderLayout.CENTER);
        pnl.add(btnPnl, BorderLayout.SOUTH);

        dlg.add(pnl);
        dlg.setVisible(true);
    }

    private void clicouBotao(int linha, int coluna) {
        if (!jogando) {
            JOptionPane.showMessageDialog(this, "Resolva primeiro!");
            return;
        }

        int pos = linha * 3 + coluna;
        int zeroPos = estado.zeroIndex;
        int zeroLinha = zeroPos / 3;
        int zeroColuna = zeroPos % 3;

        int dist = Math.abs(linha - zeroLinha) + Math.abs(coluna - zeroColuna);
        if (dist == 1) {
            int[] newTiles = estado.tiles.clone();
            newTiles[zeroPos] = newTiles[pos];
            newTiles[pos] = 0;
            estado = new PuzzleState(newTiles);
            atualizarTela();

            if (estado.isGoal()) {
                jogando = false;
                lblInfo.setText("Ganhou!");
                JOptionPane.showMessageDialog(this, "Parabens!");
            }
        }
    }

    private void atualizarTela() {
        int[] tiles = estado.tiles;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int valor = tiles[i * 3 + j];
                JButton btn = botoes[i][j];
                if (valor == 0) {
                    btn.setText("");
                    btn.setBackground(Color.GRAY);
                } else {
                    btn.setText(String.valueOf(valor));
                    btn.setBackground(Color.BLUE);
                }
            }
        }
    }

    private void resolver() {
        if (estado.isGoal()) {
            txtResultado.setText("Ja resolvido!");
            return;
        }

        btnResolver.setEnabled(false);
        txtResultado.setText("Resolvendo...\n");

        new Thread(() -> {
            int sel = cmbAlgoritmo.getSelectedIndex();
            Resultado res = null;

            switch (sel) {
                case 0 -> {
                    res = bfs(estado);
                    txtResultado.append("BFS\n\n");
                }
                case 1 -> {
                    res = gulosa(estado, EightPuzzle::hManhattan);
                    txtResultado.append("GULOSA\n\n");
                }
                case 2 -> {
                    compararAstar();
                    SwingUtilities.invokeLater(() -> btnResolver.setEnabled(true));
                    return;
                }
            }

            if (res != null) {
                mostrarResultado(res);
            }

            SwingUtilities.invokeLater(() -> btnResolver.setEnabled(true));
        }).start();
    }

    private void compararAstar() {
        Resultado resMisplaced = aStar(estado, EightPuzzle::hForaLugar);
        Resultado resManhattan = aStar(estado, EightPuzzle::hManhattan);
        Resultado resAgressiva = aStar(estado, EightPuzzle::hAgressivo);

        StringBuilder sb = new StringBuilder();
        sb.append("=== COMPARACAO A* COM 3 HEURISTICAS ===\n\n");

        if (resMisplaced.caminho != null) {
            sb.append("--- A* COM HEURISTICA: PEÇAS FORA DO LUGAR ---\n");
            sb.append("Passos: ").append(resMisplaced.caminho.size() - 1).append("\n");
            sb.append("Nos visitados: ").append(resMisplaced.nosVisitados).append("\n");
            sb.append("Tempo: ").append(resMisplaced.tempoMs).append(" ms\n\n");
        } else {
            sb.append("--- A* COM HEURISTICA: PEÇAS FORA DO LUGAR ---\n");
            sb.append("Sem solucao\n\n");
        }

        if (resManhattan.caminho != null) {
            sb.append("--- A* COM HEURISTICA: MANHATTAN ---\n");
            sb.append("Passos: ").append(resManhattan.caminho.size() - 1).append("\n");
            sb.append("Nos visitados: ").append(resManhattan.nosVisitados).append("\n");
            sb.append("Tempo: ").append(resManhattan.tempoMs).append(" ms\n\n");
        } else {
            sb.append("--- A* COM HEURISTICA: MANHATTAN ---\n");
            sb.append("Sem solucao\n\n");
        }

        if (resAgressiva.caminho != null) {
            sb.append("--- A* COM HEURISTICA: AGRESSIVA (2x MANHATTAN) ---\n");
            sb.append("Passos: ").append(resAgressiva.caminho.size() - 1).append("\n");
            sb.append("Nos visitados: ").append(resAgressiva.nosVisitados).append("\n");
            sb.append("Tempo: ").append(resAgressiva.tempoMs).append(" ms\n\n");
        } else {
            sb.append("--- A* COM HEURISTICA: AGRESSIVA (2x MANHATTAN) ---\n");
            sb.append("Sem solucao\n\n");
        }

        sb.append("=== ANALISE COMPARATIVA ===\n\n");

        int menorNos = Math.min(resMisplaced.nosVisitados, 
                    Math.min(resManhattan.nosVisitados, resAgressiva.nosVisitados));
        int maiorNos = Math.max(resMisplaced.nosVisitados, 
                    Math.max(resManhattan.nosVisitados, resAgressiva.nosVisitados));

        long menorTempo = Math.min(resMisplaced.tempoMs, 
                       Math.min(resManhattan.tempoMs, resAgressiva.tempoMs));
        long maiorTempo = Math.max(resMisplaced.tempoMs, 
                       Math.max(resManhattan.tempoMs, resAgressiva.tempoMs));

        sb.append("Menor numero de nos visitados: ").append(menorNos).append("\n");
        sb.append("Maior numero de nos visitados: ").append(maiorNos).append("\n");
        sb.append("Diferenca: ").append(maiorNos - menorNos).append(" nos\n\n");

        sb.append("Menor tempo: ").append(menorTempo).append(" ms\n");
        sb.append("Maior tempo: ").append(maiorTempo).append(" ms\n");
        sb.append("Diferenca: ").append(maiorTempo - menorTempo).append(" ms\n\n");

        if (resMisplaced.nosVisitados == menorNos) {
            sb.append("Melhor em nos visitados: Peças Fora do Lugar\n");
        } else if (resManhattan.nosVisitados == menorNos) {
            sb.append("Melhor em nos visitados: Manhattan\n");
        } else {
            sb.append("Melhor em nos visitados: Agressiva\n");
        }

        if (resMisplaced.tempoMs == menorTempo) {
            sb.append("Mais rapida: Peças Fora do Lugar\n");
        } else if (resManhattan.tempoMs == menorTempo) {
            sb.append("Mais rapida: Manhattan\n");
        } else {
            sb.append("Mais rapida: Agressiva\n");
        }

        txtResultado.setText(sb.toString());
    }

    private void mostrarResultado(Resultado res) {
        StringBuilder sb = new StringBuilder();

        if (res.caminho == null) {
            sb.append("Sem solucao\n");
        } else {
            sb.append("Passos: ").append(res.caminho.size() - 1).append("\n");
            sb.append("Nos: ").append(res.nosVisitados).append("\n");
            sb.append("Tempo: ").append(res.tempoMs).append(" ms\n\n");

            sb.append("Caminho:\n\n");
            int passo = 0;
            for (PuzzleState s : res.caminho) {
                sb.append("Passo ").append(passo).append(":\n");
                for (int i = 0; i < 9; i++) {
                    sb.append(s.tiles[i] == 0 ? "_" : s.tiles[i]);
                    if (i % 3 == 2) sb.append("\n");
                    else sb.append(" ");
                }
                sb.append("\n");
                passo++;
            }
        }

        sb.append("\nNos: ").append(res.nosVisitados).append("\n");
        sb.append("Tempo: ").append(res.tempoMs).append(" ms\n");

        txtResultado.setText(sb.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            EightPuzzle gui = new EightPuzzle();
            gui.setVisible(true);
        });
    }
}
