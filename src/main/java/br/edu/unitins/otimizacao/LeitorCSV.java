package br.edu.unitins.otimizacao;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê o arquivo dados.csv e consolida múltiplas linhas por produto
 * em uma lista de {@link Produto}.
 *
 * Regra de consolidação (conforme PROMPT.md / modelagem da Iara):
 *   - cada linha do CSV representa um lote potencial daquele produto;
 *   - a demanda máxima de cada produto é a CONTAGEM de linhas com aquele nome;
 *   - os demais coeficientes (lucro, kg de fruta, horas de batedeira/envase)
 *     são iguais em todas as linhas do mesmo produto — usamos a primeira
 *     ocorrência e validamos que as demais não divergem.
 */
public class LeitorCSV {

    private static final String SEPARADOR = ";";

    public List<Produto> ler(Path caminho) throws IOException {
        Map<String, Acumulador> agregados = new LinkedHashMap<>();

        try (BufferedReader br = Files.newBufferedReader(caminho, StandardCharsets.UTF_8)) {
            String linha = br.readLine();
            if (linha == null) {
                throw new IOException("Arquivo CSV vazio: " + caminho);
            }
            // Pula o cabeçalho:
            // produto;lucro_unitario;kg_fruta;horas_batedeira;horas_envase;demanda_maxima

            int numeroLinha = 1;
            while ((linha = br.readLine()) != null) {
                numeroLinha++;
                String trimmed = linha.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                String[] campos = trimmed.split(SEPARADOR, -1);
                if (campos.length < 6) {
                    throw new IOException(
                            "Linha " + numeroLinha + " mal formada (esperado 6 campos): " + linha);
                }

                String nome = campos[0].trim();
                double lucro = Double.parseDouble(campos[1].trim().replace(",", "."));
                double kgFruta = Double.parseDouble(campos[2].trim().replace(",", "."));
                double horasBatedeira = Double.parseDouble(campos[3].trim().replace(",", "."));
                double horasEnvase = Double.parseDouble(campos[4].trim().replace(",", "."));
                // campos[5] (demanda_maxima por linha) é ignorado:
                // a demanda real do produto é a contagem de linhas.

                Acumulador acc = agregados.get(nome);
                if (acc == null) {
                    acc = new Acumulador(nome, lucro, kgFruta, horasBatedeira, horasEnvase);
                    agregados.put(nome, acc);
                } else {
                    acc.validarCoeficientes(numeroLinha, lucro, kgFruta, horasBatedeira, horasEnvase);
                }
                acc.contador++;
            }
        }

        List<Produto> produtos = new ArrayList<>(agregados.size());
        for (Acumulador acc : agregados.values()) {
            produtos.add(new Produto(
                    acc.nome,
                    acc.lucro,
                    acc.kgFruta,
                    acc.horasBatedeira,
                    acc.horasEnvase,
                    acc.contador));
        }
        return produtos;
    }

    private static final class Acumulador {
        final String nome;
        final double lucro;
        final double kgFruta;
        final double horasBatedeira;
        final double horasEnvase;
        int contador = 0;

        Acumulador(String nome, double lucro, double kgFruta,
                   double horasBatedeira, double horasEnvase) {
            this.nome = nome;
            this.lucro = lucro;
            this.kgFruta = kgFruta;
            this.horasBatedeira = horasBatedeira;
            this.horasEnvase = horasEnvase;
        }

        void validarCoeficientes(int numeroLinha,
                                 double lucro, double kgFruta,
                                 double horasBatedeira, double horasEnvase) {
            if (!iguais(this.lucro, lucro)
                    || !iguais(this.kgFruta, kgFruta)
                    || !iguais(this.horasBatedeira, horasBatedeira)
                    || !iguais(this.horasEnvase, horasEnvase)) {
                throw new IllegalStateException(
                        "Coeficientes divergentes para o produto '" + nome
                                + "' na linha " + numeroLinha
                                + " — todas as linhas de um mesmo produto devem ter os mesmos valores.");
            }
        }

        private static boolean iguais(double a, double b) {
            return Math.abs(a - b) < 1e-9;
        }
    }
}
