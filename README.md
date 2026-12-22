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

1. Crie um banco vazio no PostgreSQL (ex.: `farmacia_sao_luis`).
2. Copie `backend/.env.example` para `backend/.env` e preencha os dados do banco.
3. Instale as dependências: `npm install` na raiz e em `frontend/`. O backend baixa as dele sozinho na primeira vez.
4. Na raiz: `npm run dev`. Sobe a API em http://127.0.0.1:5000 e as telas em http://127.0.0.1:5174.
   O sistema abre direto em Vendas. No modo de desenvolvimento o Next.js compila cada tela na primeira vez que ela é
   aberta; por isso, ao ligar, `scripts/aquecer.mjs` já abre todas as telas uma vez (aparece "Telas preparadas" no
   terminal). Espere essa mensagem antes de usar.

### No dia a dia da farmácia (modo de produção)

**Uma vez só (em cada computador):** dois cliques em **`windows\instalar-no-computador.bat`**. Ele cria:

- o ícone **Farmácia São Luís** na área de trabalho e no menu Iniciar. Ele abre o sistema numa janela própria, sem barra
  de endereço nem abas, como um aplicativo. Se o sistema ainda não estiver ligado, a janela mostra "Abrindo o sistema…" e
  entra em Vendas sozinha quando ele fica pronto;
- a abertura automática: quando o computador liga, o sistema já sobe sozinho, **sem janela**, em segundo plano.

Depois é só clicar no ícone. Na pasta `windows/` ficam as peças disso:

| Arquivo | Para quê |
|---|---|
| `instalar-no-computador.bat` | cria o ícone e a abertura automática (rodar de novo só atualiza) |
| `abrir.vbs` | o que o ícone executa: liga o sistema escondido (se precisar) e abre a janela do Edge/Chrome em modo aplicativo |
| `ligar-em-segundo-plano.vbs` | o que roda quando o Windows inicia |
| `carregando.html` | a tela "Abrindo o sistema…" (mostra também se algo deu errado) |
| `desligar-sistema.bat` | desliga o sistema que está em segundo plano (ex.: antes de usar o `npm run dev`) |
| `remover-do-computador.bat` | tira os atalhos (os dados não mudam) |
| `instalar.ps1`, `icone-fsl.ico` | cria os atalhos; ícone dos atalhos e da barra de tarefas (a arte da farmácia; até 40 pontos usa um desenho simplificado, sem a foto, para ficar nítido; a mesma imagem está em `frontend/public/`) |
| `farmacia-sao-luis.ico` | logo FSL usado na tela de abertura |

Por baixo, tudo usa `npm run loja` (`scripts/loja.mjs`), que instala as bibliotecas e gera de novo **só o que mudou**
desde a última vez (telas em `frontend/out`, backend em `backend/target`) e liga o backend, que serve as telas e a API
no mesmo endereço: **http://127.0.0.1:5000**. Depois de uma atualização do sistema isso leva alguns minutos; nos outros
dias, segundos. Se o sistema já estiver ligado (ou ligando), não liga de novo. Em segundo plano, o que aconteceu ao
ligar fica em `backend/logs/ao-ligar.log`.

O **`iniciar.bat`** faz o mesmo numa janela preta, mostrando o andamento e, se o sistema não ligar, o motivo (com uma
explicação para os casos comuns, como banco desligado ou senha errada). Fechar essa janela desliga o sistema. O sistema
não escreve nessa janela, só nos logs: no Windows, um clique dentro de uma janela preta pausa quem escreve nela.

O `npm run dev` continua sendo o modo para **mexer no código**: mostra as mudanças na hora, mas é mais lento. No
VS Code, é só apertar **Ctrl+Shift+B**. Ele desliga sozinho o sistema do ícone, se estiver ligado (os dois usam a porta
5000; `scripts/liberar-porta.mjs`), e abre o navegador em Vendas quando as telas estão prontas. Quando terminar de mexer,
pare o `npm run dev` (Ctrl+C) e clique no ícone: na primeira vez ele monta a versão nova.

### Registro (logs)

