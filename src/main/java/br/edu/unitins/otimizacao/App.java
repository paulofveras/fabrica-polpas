package br.edu.unitins.otimizacao;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

import org.ojalgo.optimisation.Optimisation;
import org.ojalgo.optimisation.Variable;

/**
 * Ponto de entrada. Orquestra:
 *   1) leitura/consolidação do CSV;
 *   2) montagem e resolução do MILP em ojAlgo;
 *   3) impressão formatada da solução para uso na Seção 4 do relatório.
 */
public class App {

    private static final Locale LOC = Locale.of("pt", "BR");

    public static void main(String[] args) {
        // Garante UTF-8 no console mesmo em terminais Windows com code page legada (cp850).
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        Path csv = Paths.get(args.length > 0 ? args[0] : "dados.csv");

        List<Produto> produtos;
        try {
            produtos = new LeitorCSV().ler(csv);
        } catch (Exception e) {
            System.err.println("Falha ao ler o CSV (" + csv.toAbsolutePath() + "): " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
            return;
        }

        ModeloOtimizacao modelo = new ModeloOtimizacao(produtos);
        Optimisation.Result resultado = modelo.resolver();

        imprimirSolucao(modelo, resultado);
    }

    private static void imprimirSolucao(ModeloOtimizacao modelo, Optimisation.Result resultado) {
        List<Produto> produtos = modelo.getProdutos();
        Variable[] x = modelo.getX();
        Variable[] y = modelo.getY();

        int[] lotes = new int[produtos.size()];
        double lucroTotal = 0.0;
        int tiposAtivos = 0;
        int totalLotes = 0;
        for (int i = 0; i < produtos.size(); i++) {
            lotes[i] = (int) Math.round(x[i].getValue().doubleValue());
            lucroTotal += lotes[i] * produtos.get(i).getLucro();
            if (lotes[i] > 0) tiposAtivos++;
            totalLotes += lotes[i];
        }

        double usoFruta = 0, usoBat = 0, usoEnv = 0;
        for (int i = 0; i < produtos.size(); i++) {
            Produto p = produtos.get(i);
            usoFruta += lotes[i] * p.getKgFruta();
            usoBat   += lotes[i] * p.getHorasBatedeira();
            usoEnv   += lotes[i] * p.getHorasEnvase();
        }

        StringBuilder sb = new StringBuilder();
        String linha = "========================================================";

        sb.append(linha).append('\n');
        sb.append("  FÁBRICA SABOR DO NORTE - PLANO ÓTIMO DE PRODUÇÃO\n");
        sb.append(linha).append('\n');
        sb.append('\n');
        sb.append(String.format("Status da solução: %s%n", resultado.getState()));
        sb.append(String.format(LOC, "Lucro total semanal: R$ %.2f%n", lucroTotal));
        sb.append('\n');
        sb.append("Plano de produção:\n");
        int largura = larguraMaiorNome(produtos);
        for (int i = 0; i < produtos.size(); i++) {
            Produto p = produtos.get(i);
            sb.append(String.format("  - %-" + largura + "s  %3d lotes%n", p.getNome() + ":", lotes[i]));
        }
        sb.append('\n');
        sb.append(String.format(LOC, "Total de lotes produzidos: %d%n", totalLotes));
        sb.append(String.format(LOC, "Tipos de polpa com produção positiva: %d%n", tiposAtivos));
        sb.append('\n');

        sb.append("Uso de recursos:\n");
        sb.append(linhaRecurso("Fruta",     usoFruta, ModeloOtimizacao.LIMITE_FRUTA,     "kg"));
        sb.append(linhaRecurso("Batedeira", usoBat,   ModeloOtimizacao.LIMITE_BATEDEIRA, "h"));
        sb.append(linhaRecurso("Envase",    usoEnv,   ModeloOtimizacao.LIMITE_ENVASE,    "h"));
        sb.append('\n');

        sb.append("Atendimento de demanda:\n");
        for (int i = 0; i < produtos.size(); i++) {
            Produto p = produtos.get(i);
            double pct = p.getDemandaMaxima() == 0 ? 0 : 100.0 * lotes[i] / p.getDemandaMaxima();
            sb.append(String.format(LOC, "  - %-" + largura + "s  %3d/%-3d  (%5.1f%%)%n",
                    p.getNome() + ":", lotes[i], p.getDemandaMaxima(), pct));
        }
        sb.append('\n');

        // Verificação de restrições — útil pra defesa e relatório.
        sb.append("Verificação de restrições:\n");

        int iAcerola = modelo.getIndice(ModeloOtimizacao.NOME_ACEROLA);
        int iGoiaba  = modelo.getIndice(ModeloOtimizacao.NOME_GOIABA);
        int iCaju    = modelo.getIndice(ModeloOtimizacao.NOME_CAJU);
        int iCupuacu = modelo.getIndice(ModeloOtimizacao.NOME_CUPUACU);
        int iManga   = modelo.getIndice(ModeloOtimizacao.NOME_MANGA);

        int contrato = lotes[iAcerola] + lotes[iGoiaba];
        sb.append(String.format(LOC,
                "  - Contrato escolar (Acerola + Goiaba ≥ %d): %d  [%s]%n",
                ModeloOtimizacao.MIN_CONTRATO_ESCOLAR, contrato,
                contrato >= ModeloOtimizacao.MIN_CONTRATO_ESCOLAR ? "OK" : "VIOLADO"));

        int somaCajuManga = lotes[iCaju] + lotes[iManga];
        sb.append(String.format(LOC,
                "  - Cupuaçu ≤ Caju + Manga: %d ≤ %d           [%s]%n",
                lotes[iCupuacu], somaCajuManga,
                lotes[iCupuacu] <= somaCajuManga ? "OK" : "VIOLADO"));

        int yAtivos = 0;
        for (int i = 0; i < y.length; i++) {
            if (Math.round(y[i].getValue().doubleValue()) == 1) yAtivos++;
        }
        sb.append(String.format(LOC,
                "  - Diversidade (≥ %d tipos ativos): %d tipos    [%s]%n",
                ModeloOtimizacao.MIN_TIPOS_ATIVOS, yAtivos,
                yAtivos >= ModeloOtimizacao.MIN_TIPOS_ATIVOS ? "OK" : "VIOLADO"));

        sb.append('\n');
        sb.append(linha).append('\n');

        System.out.print(sb);
    }

    private static String linhaRecurso(String nome, double uso, double limite, String unidade) {
        double pct = limite == 0 ? 0 : 100.0 * uso / limite;
        double folga = limite - uso;
        return String.format(LOC,
                "  - %-10s %7.1f / %5.1f %-2s  (%5.1f%%)   [folga: %6.1f %s]%n",
                nome + ":", uso, limite, unidade, pct, folga, unidade);
    }

    private static int larguraMaiorNome(List<Produto> produtos) {
        int max = 0;
        for (Produto p : produtos) {
            max = Math.max(max, p.getNome().length() + 1); // +1 pelo ':'
        }
        return max;
    }
}
