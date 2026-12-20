# Prova Acessível — Revisão de arquitetura do MVP

**Data:** 20/12/2026
**Base:** `ESCOPO.md` (Partes I e II, 1.158 linhas) + estado atual do repositório local
**Papel desta revisão:** corrigir rumo da implementação já autorizada e em andamento.
Não é recomeço: esqueleto Compose, manifesto sem `INTERNET`, Room, WorkManager,
regras de prazo com testes e primeira fatia de telas já existem e são aproveitados.
**Restrições inegociáveis mantidas:** offline, sem `INTERNET`, sem Firebase, sem
Google Play Services, sem analytics/SDK proprietário; pacote
`io.github.alunoadsnoite.provaacessivel`; GPL-3.0-or-later; pt-BR com strings
externalizadas; linguagem direta e literal; nenhuma promessa de leitura automática
de edital ou de deferimento.

> Convenção: **DECISÃO** = fechado nesta revisão, sem ambiguidade para quem implementa.
> **RISCO** = pode atrasar/rejeitar no F-Droid ou quebrar em aparelho real.
> Contratos abaixo são assinaturas e regras, não código de produção.

---

## 1. Revisão crítica objetiva

### 1.1 Contradições internas do escopo

**C1 — WorkManager × permissões proibidas (a contradição mais grave).**
A §24 proíbe `ACCESS_NETWORK_STATE` e `FOREGROUND_SERVICE` e promete "sem permissão
surpresa de biblioteca" (§26). Mas a §11/§22 manda usar WorkManager, cuja biblioteca
`androidx.work:work-runtime` declara no manifesto dela, e o merge injeta no APK:
`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` e `FOREGROUND_SERVICE`.
Sem tratamento, o manifesto final terá duas permissões que o escopo diz não pedir —
e o usuário (e o revisor do F-Droid) verá isso na ficha. Correção na DECISÃO D7.

**C2 — Precisão de lembrete × "sem alarme exato".**
A §22 promete disparos às 09:00, "2 horas antes", janela silenciosa 21:00–07:00 e
deduplicação por antecedência; ao mesmo tempo proíbe `SCHEDULE_EXACT_ALARM` e manda
dizer "lembrete aproximado". WorkManager `OneTimeWorkRequest` com `initialDelay` é
inexato por desenho: Doze, App Standby e fabricantes agressivos (Xiaomi, Samsung,
Motorola) podem atrasar horas. O escopo não define tolerância aceitável nem o que
acontece quando o disparo atrasa para dentro da janela silenciosa. Sem isso, o teste
"lembrete toca às 09:00" é inverificável e a promessa ao usuário fica maior que a
entrega. Correção nas DECISÕES D5 e D6 (tolerância declarada + fallback em primeiro
plano, que é a única garantia real sem alarme exato).