Tudo o que o sistema registra vai para `backend/logs/`: o dia atual em `farmacia-sao-luis.log` e os dias anteriores em
`farmacia-sao-luis-AAAA-MM-DD.0.log`, guardados por 30 dias (no máximo 20 MB por arquivo e 1 GB no total). Se algo der
errado, é o primeiro lugar para olhar. Outra pasta: `LOG_DIR` no `backend/.env`.

### Documentação da API (Swagger)

Com o sistema ligado, abra **http://127.0.0.1:5000/documentacao**: todas as rotas da API, agrupadas por área
(Estoque / Lotes, Financeiro / Contas a pagar...), com os campos de cada pedido e resposta. O JSON da documentação
(OpenAPI) fica em `/api/docs`. Gerada sozinha a partir do código (`config/DocumentacaoDaApi.java`), e é dela que saem os
tipos do frontend (veja "O contrato entre o backend e o frontend").

Comandos do backend. O backend usa **Maven** pelo `mvnw` que vem no projeto (não precisa instalar o Maven).
Rode da raiz:

| Comando | O que faz |
|---|---|
| `npm run dev` | modo de desenvolvimento: API (porta 5000) e telas (porta 5174), abre o navegador (no VS Code: Ctrl+Shift+B) |
| `npm run loja` | modo de produção (o mesmo que o ícone e o `iniciar.bat`) |
| `npm test` | roda os testes do backend (usa o banco `TEST_DATABASE_URL`, que é apagado) e do frontend |
| `npm run contrato` | depois de mudar um Request ou Response: atualiza os tipos do frontend (usa o banco `TEST_DATABASE_URL`) |
| `npm run build` | gera as telas e `backend/target/farmacia-sao-luis-2.0.0.jar` |
| `npm run tarefa -- migrar` | aplica as migrações e sai |
| `npm run tarefa -- bancoReset --yes` | APAGA o banco e recria as tabelas |
| `npm run tarefa -- estoqueTeste` | lança o estoque de teste (veja abaixo) |
| `npm run tarefa -- zerarDados` | zera os dados de uso (veja abaixo) |

Direto pelo Maven, em `backend/` (no Windows `mvnw.cmd`): `mvnw spring-boot:run`, `mvnw test`, `mvnw package`.
Na primeira vez o Maven baixa as bibliotecas; depois fica tudo em `~/.m2`.

### Banco de dados (migrações)

As tabelas são criadas pelas migrações em `backend/src/main/resources/db/migration` (Flyway), aplicadas sozinhas ao
ligar a API. Cada mudança futura deve ser um novo arquivo numerado (`V11__descricao.sql`); um arquivo já aplicado
nunca é alterado. Para recriar o banco do zero: `npm run tarefa -- bancoReset --yes` (APAGA todos os dados).

### Testes

`npm test` na raiz roda os dois lados. No VS Code: **Terminal → Executar Tarefa… → Farmácia: rodar os testes**.

**No GitHub** eles rodam sozinhos a cada envio (`.github/workflows/testes.yml`), com um banco vazio criado só para isso:
testes do backend, regras do código, contrato da API, geração das telas e testes do frontend. O resultado aparece na aba
**Actions** do repositório: verde passou, vermelho falhou (abra o item vermelho para ver qual teste).

**Backend** (`backend/src/test`, JUnit 5 + AssertJ). Precisa de `TEST_DATABASE_URL` no `backend/.env` apontando para um
banco **separado**: cada classe de teste começa com ele vazio. Os testes sobem o sistema de verdade numa porta livre e
falam com a API (base em `TesteDeApi.java`), com as rotinas automáticas desligadas e o registro em
`target/logs-dos-testes`. Cada resposta também é conferida: campo que sai `null` precisa ter `@Nullable` no Response.

