package br.edu.unitins.otimizacao;

/**
 * Modelo de domínio para um sabor de polpa (produto i do modelo).
 *
 * Cada instância carrega os coeficientes da modelagem da Iara
 * (lucro, consumo de fruta, horas de batedeira, horas de envase)
 * e a demanda máxima (M_i), consolidada a partir do CSV.
 */
public class Produto {

    private final String nome;
    private final double lucro;
    private final double kgFruta;
    private final double horasBatedeira;
    private final double horasEnvase;
    private final int demandaMaxima;

    public Produto(String nome,
                   double lucro,
                   double kgFruta,
                   double horasBatedeira,
                   double horasEnvase,
                   int demandaMaxima) {
        this.nome = nome;
        this.lucro = lucro;
        this.kgFruta = kgFruta;
        this.horasBatedeira = horasBatedeira;
        this.horasEnvase = horasEnvase;
        this.demandaMaxima = demandaMaxima;
    }

    public String getNome() {
        return nome;
    }

    public double getLucro() {
        return lucro;
    }

    public double getKgFruta() {
        return kgFruta;
    }

    public double getHorasBatedeira() {
        return horasBatedeira;
    }

    public double getHorasEnvase() {
        return horasEnvase;
    }

    public int getDemandaMaxima() {
        return demandaMaxima;
    }

    @Override
    public String toString() {
        return String.format(
                "Produto{%s | lucro=%.2f | fruta=%.1fkg | bat=%.2fh | env=%.2fh | dem.máx=%d}",
                nome, lucro, kgFruta, horasBatedeira, horasEnvase, demandaMaxima);
    }
}
