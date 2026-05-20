# Fábrica Sabor do Norte — Plano Ótimo de Produção

Trabalho A2 da disciplina **Otimização de Sistemas** — Bacharelado em Sistemas de Informação, UNITINS. Implementação em Java de um problema de **mix de produção** de polpas de fruta, formulado como **Programação Linear Inteira Mista (PLIM)** e resolvido com a biblioteca **ojAlgo**.

## Identificação

- **Disciplina:** Otimização de Sistemas
- **Professor:** Alysson
- **Curso:** Bacharelado em Sistemas de Informação — UNITINS
- **Grupo:** 02
- **Tema:** Fábrica de polpas de fruta do Tocantins
- **Integrantes:**
  - Paulo Fernando Mourão Veras Filho
  - Iara Martins Ferro
  - Fabriny Custódio

## Conteúdo do pacote

Checklist do que está incluído nesta entrega:

- [x] `pom.xml` — configuração do Maven (Java 17 + ojAlgo 56.2.1)
- [x] `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` — Maven Wrapper (não exige Maven instalado)
- [x] `dados.csv` — arquivo de entrada com os 350 registros do problema
- [x] `src/main/java/br/edu/unitins/otimizacao/` — código-fonte Java (4 classes)
- [x] `tex/relatorio.pdf` — **relatório final em formato ABNT** (13 páginas)
- [x] `tex/relatorio.tex` + `tex/referencias.bib` — fontes LaTeX do relatório (reprodutibilidade)
- [x] `README.md` — este arquivo

## Pré-requisitos

- [x] **JDK 17 ou superior** instalado (`java -version` deve retornar 17+)
- [ ] Maven *não* precisa estar instalado — o **Maven Wrapper** incluído baixa a versão correta na primeira execução
- [ ] Acesso à internet na primeira execução (para o Maven Wrapper baixar dependências; depois roda offline)

## Como executar

A partir da raiz do projeto:

### Windows (PowerShell, CMD ou Git Bash)

```bat
.\mvnw.cmd clean compile exec:java
```

### Linux / macOS

```sh
./mvnw clean compile exec:java
```

A primeira execução leva 1 a 2 minutos (baixa Maven + ojAlgo). Execuções subsequentes saem em segundos.

## O que o programa faz

Checklist de funcionalidade implementada:

- [x] **Lê** o arquivo `dados.csv` na raiz do projeto (UTF-8, separador `;`)
- [x] **Consolida** múltiplas linhas por produto, agrupando por nome e contando linhas como demanda máxima
- [x] **Valida** que os coeficientes de cada produto são coerentes entre suas linhas
- [x] **Constrói** o modelo MILP no `ExpressionsBasedModel` do ojAlgo, com:
  - [x] Função objetivo: maximizar lucro semanal $Z = \sum_i \text{lucro}_i \cdot x_i$
  - [x] Restrição de disponibilidade de fruta (≤ 7800 kg)
  - [x] Restrição de capacidade da batedeira (≤ 340 h)
  - [x] Restrição de capacidade de envase (≤ 290 h)
  - [x] Restrição de demanda máxima por produto
  - [x] Contrato escolar: Acerola + Goiaba ≥ 30
  - [x] Mix de cupuaçu: Cupuaçu ≤ Caju + Manga
  - [x] Linearização Big-M de **dois lados** (`x_i ≤ M_i·y_i` e `x_i ≥ y_i`)
  - [x] Diversidade comercial: pelo menos 4 sabores ativos
  - [x] Integralidade de `x_i` e binariedade de `y_i`
- [x] **Resolve** via `model.maximise()` (branch-and-bound do ojAlgo)
- [x] **Imprime** no console um relatório legível com:
  - [x] Status da solução (`OPTIMAL` / `INFEASIBLE`)
  - [x] Lucro total semanal
  - [x] Lotes de cada sabor
  - [x] Uso de cada recurso e folga remanescente
  - [x] Atendimento percentual de demanda por produto
  - [x] Verificação explícita de cada restrição (OK / VIOLADO)

## Saída esperada (execução com `dados.csv` fornecido)