| Teste | O que confere |
|---|---|
| `FluxoCompletoTest` | o caminho inteiro, do cadastro à DRE: compra com rateio de frete, venda FEFO com custo do lote, Pix com taxa, receita de controlado, desconto, devolução, cancelamento, caixa da loja, inventário, alertas, ANVISA/CMED, gastos fixos |
| `estoque/EstoqueTest` | perda, ajuste, correção e descarte de lote, histórico e valor do estoque |
| `compras/ComprasTest` | fornecedor (CNPJ válido e sem repetir), pedido recebido em duas notas, parcelas, estorno da nota |
| `financeiro/FinanceiroTest` | contas parceladas sem perder centavos, pagar e receber, transferência, plano de contas, DRE |
| `controlados/ControladosTest` | receita obrigatória e registrada, data futura recusada, saldos por lote, livro |
| `configuracoes/backup/BackupTest` | backup e restauração de verdade (pg_dump), senha, confirmação, apagar (pulado se não houver pg_dump) |
| `vendas/venda/CalculoDaVendaTest` | as contas da venda: ordem dos descontos, rateio dos centavos, item de graça |
| `anvisa/importacao/LeituraDasTabelasTest` | a leitura dos arquivos da CMED e da ANVISA |
| `config/ErrosDaApiTest`, `comum/erro/ErrosTest` | o que a tela recebe quando algo dá errado |
| `configuracoes/backup/ArquivoProtegidoTest` | proteção dos backups com senha (senha errada e arquivo cortado são recusados) |
| `comum/UtilitariosTest`, `comum/ValidacaoTest` | arredondamento, datas, textos, CPF e CNPJ |
| `config/ContratoDaApiTest` | o contrato guardado no frontend está em dia, e todo pedido recebido é validado (`@Valid`) |
| `config/TelasTest` | as telas servidas pelo backend: páginas sempre conferidas pelo navegador, código guardado |
| `ModulosTest` | nenhum módulo usa as partes internas de outro nem cria dependência circular |

**Frontend** (`*.test.ts(x)` ao lado do arquivo testado, Vitest + Testing Library). Só ele: `npm test` dentro de `frontend/`.

| Teste | O que confere |
|---|---|
| `vendas/venda/TelaDeVendas` | a venda inteira pelo teclado, quantidade com `3*`, limite do estoque, valor recebido menor que o total, receita de controlado (com o comprador já preenchido), campanha no total, Esc no pagamento |
| `vendas/venda/calculos` | campanha, desconto do item e da venda com o mesmo arredondamento do servidor |
| `estoque/lotes/JanelaDoLote` | o que o ajuste e a perda enviam para a API |
| `configuracoes/backup/AbaBackup` | restaurar só depois de digitar RESTAURAR, confirmação da senha |
| `compras/notas/parcelas`, `financeiro/visaogeral/recebimentos` | parcelas sem perder centavos, recebimentos por dia e forma |
| `comum/` | cliente da API, `useConsulta` (resposta atrasada não aparece), CSV, formatação e CPF |

As respostas de exemplo ficam em `comum/testes/exemplos.ts`, com o tipo do contrato: se a API mudar, param de compilar.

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

## Backup dos dados

Em **Configurações → Backup**. O backup guarda o banco inteiro num arquivo `.backup` (vendas, estoque, financeiro,
clientes, controlados, configurações).

- **Automático:** uma vez por dia, no horário configurado (padrão 12:00). Se o computador estiver desligado nesse
  horário, o backup é feito assim que o sistema for ligado. São mantidos os últimos N automáticos (padrão 30).
- **Pasta:** a padrão fica dentro do OneDrive, se o computador tiver (`OneDrive\Backups Farmacia Sao Luis`), ou na pasta
  do usuário. Prefira uma pasta do Google Drive ou do OneDrive: assim existe uma cópia fora do computador.
- **Senha:** com senha, os arquivos são protegidos (AES-256). Anote a senha fora do computador; sem ela não dá para
  restaurar em outro computador.
- **Restaurar:** troca todos os dados pelos do backup. Antes, o sistema salva um backup "Antes de restaurar" dos dados
  atuais; se a restauração falhar, os dados anteriores voltam sozinhos. Em um computador novo: instale o sistema,
  ligue-o, use **Enviar um backup** e depois **Restaurar**.
