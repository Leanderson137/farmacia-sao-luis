# Farmácia São Luís — Sistema de gestão

Sistema da Farmácia São Luís (Horizonte/CE): vendas (PDV), estoque por lote, compras, financeiro,
medicamentos controlados e fila de NFC-e. Feito para uma única loja: **não tem login nem abertura de caixa**.

- **backend/**: API em Java 21 + Spring Boot 4 com Maven (monólito modular, dividido por área do negócio) + PostgreSQL
- **frontend/**: telas em TypeScript + React + Next.js + Bootstrap, separadas da API (chamam a API por HTTP)

### Sem login: o que isso significa

- Quem abre o sistema no computador da loja já usa tudo. Todas as operações ficam registradas em nome da
  farmácia (um operador único criado automaticamente).
- Por isso a API só aceita conexões **do próprio computador** (`HOST=127.0.0.1` no `.env`). Se outro computador
  da loja precisar usar o sistema, troque para `HOST=0.0.0.0` sabendo que qualquer aparelho no Wi-Fi da loja
  passará a ter acesso completo.
- Descontos, cancelamentos e devoluções não pedem PIN; continuam registrados na auditoria.

## Como rodar

Precisa de: **Java 21** (JDK, por exemplo o Temurin 21), **Node.js 20 ou mais novo** e **PostgreSQL**.

1. Crie um banco vazio no PostgreSQL (ex.: `farmacia_sao_luis`). O banco que você já usa continua valendo.
2. Copie `backend/.env.example` para `backend/.env` e preencha os dados do banco (o `.env` de antes serve).
3. Instale as dependências: `npm install` na raiz e em `frontend/`. O backend baixa as dele sozinho na primeira vez.
4. Na raiz: `npm run dev`. Sobe a API em http://127.0.0.1:5000 e as telas em http://127.0.0.1:5174.
   O sistema abre direto em Vendas. No modo de desenvolvimento o Next.js compila cada tela na primeira vez que ela é
   aberta; por isso, ao ligar, `scripts/aquecer.mjs` já abre todas as telas uma vez (aparece "Telas preparadas" no
   terminal). Espere essa mensagem antes de usar.

Para usar no dia a dia, o mais rápido é a versão gerada (sem compilar nada na hora):

```
npm run build        # gera as telas (frontend/out) e o backend (backend/target)
npm start            # liga o backend, que serve as telas e a API em http://127.0.0.1:5000
```

Comandos do backend. O backend usa **Maven** pelo `mvnw` que vem no projeto (não precisa instalar o Maven).
Rode da raiz:

| Comando | O que faz |
|---|---|
| `npm run dev` | liga a API (porta 5000) e as telas (porta 5174) |
| `npm test` | roda os testes (usa o banco `TEST_DATABASE_URL`, que é apagado) |
| `npm run build` | gera as telas e `backend/target/farmacia-sao-luis-2.0.0.jar` |
| `npm run tarefa -- migrar` | aplica as migrações e sai |
| `npm run tarefa -- bancoReset --yes` | APAGA o banco e recria as tabelas |
| `npm run tarefa -- estoqueTeste` | lança o estoque de teste (veja abaixo) |
| `npm run tarefa -- zerarDados` | zera os dados de uso (veja abaixo) |

Direto pelo Maven, em `backend/` (no Windows `mvnw.cmd`): `mvnw spring-boot:run`, `mvnw test`, `mvnw package`.
Na primeira vez o Maven baixa as bibliotecas; depois fica tudo em `~/.m2`.

### Banco de dados (migrações)

As tabelas são criadas pelas migrações em `backend/src/main/resources/db/migration` (Flyway), aplicadas sozinhas ao
ligar a API. Cada mudança futura deve ser um novo arquivo numerado (`V9__descricao.sql`). O banco criado pela versão
anterior (Node.js) é reconhecido: as migrações 1 a 8 já aplicadas são registradas e nada é refeito nem apagado.

Um banco criado pela versão bem antiga (`schema.sql`, sem controle de migrações) é recusado. Como não há dados reais, recrie-o:
```
cd backend
npm run tarefa -- bancoReset --yes   # APAGA todos os dados do banco configurado
```

### Testes

Configure `TEST_DATABASE_URL` no `backend/.env` apontando para um banco **separado** (ele é apagado a cada execução) e rode
`npm test` na raiz. Os testes cobrem o fluxo completo pela API: compra com rateio de frete, venda FEFO com custo
do lote, Pix com taxa, receita de controlado, desconto, devolução, cancelamento, saldo do caixa da loja, inventário,
alertas, DRE, tabelas da ANVISA/CMED e gastos fixos. Um teste à parte confere que nenhum módulo
usa as partes internas de outro nem cria dependência circular.

## Telas

O sistema abre direto em **Vendas**. O menu tem oito itens:

| Tela | O que faz |
|---|---|
| Vendas | PDV em três áreas: busca à esquerda, uma pergunta por vez no centro e o cupom com itens e total à direita. Tudo pelo teclado: setas andam entre as opções, Enter confirma e avança (com a busca vazia, Enter segue para o cliente), Esc volta uma pergunta. Na busca: ↑ ↓ escolhem o produto, `3*` antes do código lança 3 unidades, + − ajustam a quantidade, Delete tira o item, F3 edita o cupom. No dinheiro, Enter com o valor vazio = valor exato. F8 imprime o comprovante, F4 volta para a busca, F2 também avança |
| Histórico | Vendas com lucro, reimpressão do comprovante, cancelamento e devolução |
| Estoque | Produtos com filtros por situação (abaixo do mínimo, perto de vencer, com vencidos, sem estoque, controlados, inativos) e contagem de cada uma; barra de nível com a marca do mínimo; ↑ ↓ e Enter abrem o painel do produto com lotes em ordem de validade e as ações de cada lote. Validade mostra o dinheiro parado por faixa (vencidos, 7, 15, 30 dias). Movimentações agrupadas por dia. Também inventário e tabela da ANVISA |
| Compras | Abas: notas de entrada, pedidos e fornecedores |
| Financeiro | Visão geral (disponível agora, a receber, a pagar, resultado do mês, gráfico do saldo previsto para 30 dias e a agenda de pagamentos e recebimentos); contas a pagar e a receber separadas por vencidas, hoje, próximos 7 dias e mais adiante, com baixa em lote dos repasses de cartão e Pix; **gastos fixos** (aluguel, luz, água, salários, contador...) que geram sozinhos a conta de cada mês, com valor estimado para contas que variam; contas e extrato por dia; fluxo de caixa; resultado (DRE) com margens; taxas da maquininha e categorias |
| Relatórios | Vendas por dia, curva ABC, giro, valor do estoque e perdas |
| Controlados | Livro de registro, receitas retidas e saldos por lote |
| Configurações | Empresa, campanhas, importação das tabelas ANVISA/CMED, notas fiscais e auditoria |

## Tabelas da ANVISA e da CMED

Em **Configurações → Tabelas ANVISA** importe os arquivos públicos, do jeito que são baixados:

- **Lista de preços da CMED** (`.xlsx`, mensal): EAN, registro, laboratório, tipo (genérico/similar/novo), tarja e o
  **Preço Fábrica** na alíquota de ICMS escolhida (Ceará: 20%). A lista PMVG não traz o PMC; se você importar a lista PMC
  da CMED, o PMC também é preenchido.
- **Medicamentos registrados** (dados abertos da ANVISA, `.csv`): situação e vencimento do registro e, quando o arquivo
  informa, a lista da Portaria 344/98.

O sistema reconhece o arquivo pelo conteúdo e substitui a tabela inteira a cada importação (os produtos não mudam).
Com as tabelas importadas:

- **Estoque → Tabela ANVISA** pesquisa por nome, princípio ativo, laboratório ou código de barras e cadastra o produto
  já preenchido (nome, princípio ativo, concentração, apresentação, fabricante, EAN, registro, tipo, tarja e receita).
  Preço de venda, categoria e estoque ficam com a farmácia.
- No cadastro de produto, ao digitar um código de barras da lista, aparece o Preço Fábrica e a opção de preencher.
- Na nota de entrada, o custo acima do Preço Fábrica aparece em vermelho.
- **Cadastrar todos no estoque** (na aba Tabela ANVISA) transforma cada apresentação da lista em produto, com estoque
  zero, estoque mínimo e alerta de validade escolhidos (padrão 20 e 15 dias) e categoria pela classe terapêutica.
  Preço de venda: o PMC, quando a lista importada o tem; senão o Preço Fábrica. Embalagens hospitalares ficam inativas.
  Rodar de novo após importar uma lista nova cadastra só as apresentações novas e atualiza os preços que não foram
  alterados à mão. Produtos nunca comprados não entram em "Abaixo do mínimo".
- Com milhares de produtos, as buscas (vendas, estoque, compras) são feitas no servidor; a lista de Estoque mostra
  200 por vez.
- Dados que os arquivos não trazem (lista de controle da maioria dos psicotrópicos, NCM, categoria) continuam manuais.
  Antibacterianos sistêmicos (classe J1) com retenção de receita já vêm marcados como antimicrobianos.

## Estoque de teste

Para testar o sistema com um estoque variado, rode em `backend/` (com a tabela da ANVISA já cadastrada):

```
npm run tarefa -- estoqueTeste              # ativa ~640 produtos de 22 categorias e lança 1 a 3 lotes em cada
npm run tarefa -- estoqueTeste --remover    # zera os lotes de teste e volta esses produtos para inativos
```

Os produtos são de varejo (preço até R$ 80, sem injetáveis nem embalagem hospitalar) e têm código de barras
real, então dá para bipar no caixa. As quantidades e validades são variadas para aparecerem todos os alertas:
cerca de 20% abaixo do mínimo, uns 80 com lote vencendo em até 60 dias e uns 20 com lote vencido. O custo fica
entre 55% e 80% do preço de venda. Os lotes começam com `T-` e entram como entrada de estoque com o motivo
"Estoque de teste" (não geram contas a pagar). Os valores são sempre os mesmos para o mesmo banco.
Para começar do zero, `npm run tarefa -- bancoReset --yes` apaga tudo (depois importe as tabelas de novo).

## Produtos ativos e inativos

Os produtos cadastrados a partir da tabela da ANVISA entram **inativos**: não aparecem na venda. Cada produto fica
ativo sozinho na primeira nota de entrada lançada em Compras.
Na nota de entrada, a busca de produto mostra também os inativos. Em Estoque, eles ficam no filtro "Inativos".

## Zerar os dados para começar de verdade

Em `backend/`:

```
npm run tarefa -- zerarDados                            # só mostra o que será apagado
npm run tarefa -- zerarDados --yes                      # apaga (inclusive clientes e fornecedores)
npm run tarefa -- zerarDados --yes --manter-cadastros   # apaga, mas mantém clientes, fornecedores e gastos fixos
```

Apaga vendas, estoque (lotes e movimentações), compras e notas, financeiro, inventários, alertas, receitas, campanhas e
a auditoria, e deixa todos os produtos inativos. Mantém as tabelas da ANVISA, os produtos, as categorias e as
configurações. Antes de apagar, grava uma cópia em `backend/backups/antes-de-zerar-AAAA-MM-DD-HHMM.json`.

## Organização do código

### Backend: monólito modular (`backend/src/main/java/br/com/farmaciasaoluis`)

Organizado por **área do negócio** (o módulo) e, dentro dela, **uma pasta por funcionalidade**. Toda pasta tem os
mesmos arquivos, com o nome da funcionalidade na frente (ex.: `produtos/cadastro/`):

| Arquivo | Para que serve |
|---|---|
| `ProdutoEntity` | a tabela como classe Java (`@Entity`, JPA/Hibernate), com campos em português e tipados |
| `ProdutoRepository` | o acesso ao banco (`JpaRepository`): gravar usa a entity; as listas das telas são consultas SQL (`@NativeQuery`) que já devolvem o Response |
| `ProdutoService` | as regras de negócio e a transação (`@Transactional`: se der erro no meio, nada é gravado) |
| `ProdutoController` | as rotas `/api/...`: recebe o Request, valida (`@Valid`) e devolve o Response |
| `dto/ProdutoRequest` | o que a tela envia (record), com as validações (`@NotBlank`, `@Size`, `@Valor`...) e as mensagens em português |
| `dto/ProdutoResponse` | o que a tela recebe (record); os nomes dos campos são os do JSON |
| `dto/ProdutoFiltro` | os filtros da URL (`?search=...&limit=...`), quando a lista tem |

Pastas com mais de uma tabela têm uma entity por tabela (ex.: `VendaEntity`, `VendaItemEntity`, `VendaPagamentoEntity`).
Exceções: `financeiro/dre`, `financeiro/fluxocaixa` e `relatorios/` não têm tabela própria (só somam as outras),
então não têm entity e o Repository só lê (SQL com `JdbcClient`); `tarefas/` são as tarefas de manutenção.

```
farmaciasaoluis/
├── estoque/                    Estoque.java = porta de entrada (o único lugar que muda saldo)
│   ├── lotes/                  /api/lots — correção e descarte de lote
│   ├── movimentacoes/          /api/movements — histórico de entradas e saídas
│   ├── validade/               /api/alerts — alertas de vencimento (rotina diária às 8h)
│   └── inventario/             /api/inventory — contagem física e ajuste
├── produtos/                   Produtos.java = porta de entrada (vendas, campanhas, tabela da ANVISA)
│   ├── cadastro/               /api/products — cadastro e a lista do estoque
│   └── categorias/             /api/categories
├── vendas/
│   ├── venda/                  /api/sales — venda no caixa (FEFO, descontos, receita, NFC-e), histórico e comprovante
│   ├── devolucoes/             /api/sales/{id}/returns — cancelamento e devolução
│   └── campanhas/              /api/campaigns — descontos por produto ou categoria
├── compras/
│   ├── notas/                  /api/purchases/receipts — nota de entrada (rateio de frete, contas a pagar)
│   ├── pedidos/                /api/purchases/orders
│   └── fornecedores/           /api/suppliers
├── financeiro/                 Financeiro.java = porta de entrada (vendas e compras lançam por ela)
│   ├── contas/                 /api/finance/accounts — caixa, banco, maquininha
│   ├── planodecontas/          /api/finance/chart-of-accounts
│   ├── contaspagar/            /api/finance/payables
│   ├── contasreceber/          /api/finance/receivables
│   ├── lancamentos/            /api/finance/transactions — extrato e transferências
│   ├── gastosfixos/            /api/finance/recurring — aluguel, luz, salários (gera as contas sozinho)
│   ├── taxas/                  /api/finance/payment-settings
│   ├── fluxocaixa/             /api/finance/cash-flow
│   └── dre/                    /api/finance/dre
├── anvisa/                     tabelas públicas de medicamentos e preços
│   ├── importacao/             POST /api/catalog/import — lista da CMED (.xlsx) e registros da ANVISA (.csv)
│   └── catalogo/               /api/catalog — busca, código de barras, preço fábrica e "cadastrar todos"
├── configuracoes/              NotasFiscais.java = porta de entrada (a venda coloca a NFC-e na fila)
│   ├── empresa/                /api/settings/company
│   └── fiscal/                 /api/settings/fiscal-documents — fila de NFC-e
├── clientes/                   /api/customers
├── controlados/                /api/controlled — livro, saldos e receitas retidas
├── relatorios/                 /api/reports — ABC, giro, valor do estoque, vendas, perdas, validades
├── auditoria/                  /api/audit — trilha de auditoria (usada por todos)
├── comum/                      erro/ (ApiException, TratadorDeErros), validacao/ (@Cpf, @Cnpj, @Valor...),
│                               web/ (ajustes das requisições), operador/ (Operador), util/ (Numeros, Datas, Textos)
├── config/                     banco, JSON, telas, migrações (Flyway)
└── tarefas/                    estoqueTeste, zerarDados, bancoReset, migrar
```

- **Porta de entrada:** quando um módulo precisa de outro, ele usa só a classe pública que fica na raiz do outro
  (`Estoque`, `Financeiro`, `Produtos`, `NotasFiscais`, `ClienteService`, `ControladosService`, `AuditoriaService`).
  As subpastas são internas do módulo; o teste `ModulosTest` (Spring Modulith) confere isso e que não há
  dependência circular. Ex.: a venda não grava direto nas tabelas do financeiro: chama `Financeiro.registrarVenda`.
- **Avisos entre módulos:** toda entrada no estoque publica `EntradaNoEstoque`; a área de produtos ouve e ativa o
  produto (os da tabela da ANVISA começam inativos).
- **Validação:** as regras ficam no Request; o primeiro erro, na ordem dos campos, volta como `{"message": "..."}`
  (`comum/erro/TratadorDeErros`). Valor do tipo errado (ex.: "abc" na quantidade) responde a mensagem da regra do campo.
- **Para achar algo:** pense na tela e na funcionalidade. Ex.: a regra de vencimento está em `estoque/validade/`;
  o SQL da DRE está em `financeiro/dre/DreRepository.java`.
- Os nomes no JSON são os mesmos da versão anterior, então as telas recebem exatamente as mesmas respostas.
- Sem login: `comum/operador/Operador` identifica o operador único da farmácia em cada operação.
- Rotinas: alerta de validade ao ligar e todo dia às 8h (`estoque/validade`); contas dos gastos fixos ao ligar e a
  cada 6 horas (`financeiro/gastosfixos`).

### Frontend (`frontend/`)

- Next.js com TypeScript. As rotas ficam em `src/app/*` (uma pasta por tela: `vendas`, `estoque`, `compras`...) e cada
  uma abre a tela de `src/screens/<área>/`, dentro de `SoNoNavegador` (as telas rodam só no navegador e são importadas
  direto, sem carregamento preguiçoso, para o primeiro clique ser imediato). O menu deixa as telas pré-carregadas. As telas rodam no navegador e chamam a API em `src/services/adminApi.ts`.
- `npm run build` gera as telas como arquivos estáticos em `frontend/out`; o backend serve essa pasta.
- Endereço da API: no `npm run dev` é http://localhost:5000/api; depois do build é o
  mesmo endereço das telas (`/api`).
- Visual: navegação azul (#2f3397, o azul do logo), fundo branco, detalhes em vermelho e azul, amarelo na seleção.
  Tokens em `frontend/src/index.css`.

## Regras importantes

- **Estoque só muda por movimentação.** Toda alteração de saldo grava tipo, quantidade com sinal, saldo resultante,
  custo e usuário (`estoque/Estoque.java`). Não edite `lots.quantity` diretamente.
- **Custo por lote.** Cada entrada grava o custo do lote (frete e descontos da nota rateados). O CMV de cada venda é o
  custo dos lotes efetivamente baixados (ordem de validade, FEFO).
- **Dinheiro** entra direto na conta *Caixa da loja* (Financeiro → Contas e extrato). Para registrar um depósito no
  banco, use **Transferência**. **Pix e cartão** viram contas a receber com a taxa e o prazo configurados em
  Financeiro → Plano de contas e taxas.

## Pendências que dependem de terceiros

- **NFC-e**: obrigatória no Ceará desde 01/01/2026. As vendas ficam na fila `fiscal_documents` como *pendentes*. Falta
  integrar um emissor (certificado A1, CSC da SEFAZ-CE, regime tributário definido com o contador). Até lá, não use o
  sistema para vendas reais.
- **Maquininha/TEF**: Pix e cartão são registrados a partir do comprovante. A IN SEFAZ-CE 87/2025 exige vincular o
  pagamento à NFC-e, o que deve ser feito junto com o emissor.
- **SNGPC**: o livro de controlados e as receitas são registrados, mas o arquivo XML para a ANVISA ainda não é gerado.
  O leiaute deve ser implementado e validado com o farmacêutico responsável técnico.