```
========================================================
  FÁBRICA SABOR DO NORTE - PLANO ÓTIMO DE PRODUÇÃO
========================================================

Status da solução: OPTIMAL
Lucro total semanal: R$ 10252,00

Plano de produção:
  - Acerola 1kg:   68 lotes
  - Caju 1kg:       1 lotes
  - Cupuaçu 1kg:    0 lotes
  - Goiaba 1kg:    78 lotes
  - Manga 1kg:      2 lotes

Total de lotes produzidos: 149
Tipos de polpa com produção positiva: 4

Uso de recursos:
  - Fruta:      7800,0 / 7800,0 kg  (100,0%)   [folga:    0,0 kg]
  - Batedeira:   325,9 / 340,0 h   ( 95,9%)   [folga:   14,1 h]
  - Envase:      252,5 / 290,0 h   ( 87,1%)   [folga:   37,5 h]

Atendimento de demanda:
  - Acerola 1kg:   68/70   ( 97,1%)
  - Caju 1kg:       1/65   (  1,5%)
  - Cupuaçu 1kg:    0/60   (  0,0%)
  - Goiaba 1kg:    78/80   ( 97,5%)
  - Manga 1kg:      2/75   (  2,7%)

Verificação de restrições:
  - Contrato escolar (Acerola + Goiaba ≥ 30): 146  [OK]
  - Cupuaçu ≤ Caju + Manga: 0 ≤ 3           [OK]
  - Diversidade (≥ 4 tipos ativos): 4 tipos    [OK]

========================================================
```

## Estrutura do código

```
src/main/java/br/edu/unitins/otimizacao/
├── App.java                 → ponto de entrada (orquestra leitura → modelagem → impressão)
├── Produto.java             → POJO com os 5 coeficientes técnico-econômicos
├── LeitorCSV.java           → lê dados.csv e consolida linhas por produto
└── ModeloOtimizacao.java    → traduz o modelo matemático para ojAlgo
```

Cada restrição em [ModeloOtimizacao.java](src/main/java/br/edu/unitins/otimizacao/ModeloOtimizacao.java) está comentada referenciando a equação correspondente na Seção 3 (Modelagem do problema) de [tex/relatorio.pdf](tex/relatorio.pdf), facilitando a leitura cruzada entre relatório e código.

## Como testar

Para validar manualmente que a solução está correta:

- [x] **Lucro total**: 72·68 + 68·1 + 75·0 + 66·78 + 70·2 = **10252** ✓
- [x] **Fruta**: 55·68 + 52·1 + 60·0 + 50·78 + 54·2 = **7800** ≤ 7800 ✓
- [x] **Batedeira**: 2,4·68 + 2,1·1 + 2,6·0 + 2,0·78 + 2,3·2 = **325,9** ≤ 340 ✓
- [x] **Envase**: 1,8·68 + 1,7·1 + 1,9·0 + 1,6·78 + 1,8·2 = **252,5** ≤ 290 ✓
- [x] **Contrato escolar**: 68 + 78 = 146 ≥ 30 ✓
- [x] **Mix cupuaçu**: 0 ≤ 1 + 2 = 3 ✓
- [x] **Diversidade**: 4 produtos com `x > 0` ≥ 4 ✓
- [x] **Integralidade**: todos os `x_i` são inteiros não negativos ✓

## Tecnologias

| Componente | Versão | Papel |
|------------|--------|-------|
| Java       | 17+    | Linguagem |
| Maven      | 3.9.x  | Build (via Maven Wrapper, embutido) |
| ojAlgo     | 56.2.1 | Resolvedor MILP |
| abnTeX2    | 1.9+   | Formatação ABNT do relatório (apenas para geração do PDF) |

## Relatório

O relatório completo em formato ABNT está em **[`tex/relatorio.pdf`](tex/relatorio.pdf)** (13 páginas). Contém todas as 8 seções exigidas pelo enunciado:

0. Identificação do grupo
1. Introdução
2. Modelagem do problema
3. Aplicação da otimização em Java
4. Análise dos resultados
5. Dificuldades encontradas
6. Conclusão
7. Referências

As fontes LaTeX estão em `tex/relatorio.tex` (com `tex/referencias.bib` para a bibliografia) para fins de reprodutibilidade — não é necessário recompilar o PDF para avaliação.