- Usa o `pg_dump` e o `pg_restore` que vêm com o PostgreSQL (no Windows, `C:\Program Files\PostgreSQL\NN\bin`, achados
  sozinhos). Se não forem encontrados, informe a pasta em `PG_BIN` no `backend/.env`.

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
│   ├── fiscal/                 /api/settings/fiscal-documents — fila de NFC-e
│   └── backup/                 /api/backups — backup do banco (pg_dump), automático diário e restauração
├── clientes/                   /api/customers
├── controlados/                /api/controlled — livro, saldos e receitas retidas
├── relatorios/                 /api/reports — ABC, giro, valor do estoque, vendas, perdas, validades
├── auditoria/                  /api/audit — trilha de auditoria (usada por todos)
├── comum/                      erro/ (exceções, TratadorDeErros, ErrosDoBanco), validacao/ (@Cpf, @Cnpj, @Valor...),
│                               web/ (ajustes das requisições), operador/ (Operador), util/ (Dinheiro, Datas, Textos)
├── config/                     banco, JSON, telas, migrações (Flyway), rotinas, documentação da API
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
- **Erros:** o Service lança a exceção que diz o motivo, e só o `comum/erro` sabe o código HTTP:

  | Situação | O que lançar | Resposta |
  |---|---|---|
  | O pedido não pode ser atendido como veio | `ApiException` | 400 |
  | O registro não existe | `NaoEncontradoException` | 404 |
  | A situação do registro não permite, ou ele já existe | `ConflitoException` | 409 |
  | Algo falhou do lado do sistema (disco, configuração) | `FalhaInternaException`, com a causa | 500 e registro no log |

  Erros do PostgreSQL são traduzidos por `ErrosDoBanco` (repetido, em uso, banco desligado). A mensagem de cada registro
  repetido fica no próprio módulo (`ProdutosRepetidos`, `ComprasRepetidas`...). Defeito inesperado mostra um aviso geral na
  tela, e o detalhe técnico vai só para `backend/logs`.
- **Classes grandes são divididas por assunto.** A venda: `VendaService` (a ordem dos passos), `SeparacaoDeLotes` (de quais
  lotes sai) e `CalculoDaVenda` (só contas). O backup: `BackupService`, `BackupAutomatico`, `RestauracaoService`,
  `CopiaDoBanco` e `PastaDeBackups`. A importação: `ImportacaoService`, `ListaDaCmed` e `RegistrosDaAnvisa`.
- **Datas:** "hoje" é sempre `Datas.hoje()`, no fuso da farmácia (America/Fortaleza), e o banco usa o mesmo fuso. Em UTC o dia
  viraria às 21h.
- **Para achar algo:** pense na tela e na funcionalidade. Ex.: a regra de vencimento está em `estoque/validade/`;
  o SQL da DRE está em `financeiro/dre/DreRepository.java`.
- Os nomes no JSON (e nas colunas do banco) são em inglês; as classes e os campos Java, em português.
- Sem login: `comum/operador/Operador` identifica o operador único da farmácia em cada operação.
- Rotinas: alerta de validade ao ligar e todo dia às 8h (`estoque/validade`); contas dos gastos fixos ao ligar e a
  cada 6 horas (`financeiro/gastosfixos`).

### Frontend: os mesmos módulos (`frontend/src`)

Organizado como o backend: por **área do negócio** e, dentro dela, uma pasta por funcionalidade, com os mesmos nomes. Quem
sabe onde está a regra de vencimento no backend (`estoque/validade`) sabe onde está a tela (`estoque/validade`).

