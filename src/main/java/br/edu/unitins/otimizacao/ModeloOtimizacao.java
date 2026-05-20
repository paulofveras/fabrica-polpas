package br.edu.unitins.otimizacao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.ojalgo.optimisation.ExpressionsBasedModel;
import org.ojalgo.optimisation.Expression;
import org.ojalgo.optimisation.Optimisation;
import org.ojalgo.optimisation.Variable;

/**
 * Monta e resolve o MILP da Fábrica Sabor do Norte usando ojAlgo.
 *
 * Tradução literal da modelagem da Iara (seção 2 do trabalho):
 *
 *   max  Z = Σ lucro_i · x_i
 *
 *   s.a.
 *     Σ kg_fruta_i        · x_i  ≤ 7800   (fruta)
 *     Σ horas_batedeira_i · x_i  ≤  340   (batedeira)
 *     Σ horas_envase_i    · x_i  ≤  290   (envase)
 *     x_acerola + x_goiaba       ≥   30   (contrato escolar)
 *     x_cupuacu - x_caju - x_manga ≤ 0    (mix de cupuaçu)
 *     x_i - M_i · y_i             ≤   0   ∀ i  (linearização)
 *     Σ y_i                       ≥   4   (diversidade comercial)
 *     0 ≤ x_i ≤ M_i,  x_i ∈ Z
 *     y_i ∈ {0,1}
 */
public class ModeloOtimizacao {

    // Limites globais de recursos (parâmetros fixos do problema).
    public static final double LIMITE_FRUTA = 7800.0;
    public static final double LIMITE_BATEDEIRA = 340.0;
    public static final double LIMITE_ENVASE = 290.0;

    // Constantes do contrato escolar e diversidade.
    public static final int MIN_CONTRATO_ESCOLAR = 30;
    public static final int MIN_TIPOS_ATIVOS = 4;

    // Nomes esperados no CSV (devem casar com os do arquivo após a leitura).
    public static final String NOME_ACEROLA = "Acerola 1kg";
    public static final String NOME_CAJU    = "Caju 1kg";
    public static final String NOME_CUPUACU = "Cupuaçu 1kg";
    public static final String NOME_GOIABA  = "Goiaba 1kg";
    public static final String NOME_MANGA   = "Manga 1kg";

    private final List<Produto> produtos;
    private final Map<String, Integer> indicePorNome;

    private ExpressionsBasedModel model;
    private Variable[] x;
    private Variable[] y;
    private Optimisation.Result resultado;

    public ModeloOtimizacao(List<Produto> produtos) {
        if (produtos == null || produtos.size() != 5) {
            throw new IllegalArgumentException(
                    "Esperados 5 produtos consolidados do CSV, mas vieram "
                            + (produtos == null ? "null" : produtos.size()));
        }
        this.produtos = produtos;
        this.indicePorNome = new HashMap<>();
        for (int i = 0; i < produtos.size(); i++) {
            indicePorNome.put(produtos.get(i).getNome(), i);
        }
        verificarNomesEsperados();
    }

    private void verificarNomesEsperados() {
        for (String esperado : new String[]{
                NOME_ACEROLA, NOME_CAJU, NOME_CUPUACU, NOME_GOIABA, NOME_MANGA}) {
            if (!indicePorNome.containsKey(esperado)) {
                throw new IllegalStateException(
                        "Produto esperado não encontrado no CSV: '" + esperado + "'. "
                                + "Confirme a grafia exata (incluindo acentos).");
            }
        }
    }

    public Optimisation.Result resolver() {
        construir();
        resultado = model.maximise();
        return resultado;
    }