**C3 — `reminderOffsetsMinutes[]` não existe no Room.**
A §8 lista o campo como array dentro de `DeadlineItem`. Room não persiste array sem
`TypeConverter`, e converter para CSV/JSON quebra consulta ("quais lembretes vencem
hoje?") e deduplicação. O escopo não diz qual caminho. Correção na DECISÃO D4
(tabela filha `deadline_reminders`).

**C4 — Status `expired` gravado × derivado.**
A §8 lista `expired` entre os status com a ressalva "derivado quando aplicável";
a §21 define vencido como derivado. Se algum caminho gravar `expired`, ele nunca
"desvence" ao editar a data. Correção: `expired` **não é valor gravado** (D4).

**C5 — Hora limite vazia: três regras diferentes.**
§20.10: sem hora, "tratar como 23:59 apenas para exibição". §22: lembrete "no dia"
às 09:00 ou 2h antes. §21: vencido quando "data/hora limite passou". Sem hora,
vence às 00:00, às 23:59 ou no dia seguinte? Isso muda status, ordenação e lembrete.
Correção na DECISÃO D4 (`hasTime` explícito).

**C6 — Fuso horário tratado como detalhe, mas prazo é jurídico.**
§21.9 manda guardar instante absoluto e exibir no fuso atual. Prazo de banca é
"23:59 de Brasília" mesmo se a pessoa viajar para outro fuso; guardar só o instante
e recalcular "hoje/amanhã" no fuso do aparelho desloca o vencimento percebido.
Correção na DECISÃO D4 (guardar `dueZoneId` junto).

**C7 — `Settings` como entidade Room × DataStore.**
§8 lista `Settings` no modelo de dados; §11 manda DataStore para preferências.
Dois donos para a mesma verdade. Correção na DECISÃO D4: DataStore é o único dono;
não existe tabela `settings`.

**C8 — Relação Exam × Accommodation descrita, não modelada.**
§8 diz "relação com prova guardando `requested` e `approved` separadamente", sem
tabela de junção, sem chave, sem regra para os dois booleanos verdadeiros ao mesmo
tempo, e sem dizer se editar o perfil altera provas existentes. É exatamente o tipo
de ambiguidade que vira bug de cartão ("solicitado" exibido como "deferido", o erro
mais grave que este app pode cometer). Correção na DECISÃO D1.

**C9 — Cofre: "visualizar dentro do app" × arquivo criptografado.**
§6.7/§20.13 prometem abrir PDF/imagem; §8 manda criptografar a cópia com AES-GCM.
`PdfRenderer` exige `ParcelFileDescriptor` buscável (seekable): não lê stream
criptografado. Ou existe arquivo temporário em texto claro, ou não existe prévia de
PDF. O escopo menciona "arquivo temporário" só para compartilhar, sem ciclo de vida.
Correção na DECISÃO D2.

**C10 — Compartilhar × "remove depois do uso quando possível".**
§8. "Depois do uso" não é observável: o app receptor lê o arquivo de forma
assíncrona; apagar ao voltar do seletor quebra o envio em vários apps (WhatsApp,
Gmail). Correção na DECISÃO D2 (TTL + limpeza na abertura, nunca imediata).

**C11 — `allowBackup="false"` × perda total sem backup manual na v1.**
§8 desliga backup automático e a §17 recomenda backup manual só na v1.1. Resultado:
trocar de aparelho ou desinstalar na v1 = perder provas, prazos e cofre, sem aviso
proporcional no fluxo (só uma linha na §8). Não é contradição técnica, é contradição
de expectativa: o app guarda o laudo, mas some com ele na troca de celular.
Correção na DECISÃO D8 (v1.1 mantido, mas com aviso literal em três pontos e
contrato de exportação já definido para não travar o schema).

**C12 — Cartão: compartilhar imagem/PDF prometido e cortado ao mesmo tempo.**
§6.9 lista botão `Compartilhar imagem/PDF`; §13 coloca isso na ordem de corte;
§17.4 recomenda "tela primeiro; PDF depois"; §23.3 define só texto compartilhável.
Quem implementa não sabe se o botão existe na v1. Correção na DECISÃO D3.

**C13 — Tela acesa e brilho sem permissão declarada.**
§6.9/§20.16: manter tela acesa e "brilho reforçado". Isso é
`FLAG_KEEP_SCREEN_ON` + `window.attributes.screenBrightness` (sem permissão), mas o
escopo não diz, e um implementador distraído adiciona `WAKE_LOCK` "para garantir".
Correção na DECISÃO D3 (flags de janela, proibido `WAKE_LOCK` para o cartão).

**C14 — Autosave de rascunho × confirmação ao sair.**
§19: formulários salvam rascunho automaticamente ao sair. §20.6: sair com
alterações pergunta "Salvar as alterações antes de sair?". Os dois não podem valer
para a mesma tela. Correção: **DECISÃO** — prova e prazo só gravam no botão
`Salvar` (com diálogo ao sair); plano do dia, perfil e configurações gravam na hora
(sem diálogo). Rascunho automático de formulário fica fora da v1.

**C15 — Navegação inferior fixa × cartão em tela cheia e formulários.**
§19 fixa 4 destinos e cartão em tela cheia que "sai apenas por Fechar ou voltar".
Falta dizer: barra inferior some no cartão e nos formulários? Deep link da
notificação abre onde, com qual pilha? Correção na DECISÃO D6 (pilha e destino).

**C16 — Miniaturas do cofre.**
§8: "miniaturas, se existirem, também ficam privadas e podem ser desativadas".
Miniatura de laudo é cópia derivada sensível e exige descriptografar para gerar.
Correção na DECISÃO D2: **sem miniatura na v1** — ícone por categoria/tipo.

### 1.2 Gargalos de implementação (onde o esforço real mora)

**G1 — `App.kt` monolítico já nasceu grande.** A primeira fatia concentrou telas
num arquivo único (~1.500 linhas). Cada marco seguinte (cofre, plano, cartão)
piora revisão, teste de UI e conflito. Quebrar por feature é pré-requisito do
Marco 2, não refatoração opcional.

**G2 — Lembrete é o subsistema mais difícil, não o cofre.** Criptografia AES-GCM
com Keystore é receita conhecida. Lembrete envolve: permissão negada, Doze,
fabricante, reboot, mudança de fuso, relógio alterado, edição/duplicação/exclusão,
arquivar prova, deduplicação e agrupamento. O escopo estima 12–18h para
"provas + prazos + lembretes"; só o reconciliador de lembretes com testes consome
metade disso. Tratar lembrete como domínio puro testável (D5) é o que segura o prazo.

**G3 — Importação de documento é streaming ou é OOM.** PDF de 25 MB não pode ser
lido inteiro para memória para criptografar + hashear + validar. Cópia em fluxo
único (ler → validar magic bytes → SHA-256 → cifrar → gravar) com buffer fixo.
Quem fizer `readBytes()` vai quebrar em aparelho fraco justamente com laudo escaneado.

**G4 — Chave do Keystore pode ser invalidada.** Troca de bloqueio de tela, restauração
ou falha de hardware podem invalidar a chave AES; sem tratamento, o cofre inteiro
vira lixo ilegível com crash. Precisa de caminho de erro literal ("não foi possível
abrir este documento neste aparelho") e nunca apagar o arquivo cifrado por falha de
leitura. Chave **não** pode ser vinculada a biometria na v1 (D8), ou trocar a digital
destrói o cofre.

**G5 — Acessibilidade em Compose exige disciplina, não boa vontade.** Sem
`Modifier.semantics { heading() }`, `liveRegion` para mudança de status, ordem de
foco conferida e alvos de 48dp auditados por teste, o TalkBack lê a tela fora de
ordem. Fonte a 200% quebra cartão e formulários se altura for fixa. Isso é critério
de aceite por marco (§4), não polimento final.

**G6 — Data/hora acessível é subestimado.** Seletor de data do Material 3 +
digitação manual + hora opcional + TalkBack é um componente próprio, reusado em
prova, prazo e documento. Construir uma vez no Marco 1; não improvisar por tela.

**G7 — Excluir prova × documentos × arquivos × lembretes é transação distribuída.**
Banco, arquivos cifrados, temporários e trabalhos agendados não têm transação comum.
Ordem de operações e recuperação de falha precisam estar escritas (D4/D2), senão
sobra arquivo órfão sensível ou lembrete de prova apagada.

### 1.3 Riscos de rejeição/atraso no F-Droid

**R1 — Permissões herdadas do WorkManager (ver C1).** Não rejeita sozinho, mas gera
pergunta de revisor e quebra a promessa pública "só notificações e vibração".
Mitigação: `tools:node="remove"` + teste de manifesto mesclado (D7).

**R2 — Categoria "Accessibility" pode não existir ainda no catálogo.** A inclusão
dessa categoria está em discussão/MR no fdroiddata; submeter pedindo categoria
inexistente atrasa a revisão. **DECISÃO:** submeter com categoria existente
(verificar a taxonomia vigente no dia da submissão — candidatas: `Education`,
`Productivity` conforme a lista atual) e trocar depois se/quando a categoria de
acessibilidade for criada. Não bloquear a v1 esperando taxonomia.

**R3 — Build reproduzível.** F-Droid compila a partir da tag no buildserver deles.
Riscos concretos: versões dinâmicas (`+`), dependência de repositório além de
`google()`/`mavenCentral()`, `local.properties` ou caminho absoluto vazando para o
build, KSP/Room gerando código não determinístico entre máquinas (raro, mas schema
exportado precisa estar commitado), e `compileSdk 35` exigindo plataforma disponível
no buildserver. Mitigação: catálogo de versões com versões fixas, wrapper commitado
com `distributionSha256Sum`, build limpo testado sem segredos, schema do Room em
`app/schemas/` versionado.

**R4 — Dependências e licenças transitivas.** Compose/Room/WorkManager/DataStore são
Apache-2.0 e livres; o risco é adicionar biblioteca "conveniente" com SDK
proprietário (ex.: visualizador de PDF de terceiros, `androidx.biometric` é livre,
mas qualquer coisa com Firebase/Play Services contamina). Regra: dependência nova
só com licença livre verificada e manifesto dela inspecionado antes do merge.

**R5 — Metadados Fastlane incompletos ou promissores demais.** Descrição que
sugira leitura de edital, garantia de deferimento ou "não perca seu direito"
garantido gera objeção editorial e quebra a restrição do projeto. Capturas com dado
real (nome, inscrição, laudo) são motivo de retrabalho. Changelog por `versionCode`
ausente atrasa atualização. Mitigação no Marco 5.

**R6 — `versionCode`/`versionName` sem regra.** Hoje `0.1.0`/1; o escopo fala em tag
`v1.0.0`. Sem esquema, atualização no F-Droid pode não ser detectada ou colidir.
**DECISÃO:** `versionCode = major*10000 + minor*100 + patch` (1.0.0 → 10000),
`versionName` = semver da tag sem o `v`; tag sempre `v<versionName>`; detecção de
versão por tags no fdroiddata.

**R7 — R8 desligado na release.** `isMinifyEnabled = false` hoje. Não rejeita, mas
APK maior e código legível; ligar sem testar quebra Room/Compose por reflexão.
**DECISÃO:** ligar `minify + shrinkResources` no Marco 5 com regras de keep
testadas em build release instalada, ou registrar explicitamente por que ficou
desligado. Não ligar na véspera da tag sem teste.

**R8 — Assinatura e reprodutibilidade.** F-Droid assina com a chave deles salvo
reproducible-builds com assinatura do desenvolvedor. Não prometer ao usuário que o
APK do GitHub e o do F-Droid são intercambiáveis para atualização (assinaturas
diferentes = desinstalar para trocar, e desinstalar apaga o cofre na v1 — ver C11).
Isso precisa estar no README em linguagem simples.

**R9 — Nome/pacote.** `io.github.alunoadsnoite.provaacessivel` segue a convenção
aceita (domínio reverso do GitHub). Uma vez publicado, pacote não muda sem virar
outro app. **DECISÃO:** pacote congelado a partir da primeira tag pública.


---

## 2. Decisões consolidadas (sem ambiguidade)

### D1 — Junção Exam × Accommodation

**Modelo:** catálogo de acomodações + tabela de junção com estado único.

- `accommodations(id, label, description?, isCustom, isDefault, sortOrder, createdAt)`
  é o catálogo. Itens do modelo inicial são semeados na criação do banco com
  `isCustom = 0`; itens criados pela pessoa têm `isCustom = 1`.
- `exam_accommodations(examId, accommodationId, state, sortOrder, updatedAt)`,
  chave primária composta `(examId, accommodationId)`.
  `state ∈ {REQUESTED, APPROVED}` — **um único estado**, nunca dois booleanos.
  Transição permitida: `REQUESTED → APPROVED` e `APPROVED → REQUESTED` (correção
  manual). Não existe estado "indeferido" na junção na v1: indeferimento é registrado
  no prazo correspondente (§21) e a pessoa remove ou mantém o item como solicitado;
  o cartão nunca afirma deferimento sem `state = APPROVED` marcado pela pessoa.
- FK: `examId → exams.id ON DELETE CASCADE`;
  `accommodationId → accommodations.id ON DELETE RESTRICT` (item de catálogo em uso
  não é apagado; a UI oferece "remover desta prova", que apaga só a junção).
- **Semântica de cópia (snapshot):** ao criar prova, acomodações com `isDefault = 1`
  são copiadas para a junção como `REQUESTED`. Editar o perfil depois **não** altera
  provas existentes. Editar a prova **não** altera o perfil. Sem sincronização
  implícita em nenhum sentido.
- **Rótulo no cartão** vem do catálogo no momento da leitura. Renomear item
  personalizado renomeia em todas as provas que o usam (aceito na v1; a UI avisa ao
  renomear item em uso: "Este nome aparece em N provas.").
- Cartão lê **somente** a junção daquela prova: seção "deferidas" = `APPROVED`,
  seção "solicitadas, aguardando confirmação" = `REQUESTED`. Item fora da junção não
  aparece. Perfil nunca alimenta o cartão diretamente.
- Ordenação do cartão: `sortOrder` da junção; empate resolve por `label` crescente.

**Critério de aceite:** teste unitário prova que item `REQUESTED` nunca aparece na
seção de deferidas e que editar `isDefault` não muda junção existente.

### D2 — VaultCrypto: PDF, temporários e ciclo de vida

**Cifra:** AES-256-GCM, chave gerada e guardada no Android Keystore com alias
`provaacessivel_vault_v1`, **sem** vínculo biométrico e **sem**
`setUserAuthenticationRequired` na v1. IV aleatório de 12 bytes por arquivo.
Formato do arquivo cifrado em `filesDir/vault/<documentId>.enc`:

```text
[magic "PAV1" 4B][versão 1B][ivLen 1B][IV][ciphertext+tag GCM]
```

AAD (dados autenticados) = `documentId + ":" + versãoDoFormato`. Trocar arquivo de
lugar ou adulterar 1 byte faz a abertura falhar sem expor conteúdo.

**Importação (fluxo único, streaming):** seletor SAF (`OpenDocument`) → ler em
buffer de 64 KiB → validar magic bytes (PDF `%PDF-`, JPEG, PNG, WebP) e limite de
25 MiB durante a leitura → SHA-256 incremental → cifrar e gravar em
`filesDir/vault/tmp-<uuid>.enc` → só então inserir a linha em `documents` e renomear
para `<documentId>.enc`. Qualquer falha apaga o temporário e não cria linha.
MIME gravado é o detectado pelos magic bytes, nunca o declarado pelo provedor.
Nome de exibição é sanitizado (sem `/`, sem `..`, máx. 120 caracteres); nome de
arquivo em disco é sempre o `documentId`, nunca o nome do usuário.

**Visualização:**
- Imagem: descriptografar para memória (bitmap com amostragem por tamanho de tela).
  **Nenhum arquivo temporário.**
- PDF: `PdfRenderer` exige arquivo buscável → descriptografar para
  `cacheDir/vault-view/<uuid>/documento.pdf`, abrir, e apagar o diretório ao fechar
  a tela de visualização. Se o processo morrer antes, a limpeza de abertura (abaixo)
  apaga. Nome interno fixo, sem nome do usuário no caminho.

**Compartilhar:** descriptografar para `cacheDir/vault-share/<uuid>/<nomeSanitizado>`
e entregar via `FileProvider` com `FLAG_GRANT_READ_URI_PERMISSION`, somente após o
diálogo de confirmação da §20.13. **Não apagar ao voltar**: receptor lê de forma
assíncrona. Limpeza por TTL: temporários de visualização e compartilhamento com mais
de **24 horas** são apagados na abertura do app e antes de criar novo temporário.
`file_paths.xml` expõe **somente** `cache-path vault-share/` e `vault-view/`;
nunca `files-path` do cofre.

**Sem miniaturas na v1** (C16): lista mostra ícone por categoria/tipo.

**Falha de chave/arquivo:** erro literal "Não foi possível abrir este documento
neste aparelho. A cópia continua guardada; se o problema repetir, importe o
documento de novo." Nunca apagar `.enc` por falha de leitura. Nunca crash.

**Excluir documento:** apagar linha e depois o `.enc`; se apagar o arquivo falhar,
registrar órfão para a limpeza de abertura (arquivo em `vault/` sem linha em
`documents` e com mais de 24h é apagado). Apagar prova **não** apaga documentos:
`documents.examId` vira `NULL` (ver D4), salvo escolha explícita separada na UI.

**Critérios de aceite:** round-trip cifra/decifra; adulteração de 1 byte falha;
importação cancelada não deixa linha nem arquivo; temporário com 25h é limpo na
abertura; `file_paths.xml` não expõe `filesDir/vault`.

### D3 — Cartão do fiscal na v1 (alinhamento final)

- **Na v1:** tela cheia em Compose + compartilhar **texto** (§23.3). Botão na tela:
  `Compartilhar texto`. **Fora da v1:** imagem/PDF do cartão (renderização em canvas
  + temporário + fonte grande é um subsistema; entra na v1.1 se houver demanda).
  O botão `Compartilhar imagem/PDF` da §6.9 **não existe** na v1 — nada de botão
  morto ou "em breve".
- Tela acesa: `FLAG_KEEP_SCREEN_ON` aplicado ao entrar e removido ao sair
  (`DisposableEffect`), sem `WAKE_LOCK`. Brilho: só via
  `window.attributes.screenBrightness`, somente se a pessoa tocar em
  `Aumentar brilho`; restaurar ao sair. Sem permissão nova.
- Conteúdo e omissões exatamente como §23.1 + D1. Sem diagnóstico/CID por padrão;
  campo livre de condição só aparece se preenchido **e** ativado explicitamente.
- Acessibilidade: título com `heading()`, listas lidas na ordem visual, `Fechar`
  fixo ≥56dp alcançável com TalkBack, `Texto maior/menor` sem sair da tela,
  rolagem vertical simples, contraste AA nos dois temas, funciona com fonte do
  sistema a 200% sem cortar o botão fechar.
- Barra de navegação inferior **não** aparece no cartão nem em formulários (C15).

### D4 — Schema do Room (congelado para a v1)

Banco `prova-acessivel.db`, `version = 1`, `exportSchema = true`, schemas commitados
em `app/schemas/`. Sem `fallbackToDestructiveMigration` em release. Preferências
só no DataStore (C7). Perfil é linha única (`id = 1`, `CHECK (id = 1)`).

```text
profile(id=1 PK, displayName?, defaultCardPhrase, emergencyContactName?,
        emergencyContactPhone?, createdAt, updatedAt)

accommodations(id PK, label, description?, isCustom, isDefault, sortOrder, createdAt)
  UNIQUE(label COLLATE NOCASE) apenas para itens do modelo? NÃO: unicidade só na UI
  para evitar duplicata acidental; banco permite homônimo personalizado.

exams(id PK, title, organization?, role?, board?, examAt?, examZoneId?,
      city?, venue?, room?, editalReference?, registrationNumber?,
      competesAsPcd /* YES|NO|UNSPECIFIED */, notes?, archivedAt?,
      createdAt, updatedAt)
  INDEX(archivedAt), INDEX(examAt)

exam_accommodations(examId FK CASCADE, accommodationId FK RESTRICT,
      state /* REQUESTED|APPROVED */, sortOrder, updatedAt,
      PK(examId, accommodationId))
  INDEX(accommodationId)

deadlines(id PK, examId FK CASCADE, templateKey?, title,
      dueDate? /* LocalDate ISO yyyy-MM-dd */, dueTime? /* HH:mm, null = sem hora */,
      dueZoneId /* IANA, ex. America/Recife */, status /* TODO|DONE|WAITING|REJECTED */,
      completedAt?, sourceNote?, notes?, documentId FK SET NULL, sortOrder,
      createdAt, updatedAt)
  INDEX(examId, status), INDEX(dueDate)

deadline_reminders(id PK, deadlineId FK CASCADE, offsetKind /* D7|D3|D1|DAY|H2 */,
      enabled, UNIQUE(deadlineId, offsetKind))

reminder_deliveries(deadlineId FK CASCADE, offsetKind, dueKey /* dueDate+dueTime+zone */,
      deliveredAt, channel /* NOTIFICATION|FOREGROUND_BANNER */,
      PK(deadlineId, offsetKind, dueKey))

documents(id PK, examId FK SET NULL, category, displayName, mimeType,
      sizeBytes, sha256, issuedDate?, expiresDate?, notes?, importedAt)
  INDEX(examId), INDEX(category)
  -- nome do arquivo cifrado é derivado: vault/<id>.enc (não gravar caminho)

exam_day_plans(examId PK FK CASCADE, departureTime?, arrivalTargetTime?,
      transportNotes?, venueNotes?, sensoryPlan?, planB?, afterExamNotes?,
      updatedAt)

day_checklist_items(id PK, examId FK CASCADE, section /* BEFORE|TRAVEL|ARRIVAL|DURING|AFTER */,
      label, enabled, done, sortOrder, notes?)
  INDEX(examId, section, sortOrder)
```

Regras fechadas:

- **Status gravado** só tem 4 valores; `Vencido/Hoje/Sem data/Concluído` são
  derivados em domínio puro a partir de `(status, dueDate, dueTime, dueZoneId, agora)`.
- **Sem hora** (`dueTime = NULL`): vence ao fim de `dueDate` em `dueZoneId`
  (23:59:59 local daquele fuso). Exibição: data sem hora, nunca "23:59" inventado.
- **Com hora:** vence em `dueDate + dueTime` em `dueZoneId`. Exibir sempre com a
  hora registrada; se o fuso do aparelho diferir, exibir também o equivalente local
  entre parênteses apenas no detalhe do prazo (não na lista, para não poluir).
- **IDs:** `Long` autogerado pelo Room para entidades locais; `documents.id` é
  `String` UUID porque nomeia arquivo e entra no AAD. Não misturar os dois padrões
  nas outras tabelas.
- **Enums** gravados como `TEXT` com nome estável; renomear enum exige migração.
- **Excluir prova:** cascata apaga prazos, lembretes, entregas, junções, plano e
  checklist; documentos ficam com `examId = NULL`; trabalhos de lembrete da prova
  são cancelados pelo repositório na mesma operação lógica (G7).
- **Arquivar prova:** não apaga nada; suspende lembretes (D5) e sai das listas ativas.
- **Migrações:** toda mudança de schema sobe `version`, traz `Migration` explícita e
  teste com `MigrationTestHelper` a partir da versão anterior publicada.

### D5 — Lembretes: contrato e tolerância declarada

- Mecanismo: WorkManager, um `OneTimeWorkRequest` por (prazo, antecedência) com
  nome único `reminder-<deadlineId>-<offsetKind>` e
  `ExistingWorkPolicy.REPLACE`. Sem alarme exato, sem `SCHEDULE_EXACT_ALARM`.
- **Tolerância pública e interna:** lembrete é **aproximado**. Meta de engenharia:
  disparar na janela [horário alvo, alvo + 2h] em aparelho sem restrição agressiva
  de bateria. A interface e a ajuda dizem "lembrete aproximado neste aparelho",
  nunca "alarme garantido" (§22 já manda; aqui vira critério de aceite de texto).
- Horários-alvo exatamente como §22 (09:00 para D7/D3/D1; DAY às 09:00 ou 2h antes,
  o que vier primeiro, nunca antes das 07:00; H2 só com hora limite). Janela
  silenciosa 21:00–07:00 vale para o **alvo**; se o sistema atrasar e entregar
  dentro da janela, a notificação ainda é postada (não descartar lembrete atrasado),
  exceto se o prazo já estiver feito/excluído/arquivado — aí descarta em silêncio.
- **Reconciliador único:** `ReminderReconciler.reconcileAll()` é a única porta de
  agendar/cancelar. Chamado em: criar/editar/marcar feito/reabrir/excluir prazo,
  arquivar/restaurar/apagar prova, ligar/desligar lembretes nas configurações,
  abertura do app e `BOOT_COMPLETED` (via WorkManager). Ele lê o banco, calcula o
  conjunto desejado e aplica diff — nunca agenda "na mão" espalhado pela UI.
- **Deduplicação:** antes de postar, o worker consulta `reminder_deliveries` pela
  chave `(deadlineId, offsetKind, dueKey)`; se já entregue, não posta de novo.
  Editar data/hora muda `dueKey` e permite novo ciclo; editar só o título, não.
- Permissão negada: nenhum erro repetido; prazos seguem no Início; configurações
  mostram aviso discreto com caminho para ativar. Canal de notificação único
  `prazos`, importância padrão, sem som customizado na v1.
- Conteúdo da notificação como §22, sem diagnóstico/nota/documento. Toque abre o
  detalhe do prazo (D6); se o prazo foi apagado, abre o Início sem crash.

### D6 — Fallback em primeiro plano (a garantia real)

Como WorkManager pode atrasar ou o fabricante pode matar o trabalho, a garantia do
usuário é a tela, não a notificação:

- Ao abrir o app e ao voltar ao primeiro plano (`ON_START`), rodar reconciliação
  (D5) e calcular prazos `Vencidos` + `Hoje` de provas ativas.
- Se houver item vencido/hoje ainda não reconhecido nesta sessão, o **Início**
  mostra cartão de alerta no topo (ícone + texto, `liveRegion` educado para
  TalkBack): "N prazo(s) vencido(s) ou vencendo hoje. Toque para conferir."
  Não é diálogo modal, não bloqueia, não muda de tela sozinho (§9).
- O cartão some quando não há mais item vencido/hoje pendente ou ao tocar em
  `Entendi` (válido só para a sessão; reaparece na próxima abertura se continuar
  vencido — insistência calma, sem punição).
- Banner em primeiro plano **não** consome a entrega da notificação
  (`channel = FOREGROUND_BANNER` só é gravado para métrica local de depuração em
  build debug; em release, não gravar). Se a notificação chegar depois, ela posta
  normalmente uma única vez (D5).
- Deep link da notificação: `MainActivity` com extras `examId`/`deadlineId`;
  pilha resultante = Início → Detalhe da prova → Prazos, com voltar funcional.
  IDs inválidos/apagados caem no Início.

### D7 — Manifesto final sem INTERNET (checklist verificável)

Manifesto do app declara **somente**:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.VIBRATE" />
<!-- Herdadas do WorkManager, declaradas conscientemente: -->
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<!-- Removidas do merge da biblioteca: -->
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"
    tools:node="remove" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"
    tools:node="remove" />
```

- `WAKE_LOCK` e `RECEIVE_BOOT_COMPLETED` são permissões normais (sem diálogo),
  necessárias ao WorkManager/reagendamento pós-reboot. A política de privacidade e
  a ficha listam as quatro em linguagem simples; a promessa pública passa a ser
  "sem internet, sem localização, sem acesso aos seus arquivos fora do seletor" —
  não "só duas permissões".
- **Proibidas no manifesto mesclado** (teste automatizado lê o manifesto do APK/AAB
  de release e falha se encontrar): `INTERNET`, `ACCESS_NETWORK_STATE`,
  `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `READ_EXTERNAL_STORAGE`,
  `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `CAMERA`, `RECORD_AUDIO`,
  `READ_CONTACTS`, `CALL_PHONE`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`,
  `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SYSTEM_ALERT_WINDOW`,
  `FOREGROUND_SERVICE`, `USE_BIOMETRIC` (v1).
- `android:allowBackup="false"` + `dataExtractionRules`/`fullBackupContent`
  negando banco e cofre também em transferência entre aparelhos (Android 12+).
- `FileProvider` com `exported=false`, `grantUriPermissions=true`, caminhos só de
  `cacheDir/vault-share` e `cacheDir/vault-view` (D2).
- Nenhum componente exportado além da `MainActivity` (launcher). Recebedores do
  WorkManager ficam como a biblioteca define, sem intent-filter de rede.
- `usesCleartextTraffic` irrelevante sem `INTERNET`; não declarar para não sugerir rede.

### D8 — Biometria, PIN e backup manual: v1.1, com contrato já fechado

- **Biometria/PIN: fora da v1.** Motivo técnico, não só prazo: bloquear a UI sem
  cifrar o Room é teatro de segurança (banco continua legível com aparelho
  desbloqueado/root), e vincular a chave do cofre à biometria cria risco de perda
  definitiva ao trocar digital/bloqueio. Na v1, a proteção é: aparelho bloqueado +
  cofre cifrado + backup automático desligado. Isso é dito na ajuda, sem exagero.
- **Backup manual criptografado: fora da v1, contrato definido agora** para o schema
  não travar: arquivo `.pabak` = ZIP com `manifest.json` (versão do formato, versão
  do app, data), exportação JSON das tabelas (sem arquivos em claro) e documentos
  já cifrados re-cifrados com chave derivada de senha (Argon2id ou PBKDF2-HMAC-SHA256
  com parâmetros gravados no manifesto; decidir na v1.1 com biblioteca livre
  auditada). Exportar/importar sempre por ação explícita via SAF.
- **Aviso de perda na v1** (literal, em três pontos — primeira abertura,
  configurações e ao importar o primeiro documento):
  "Seus dados ficam só neste aparelho. Se trocar de celular ou apagar o app sem
  exportar, provas, prazos e documentos guardados serão perdidos."
  Sem esse aviso, desligar backup automático é armadilha, não privacidade.

### D9 — Arquitetura e dependências

- Módulo único `app`; camadas `ui → domain → data` como §25, com quebra do
  `App.kt` por feature (G1) antes de adicionar cofre/plano.
- **Sem framework de DI** (sem Hilt/Koin): `AppContainer` manual criado na
  `Application`, expondo repositórios e reconciliador. Menos processamento de
  anotação, build mais reproduzível, manutenção proporcional ao tamanho.
- Dependências permitidas na v1 (todas livres, versões fixas em catálogo):
  Compose Material 3, Activity Compose, Lifecycle ViewModel, Room, DataStore
  Preferences, WorkManager. Qualquer outra exige justificativa + inspeção de
  manifesto/licença (R4). Nada de Coil/Glide (imagem é bitmap local amostrado),
  nada de biblioteca de PDF de terceiros (`PdfRenderer` da plataforma).
- `minSdk 26`, `targetSdk/compileSdk 35` mantidos; subir target só com teste de
  comportamento (permissões de notificação e SAF mudam entre versões).
- Strings: tudo em `strings.xml` (pt-BR), plurais com `<plurals>`, datas/horas
  formatadas com `DateTimeFormatter` em `pt-BR`; nenhum texto de UI hardcoded em
  Kotlin (verificável por busca no Marco 5).

---

## 3. Contratos (Room / DAO / Repository / domínio)

Assinaturas conceituais em Kotlin; nomes podem ajustar na implementação, semântica não.

### 3.1 DAOs (somente acesso a dados; nenhuma regra de negócio)

```kotlin
interface ExamDao {
    fun observeActive(): Flow<List<ExamEntity>>            // archivedAt IS NULL, ordem: próximo prazo
    fun observeArchived(): Flow<List<ExamEntity>>
    suspend fun byId(id: Long): ExamEntity?
    suspend fun insert(exam: ExamEntity): Long
    suspend fun update(exam: ExamEntity)
    suspend fun archive(id: Long, at: Instant)
    suspend fun restore(id: Long)
    suspend fun delete(id: Long)                            // cascata do schema cuida do resto
}

interface DeadlineDao {
    fun observeByExam(examId: Long): Flow<List<DeadlineEntity>>
    fun observeOpenWithDueDate(): Flow<List<DeadlineEntity>> // status != DONE, dueDate != NULL, prova ativa
    suspend fun byId(id: Long): DeadlineEntity?
    suspend fun insert(item: DeadlineEntity): Long
    suspend fun update(item: DeadlineEntity)
    suspend fun delete(id: Long)
}

interface ReminderDao {
    suspend fun remindersOf(deadlineId: Long): List<DeadlineReminderEntity>
    suspend fun replaceAll(deadlineId: Long, kinds: Set<OffsetKind>)  // transação
    suspend fun wasDelivered(deadlineId: Long, kind: OffsetKind, dueKey: String): Boolean
    suspend fun markDelivered(delivery: ReminderDeliveryEntity)
}

interface AccommodationDao {
    fun observeCatalog(): Flow<List<AccommodationEntity>>
    fun observeForExam(examId: Long): Flow<List<ExamAccommodationRow>> // junção + rótulo
    suspend fun setState(examId: Long, accommodationId: Long, state: AccommodationState)
    suspend fun removeFromExam(examId: Long, accommodationId: Long)
    suspend fun usageCount(accommodationId: Long): Int
}

interface DocumentDao {
    fun observeAll(): Flow<List<DocumentEntity>>
    fun observeByExam(examId: Long): Flow<List<DocumentEntity>>
    suspend fun byId(id: String): DocumentEntity?
    suspend fun insert(doc: DocumentEntity)
    suspend fun update(doc: DocumentEntity)
    suspend fun delete(id: String)
    suspend fun allIds(): List<String>                      // limpeza de órfãos (D2)
}

interface DayPlanDao {
    fun observePlan(examId: Long): Flow<ExamDayPlanEntity?>
    fun observeChecklist(examId: Long): Flow<List<DayChecklistItemEntity>>
    suspend fun upsertPlan(plan: ExamDayPlanEntity)
    suspend fun upsertItem(item: DayChecklistItemEntity)
    suspend fun deleteItem(id: Long)
}

interface ProfileDao {
    fun observe(): Flow<ProfileEntity?>                     // linha única id=1
    suspend fun upsert(profile: ProfileEntity)
}
```

### 3.2 Repositórios (donos das operações compostas)

```kotlin
interface ExamRepository {
    suspend fun createExam(draft: ExamDraft, useTemplate: Boolean): Long
    // cria prova + copia defaults p/ junção (REQUESTED) + itens do modelo, em transação
    suspend fun deleteExam(id: Long, deleteDocumentsToo: Boolean)
    // cancela lembretes; documentos viram examId=NULL ou são excluídos (arquivo+linha)
    suspend fun archiveExam(id: Long); suspend fun restoreExam(id: Long)
    // arquivar/restaurar sempre termina com ReminderReconciler.reconcileAll()
}

interface DeadlineRepository {
    suspend fun save(item: DeadlineDraft): Long             // valida, grava, reconcilia
    suspend fun markDone(id: Long); suspend fun reopen(id: Long)
    suspend fun delete(id: Long): DeadlineSnapshot          // snapshot p/ desfazer
    suspend fun restore(snapshot: DeadlineSnapshot)         // desfazer restaura + reconcilia
}

interface DocumentRepository {
    suspend fun import(uri: Uri, meta: DocumentMeta): Result<String>  // D2, streaming
    suspend fun openImage(id: String, maxPx: Int): Result<Bitmap>     // memória, sem temp
    suspend fun openPdf(id: String): Result<PdfSession>               // temp + close() apaga
    suspend fun shareUri(id: String): Result<Uri>                     // temp TTL + FileProvider
    suspend fun delete(id: String)
}

interface VaultCrypto {
    fun encryptStream(input: InputStream, documentId: String, output: OutputStream)
    fun decryptStream(input: InputStream, documentId: String, output: OutputStream)
    // falha de autenticação GCM = Result.failure tipado, nunca exceção crua p/ UI
}

interface ReminderScheduler {
    suspend fun reconcileAll()                              // único ponto de agendar/cancelar
    suspend fun cancelForExam(examId: Long)
}
```

Regra: UI/ViewModel nunca chama DAO, WorkManager ou arquivo diretamente; sempre via
repositório/reconciliador. É isso que torna desfazer, arquivar e apagar consistentes.

### 3.3 Domínio puro (sem Android, testável em JVM)

```kotlin
enum class DeadlineStatus { TODO, DONE, WAITING, REJECTED }
enum class DerivedStatus { OVERDUE, TODAY, UPCOMING, NO_DATE, DONE, WAITING, REJECTED }

fun deriveStatus(item: DeadlineItem, now: Instant): DerivedStatus
fun dueInstant(item: DeadlineItem): Instant?                // dueDate+dueTime+zone (D4)
fun reminderTargets(item: DeadlineItem, kinds: Set<OffsetKind>): List<ReminderTarget>
fun nextDeadline(items: List<DeadlineItem>, now: Instant): DeadlineItem?
fun cardSections(rows: List<ExamAccommodationRow>): CardSections  // D1/D3, omissões §23.1
```

`Clock` injetável em tudo que depende de "agora"; nenhum `Instant.now()` escondido
em regra de negócio.

---

## 4. Plano técnico em 5 marcos incrementais

Cada marco termina utilizável, com testes verdes e sem quebrar o anterior.
Ordem pensada para corrigir o que já existe antes de empilhar função nova.

### Marco 1 — Fundação corrigida e schema congelado

**Objetivo:** parar de acumular dívida antes do cofre.

- Quebrar `App.kt` por feature (`ui/home`, `ui/exams`, `ui/deadlines`, `ui/card`,
  `ui/profile`, `ui/components`, `ui/navigation`); `Entities.kt` por entidade/DAO.
- Aplicar schema D4 (junção D1, `deadline_reminders`, `reminder_deliveries`,
  `dueDate/dueTime/dueZoneId`, sem tabela `settings`); `exportSchema = true` e
  commitar `app/schemas/`. Como ainda não há release pública, recriar banco de
  desenvolvimento é aceitável **só até a primeira tag**; depois, migração obrigatória.
- Manifesto D7 (remoções do WorkManager, `dataExtractionRules`, `file_paths` restrito).
- `AppContainer` manual (D9), catálogo de versões, `Clock` injetável.
- Componente único de data/hora acessível (G6) e tokens de tema com contraste AA
  conferido nos dois temas.
- **Arquivos-chave:** `AndroidManifest.xml`, `data/local/AppDatabase.kt`,
  `data/local/dao/*`, `data/local/entity/*`, `AppContainer.kt`, `ui/components/DateTimeField.kt`.
- **Testes obrigatórios:** domínio de status/vencimento (C4/C5/C6), manifesto
  mesclado sem permissões proibidas (D7), junção D1 (snapshot e estado único).
- **Aceite:** build limpo, testes verdes, app abre vazio e cria prova como antes,
  manifesto de release conferido.

### Marco 2 — Provas, prazos e lembretes confiáveis

**Objetivo:** o núcleo que justifica o app, com a garantia do primeiro plano.

- CRUD de prova/prazo completo (§20.5–20.10), modelo de prazos §7, agrupamentos §20.9.
- `ReminderReconciler` + worker + deduplicação (D5); fallback em primeiro plano (D6);
  deep link da notificação; permissão pedida só em contexto (§20.3).
- Início com próximo prazo, próximos 7 dias e cartão de alerta (D6).
- Desfazer exclusão de prazo restaurando item e agendamento.
- **Arquivos-chave:** `domain/deadline/*`, `domain/reminder/*`,
  `notifications/ReminderScheduler.kt`, `notifications/ReminderWorker.kt`,
  `notifications/NotificationFactory.kt`, `data/repository/ExamRepository.kt`,
  `data/repository/DeadlineRepository.kt`, `ui/home/*`, `ui/exams/*`, `ui/deadlines/*`.
- **Testes obrigatórios:** cálculo de alvos (D7/D3/D1/DAY/H2, janela silenciosa,
  alvo já passado), reconciliador idempotente (rodar 2× não duplica), editar data
  cancela antigo, feito/reabrir/arquivar/restaurar, permissão negada não quebra,
  banner de vencidos aparece e some conforme D6.
- **Aceite:** criar prova com modelo, datar prazo, receber lembrete aproximado,
  negar notificação e continuar vendo o prazo, reiniciar aparelho sem perder
  agendamento futuro (teste manual registrado).

### Marco 3 — Cofre de documentos

**Objetivo:** laudo guardado com segurança e sem temporário vazando.

- `VaultCrypto` + importação streaming SAF (D2), lista/filtros/busca (§20.11),
  detalhe com prévia de imagem em memória e PDF via temporário controlado,
  compartilhar com confirmação e TTL, excluir com confirmação, vínculo com prova/prazo.
- Aviso de perda (D8) ao importar o primeiro documento; aviso "cópia não substitui
  original" permanente e discreto.
- Limpeza de órfãos/temporários na abertura (D2).
- **Arquivos-chave:** `data/vault/VaultCrypto.kt`, `data/vault/DocumentVault.kt`,
  `data/repository/DocumentRepository.kt`, `ui/documents/*`, `res/xml/file_paths.xml`.
- **Testes obrigatórios:** round-trip, adulteração falha, tipo/tamanho inválido com
  erro literal, cancelamento sem resíduo, PDF abre e temporário some ao fechar,
  TTL de 24h, excluir documento não apaga prova e vice-versa.
- **Aceite:** importar PDF e imagem reais de teste (nunca documento pessoal no repo),
  abrir, vincular, compartilhar para outro app, excluir; modo avião o tempo todo.

### Marco 4 — Plano do dia e cartão do fiscal

**Objetivo:** o dia da prova sem improviso e comunicação clara com a equipe.

- Plano do dia (§20.14) com modelo editável e alertas de edital; cartão tela cheia
  (D3) com escolha de prova, edição, texto maior/menor, compartilhar texto.
- Perfil e acomodações (§20.17) com semântica de cópia D1; primeira abertura
  completa (§20.1–20.3) se ainda não estiver fechada.
- Configurações (§20.18) sem itens mortos: nada de biometria/backup prometidos na v1.
- Ajuda/limites e sobre/privacidade (§20.19–20.20) com textos literais revisados.
- **Arquivos-chave:** `ui/dayplan/*`, `ui/card/*`, `ui/profile/*`, `ui/settings/*`,
  `ui/help/*`, `ui/onboarding/*`, `data/repository/DayPlanRepository.kt`.
- **Testes obrigatórios:** cartão omite vazios e nunca promove solicitado a deferido
  (D1), tela acesa só com cartão aberto, fonte 200% sem cortar `Fechar`, plano do
  dia a partir do modelo marcando itens, apagar todos os dados limpa banco, cofre,
  temporários e agendamentos.
- **Aceite:** fluxo completo de uma prova fictícia, do cadastro ao cartão, só com
  TalkBack e só com fonte grande, sem beco sem saída (§9).

### Marco 5 — Endurecimento, acessibilidade e release F-Droid

**Objetivo:** publicar pequeno, honesto e reproduzível.

- Auditoria TalkBack/fonte grande/contraste/alvos 48dp nos fluxos críticos;
  correções sem função nova. Busca por texto hardcoded fora de `strings.xml`.
- R8 conforme R7; build release instalado e testado; manifesto final conferido (D7).
- Ícone infinito (sem quebra-cabeça), capturas reais sem dado pessoal, metadados
  Fastlane pt-BR, `README`/`PRIVACY`/`CHANGELOG`, licença na raiz.
- `versionName 1.0.0`, `versionCode 10000`, tag `v1.0.0`; submissão ao fdroiddata
  com categoria existente (R2) e detecção por tags (R6).
- **Arquivos-chave:** `fastlane/metadata/android/pt-BR/*`, `README.md`,
  `PRIVACY.md`, `CHANGELOG.md`, `app/proguard-rules.pro`, `gradle/libs.versions.toml`.
- **Testes obrigatórios:** suíte unitária completa, instrumentados dos fluxos
  críticos (§26), instalação limpa, atualização por cima, modo avião, reboot,
  mudança de fuso, pouco espaço ao importar, arquivo inválido/grande.
- **Aceite:** critérios da §14 do escopo, um a um, com evidência; só anunciar
  "na F-Droid" depois da ficha pública e instalável (R8).

### Fora dos 5 marcos (v1.1, nesta ordem sugerida)

1. Backup manual criptografado (contrato D8) — maior valor para não perder dados.
2. Cartão em imagem/PDF (D3).
3. Bloqueio do app desenhado direito (cifrar banco ou não fazer).
4. Widget de próximo prazo; traduções além de pt-BR.

---

## 5. Checklist de manifesto sem INTERNET (resumo executável)

- [ ] Manifesto do app só com as 4 permissões da D7 e as 2 remoções `tools:node`.
- [ ] Teste automatizado lê manifesto mesclado de release e falha com qualquer
      permissão proibida da lista D7.
- [ ] `allowBackup=false` + regras de extração negando banco/cofre.
- [ ] `FileProvider` só para `cacheDir/vault-share` e `cacheDir/vault-view`.
- [ ] Nenhum componente exportado além da `MainActivity`.
- [ ] Dependência nova só após inspecionar manifesto e licença dela (R4).
- [ ] Política de privacidade lista as 4 permissões em linguagem simples.

## 6. O que esta revisão muda no escopo (para registrar)

1. §24/§10: permissões finais são 4 (inclui `WAKE_LOCK` e
   `RECEIVE_BOOT_COMPLETED` do WorkManager), com `ACCESS_NETWORK_STATE` e
   `FOREGROUND_SERVICE` removidas do merge. A promessa pública muda de redação (D7).
2. §6.9: botão de compartilhar imagem/PDF sai da v1; fica compartilhar texto (D3).
3. §8: schema substituído pelo D4 (junção, lembretes em tabela, data/hora/fuso
   separados, sem `Settings` no Room, sem miniatura).
4. §19/§20.6: autosave de formulário fora da v1; salvar explícito em prova/prazo (C14).
5. §17: decisões fechadas — nome/pacote/licença mantidos; biometria v1.1;
   backup manual v1.1 com aviso de perda na v1; cartão tela+texto na v1;
   pt-BR com strings externalizadas.
6. Estimativa §13 continua plausível **se** os marcos forem seguidos nesta ordem;
   o risco de estouro concentra-se no Marco 2 (lembretes), não no cofre.