```
src/
├── app/                        rotas do Next.js: uma pasta por endereço, só abre a tela do módulo
├── modulos/
│   ├── vendas/
│   │   ├── venda/              PDV: TelaDeVendas, useVenda (etapas) e um hook por assunto (useCarrinho, useClienteDaVenda, usePagamento, useAtalhos), calculos, pedido
│   │   ├── historico/          histórico, detalhe, devolução e cancelamento
│   │   └── campanhas/          aba Campanhas (aparece em Configurações)
│   ├── estoque/                produtos/, lotes/, validade/, movimentacoes/, inventario/, anvisa/
│   ├── produtos/               formulario/ e o SeletorDeProduto, usados por outros módulos
│   ├── compras/                notas/, pedidos/, fornecedores/
│   ├── financeiro/             visaogeral/, contaspagar/, contasreceber/, gastosfixos/, contas/, fluxocaixa/, dre/, taxas/
│   ├── configuracoes/          empresa/, fiscal/, backup/
│   └── anvisa/, clientes/, controlados/, relatorios/, auditoria/
└── comum/                      o que é de todos (não conhece nenhum módulo)
    ├── api/                    cliente HTTP e os tipos gerados do contrato
    ├── componentes/            peças visuais: Cartao, Campo, Modal, Tabela, Abas, Selo...
    ├── hooks/                  useConsulta (carregar), useAcao (salvar), useValorAtrasado (esperar parar de digitar)
    ├── layout/, navegacao/     menu lateral, links e parâmetros da URL
    ├── estilos/                cores e variáveis (base.css) e as listas do Estoque e do Financeiro (listas.css)
    └── utils/                  centavos, formato, datas, cpf, csv, erros, rotulos
```

Cada módulo tem os mesmos arquivos na raiz:

| Arquivo | Para que serve | No backend |
|---|---|---|
| `index.ts` | porta de entrada: o único arquivo que os outros módulos podem usar | `Estoque.java`, `Produtos.java`... |
| `api.ts` | as chamadas à API (`produtosApi.listar`, `produtosApi.cadastrar`) | Controller |
| `tipos.ts` | os Requests, Responses e Filtros que o módulo usa, com os mesmos nomes | `dto/` |
| `TelaDe...`, `Aba...`, `FormularioDe...` | os componentes; regra que não é visual fica em `use...` ou em um arquivo de funções | Service |

- **Fronteiras conferidas pelo lint** (`npm run lint` em `frontend/`), como o `ModulosTest` faz no backend: módulo só importa
  de outro pelo `index.ts`, `comum/` não importa módulos, sem dependência circular e sem `any`.
- **Nomes:** arquivos, componentes, hooks e funções em português; os campos do JSON e as propriedades dos componentes
  (`title`, `onClose`) em inglês.
- **Dinheiro:** conta em centavos inteiros (`comum/utils/centavos.ts`), com a mesma regra de `Dinheiro.java`.
- **Erros:** toda chamada à API passa por `useConsulta` (carregar) ou `useAcao` (salvar), que guardam a mensagem, e a tela mostra
  com `MensagemDeErro`. Lista vazia ("Nenhum pedido") só aparece quando a busca deu certo. O `useAcao` faz uma ação de cada
  vez: clique duplo ou tecla repetida não envia de novo. Mensagem feita para a pessoa é um `Aviso` (`comum/utils/erros.ts`).

#### O contrato entre o backend e o frontend

Os tipos da API **não são escritos à mão**. O caminho é: Request/Response em Java → `frontend/contrato/openapi.json` →
`comum/api/esquema.ts` (gerado) → `tipos.ts` de cada módulo. Se um campo mudar de nome no backend, o TypeScript aponta
todas as telas que o usam. Ao mudar um Request ou Response:

1. Campo da resposta que pode vir vazio leva `@Nullable` (o teste avisa se faltar).
2. Rode `npm run contrato` na raiz: atualiza o `openapi.json` e o `esquema.ts`. Sem isso, o `ContratoDaApiTest` falha.
3. Rode `npm run typecheck` em `frontend/` e ajuste as telas apontadas.

#### Como as telas são servidas

- As telas rodam só no navegador (`SoNoNavegador`) e são importadas direto, sem carregamento preguiçoso, para o primeiro
  clique ser imediato. O menu deixa as telas pré-carregadas.
- `npm run build` gera as telas como arquivos estáticos em `frontend/out`; o backend serve essa pasta.
- Endereço da API: no `npm run dev` é http://localhost:5000/api; depois do build é o mesmo endereço das telas (`/api`).
- Visual: navegação azul (#2f3397, o azul do logo), fundo branco, detalhes em vermelho e azul, amarelo na seleção.
  Cores em `comum/estilos/base.css`.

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