    private void construir() {
        model = new ExpressionsBasedModel();

        int n = produtos.size();
        x = new Variable[n];
        y = new Variable[n];

        // ---------- Variáveis de decisão ----------
        // x_i ∈ Z, 0 ≤ x_i ≤ M_i  (M_i = demanda máxima do produto i, lida do CSV)
        // O coeficiente do lucro vai direto no .weight(), formando a função objetivo:
        //   max Z = Σ lucro_i · x_i
        for (int i = 0; i < n; i++) {
            Produto p = produtos.get(i);
            x[i] = model.addVariable("x_" + sanitizar(p.getNome()))
                    .integer(true)
                    .lower(0)
                    .upper(p.getDemandaMaxima())
                    .weight(p.getLucro());
        }

        // y_i ∈ {0,1}  — binárias auxiliares para a restrição de diversidade
        for (int i = 0; i < n; i++) {
            Produto p = produtos.get(i);
            y[i] = model.addVariable("y_" + sanitizar(p.getNome())).binary();
        }

        // ---------- Restrições ----------

        // Restrição 1 - Disponibilidade de fruta:
        //   55·x1 + 52·x2 + 60·x3 + 50·x4 + 54·x5 ≤ 7800
        Expression fruta = model.addExpression("fruta_kg").upper(LIMITE_FRUTA);
        for (int i = 0; i < n; i++) {
            fruta.set(x[i], produtos.get(i).getKgFruta());
        }

        // Restrição 2 - Capacidade da batedeira:
        //   2,4·x1 + 2,1·x2 + 2,6·x3 + 2,0·x4 + 2,3·x5 ≤ 340
        Expression batedeira = model.addExpression("batedeira_h").upper(LIMITE_BATEDEIRA);
        for (int i = 0; i < n; i++) {
            batedeira.set(x[i], produtos.get(i).getHorasBatedeira());
        }

        // Restrição 3 - Capacidade de envase:
        //   1,8·x1 + 1,7·x2 + 1,9·x3 + 1,6·x4 + 1,8·x5 ≤ 290
        Expression envase = model.addExpression("envase_h").upper(LIMITE_ENVASE);
        for (int i = 0; i < n; i++) {
            envase.set(x[i], produtos.get(i).getHorasEnvase());
        }

        // Restrição 4 - Demanda máxima por produto:
        //   x_i ≤ M_i
        // Já está embutida em Variable.upper(M_i), mas também adicionamos como expressão
        // explícita para que apareça no modelo e fique fácil de inspecionar.
        for (int i = 0; i < n; i++) {
            Produto p = produtos.get(i);
            model.addExpression("demanda_max_" + sanitizar(p.getNome()))
                    .upper(p.getDemandaMaxima())
                    .set(x[i], 1.0);
        }

        // Restrição 5 - Contrato escolar:
        //   x_acerola + x_goiaba ≥ 30
        Expression contrato = model.addExpression("contrato_escolar").lower(MIN_CONTRATO_ESCOLAR);
        contrato.set(x[idx(NOME_ACEROLA)], 1.0);
        contrato.set(x[idx(NOME_GOIABA)], 1.0);

        // Restrição 6 - Mix de cupuaçu:
        //   x_cupuacu ≤ x_caju + x_manga
        //   ⇔ x_cupuacu - x_caju - x_manga ≤ 0
        Expression mixCupuacu = model.addExpression("mix_cupuacu").upper(0.0);
        mixCupuacu.set(x[idx(NOME_CUPUACU)],  1.0);
        mixCupuacu.set(x[idx(NOME_CAJU)],    -1.0);
        mixCupuacu.set(x[idx(NOME_MANGA)],   -1.0);

        // Restrição 7 - Linearização (Big-M apertado: M_i = demanda máxima do produto):
        //   x_i ≤ M_i · y_i   ⇔   x_i - M_i · y_i ≤ 0
        for (int i = 0; i < n; i++) {
            Produto p = produtos.get(i);
            Expression link = model.addExpression("link_" + sanitizar(p.getNome())).upper(0.0);
            link.set(x[i], 1.0);
            link.set(y[i], -1.0 * p.getDemandaMaxima());
        }

        // Restrição 7b - Lado oposto da linearização (y_i = 1 ⇒ x_i ≥ 1):
        //   x_i ≥ y_i   ⇔   y_i - x_i ≤ 0
        // Necessário para que ∑ y_i ≥ 4 implique de fato 4 sabores com produção
        // positiva (sem isso, o solver pode marcar y_i = 1 com x_i = 0).
        // Como x_i é inteiro, basta exigir x_i ≥ 1 quando y_i = 1.
        for (int i = 0; i < n; i++) {
            Produto p = produtos.get(i);
            Expression ativacao = model.addExpression("ativacao_" + sanitizar(p.getNome())).upper(0.0);
            ativacao.set(y[i], 1.0);
            ativacao.set(x[i], -1.0);
        }

        // Restrição 8 - Diversidade comercial:
        //   Σ y_i ≥ 4
        Expression diversidade = model.addExpression("diversidade").lower(MIN_TIPOS_ATIVOS);
        for (int i = 0; i < n; i++) {
            diversidade.set(y[i], 1.0);
        }
    }

    private int idx(String nome) {
        Integer i = indicePorNome.get(nome);
        if (i == null) {
            throw new IllegalStateException("Produto não encontrado: " + nome);
        }
        return i;
    }

    private static String sanitizar(String nome) {
        return nome.replace(' ', '_').replace("ç", "c").replace("Ç", "C");
    }

    // ----- Acessos para o App.java imprimir o resultado -----

    public List<Produto> getProdutos() {
        return produtos;
    }

    public Variable[] getX() {
        return x;
    }

    public Variable[] getY() {
        return y;
    }

    public ExpressionsBasedModel getModel() {
        return model;
    }

    public Optimisation.Result getResultado() {
        return resultado;
    }

    public int getIndice(String nome) {
        return idx(nome);
    }
}
