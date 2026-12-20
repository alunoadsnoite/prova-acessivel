# Prova Acessível — Plano executável dos Marcos 1 e 2

**Data:** 20/12/2026
**Base obrigatória:** `REVISAO-ARQUITETURA.md` (decisões D1–D9 fechadas, não reabrir)
**Natureza:** correção de rumo sobre o esqueleto existente. Contratos, assinaturas e
critérios de aceite verificáveis — **não** é código completo de produção. Trechos
Kotlin/XML abaixo são definições exatas de contrato (schema, manifesto, assinaturas),
não implementação das telas/lógica.

**Restrições inegociáveis (valem para os dois marcos):**

- Offline de verdade: sem `INTERNET`, sem Firebase, sem Google Play Services,
  sem analytics/SDK proprietário.
- Pacote `io.github.alunoadsnoite.provaacessivel`, GPL-3.0-or-later.
- UI pt-BR, todo texto em `strings.xml` (sem hardcoded em Kotlin).
- Sem framework de DI (`AppContainer` manual), sem Coil/Glide, sem biblioteca de
  PDF de terceiros (`PdfRenderer` nativo, Marco 3).
- Linguagem direta e literal; nunca prometer leitura automática de edital,
  deferimento ou "alarme garantido". Lembrete é **aproximado** (D5).

---

## 0. Estado atual conferido (ponto de partida, 20/12/2026)

Levantado no repositório local antes de escrever este plano:

| Item | Estado atual | Distância para D1–D9 |
|---|---|---|
| `ui/App.kt` | 1.509 linhas, 16 composables + `shareCardPdf` no mesmo arquivo | Quebrar por feature (Marco 1) |
| `data/Entities.kt` | 190 linhas: 4 entidades + 4 DAOs + `AppDatabase` juntos | Schema pré-D4 (ver abaixo) |
| Schema | `exams` (sem `title`, `archived: Boolean`, `examDateMillis`), `deadlines` (`dueMillis`, `hasTime`, `reminderOffsets` CSV, `enabled`), `accommodations` com `examId?` embutido e `state` textual, `profile` com `remindersEnabled`/`onboardingDone` dentro | Substituir pelo D4 inteiro |
| `exportSchema` | `false`; sem `app/schemas/` | Ligar e commitar schema (D4) |
| Manifesto do app | Só `POST_NOTIFICATIONS` + `VIBRATE`, `allowBackup=false`, FileProvider presente | Faltam declarações/remoções D7 e `dataExtractionRules` |
| Manifesto **mesclado** (debug, conferido) | Contém `ACCESS_NETWORK_STATE` e `FOREGROUND_SERVICE` herdadas do WorkManager, além de `WAKE_LOCK` e `RECEIVE_BOOT_COMPLETED` | É a contradição C1 materializada; correção D7 no Marco 1 |
| `file_paths.xml` | Expõe `cache-path shared/` | Trocar para `vault-share/` + `vault-view/` (D2/D7) |
| Cartão | Tela cheia com `FLAG_KEEP_SCREEN_ON` já aplicado/removido corretamente, **mas** com `shareCardPdf()` via `PdfDocument` gravando em `cacheDir/shared/` | Remover compartilhar PDF na v1; fica só texto (D3) |
| Lembretes | `ReminderScheduler.schedule/cancel` por prazo, nome único `reminder-<id>-<index>-<time>`, worker abre o banco por conta própria, sem deduplicação persistida, sem banner | Substituir por reconciliador único D5/D6 (Marco 2) |
| DataStore | Não está nas dependências; preferências moram na tabela `profile` | Adicionar DataStore Preferences; `profile` perde os campos de preferência (D4/C7) |
| Dependências | Versões inline no `app/build.gradle.kts`, sem catálogo `libs.versions.toml` | Catálogo com versões fixas (D9/R3) |
| Testes | `DeadlineLogicTest` (JVM, 6 testes) sobre o modelo antigo em millis | Reescrever sobre o domínio D4/D5; manter a cobertura |
| Strings | 53 chamadas `Text("...")` em `App.kt` (parte hardcoded) | Externalizar ao quebrar os arquivos (Marco 1) |

Como **ainda não há release pública**, o banco de desenvolvimento pode ser
recriado ao aplicar o D4 (apagar dados do app de teste). Isso vale **só até a
primeira tag pública**; depois, toda mudança de schema exige `Migration` (§2.6).

---

## 1. Marco 1 — Fundação corrigida e schema congelado

**Objetivo:** parar de acumular dívida antes do cofre. Termina com o app abrindo,
criando prova como antes, schema D4 congelado e manifesto D7 provado por teste.

### 1.1 Checklist de refatoração de `App.kt` (1.509 linhas → features)

Regra de execução: **mover sem mudar comportamento**. Cada passo é um commit que
compila e passa nos testes existentes. Nenhuma função nova entra no Marco 1.

Estrutura alvo (pacote base `io.github.alunoadsnoite.provaacessivel`):

```text
ui/
  App.kt                 -> só ProvaAcessivelApp (navegação + scaffold)
  navigation/Routes.kt   -> destinos e pilha (incl. deep link D6, Marco 2)
  theme/Theme.kt         -> mover de ui/Theme.kt, tokens AA conferidos
  components/
    ScreenColumn.kt, SectionTitle.kt, Buttons.kt (BigButton/BigOutlinedButton)
    LabeledField.kt
    DateTimeField.kt     -> NOVO componente único de data/hora (G6, §1.3)
    DeadlineRow.kt       -> + statusIcon
  home/HomeScreen.kt
  exams/ExamsScreen.kt, ExamFormScreen.kt, ExamDetailScreen.kt,
        TemplatePickerScreen.kt
  deadlines/DeadlineFormScreen.kt
  documents/DocumentsPlaceholder.kt   (placeholder até o Marco 3)
  card/CardPickerScreen.kt, AccommodationCardScreen.kt
  profile/ProfileScreen.kt
```

Mapa de origem → destino (funções atuais de `App.kt`):

- [ ] `ProvaAcessivelApp` fica em `ui/App.kt`, recebendo `AppContainer` (§1.4)
      em vez de `AppDatabase` cru. Telas recebem ViewModel/callbacks, nunca DAO.
- [ ] `ScreenColumn`, `SectionTitle`, `BigButton`, `BigOutlinedButton`,
      `LabeledField` → `ui/components/`.
- [ ] `statusIcon`, `DeadlineRow`, `HomeScreen` → `ui/home/` (linha reutilizável
      pode ir para `ui/components/DeadlineRow.kt` se detalhe da prova usar).
- [ ] `ExamsScreen`, `ExamFormScreen`, `TemplatePickerScreen`,
      `ExamDetailScreen` → `ui/exams/`.
- [ ] `DeadlineFormScreen` → `ui/deadlines/`.
- [ ] `DocumentsPlaceholder` → `ui/documents/` (sem prometer função do Marco 3).
- [ ] `CardPickerScreen`, `AccommodationCardScreen` → `ui/card/`.
      **`shareCardPdf` é apagado** neste passo (D3: v1 compartilha só texto);
      o botão passa a `Compartilhar texto` (§3.4). Nada de botão morto.
- [ ] `ProfileScreen` → `ui/profile/`.
- [ ] Barra de navegação inferior **não** aparece no cartão nem em formulários
      (C15/D3) — comportamento já esperado; travar com teste de UI (§4.3).
- [ ] Ao mover cada tela, externalizar os textos dela para `strings.xml`
      (plurais com `<plurals>`). Critério: busca por `Text("` nos arquivos
      movidos retorna zero fora de previews de desenvolvimento.
- [ ] Semântica mínima ao mover (não é polimento do Marco 5): títulos com
      `Modifier.semantics { heading() }`, alvos ≥48dp, status nunca só por cor
      (ícone + texto). Auditoria completa fica no Marco 5; regressão nova, não.

### 1.2 Checklist de refatoração de `Entities.kt` (190 linhas → schema D4)

`data/Entities.kt` é apagado ao final; o conteúdo se divide assim:

```text
data/local/
  AppDatabase.kt
  Converters.kt
  entity/  ProfileEntity.kt, AccommodationEntity.kt, ExamEntity.kt,
           ExamAccommodationEntity.kt, DeadlineEntity.kt,
           DeadlineReminderEntity.kt, ReminderDeliveryEntity.kt,
           DocumentEntity.kt, ExamDayPlanEntity.kt, DayChecklistItemEntity.kt
  dao/     ProfileDao.kt, AccommodationDao.kt, ExamDao.kt, DeadlineDao.kt,
           ReminderDao.kt, DocumentDao.kt, DayPlanDao.kt, AccommodationDao.kt
data/preferences/PreferencesRepository.kt   (DataStore, §2.5)
data/repository/ ExamRepository.kt, DeadlineRepository.kt (Marco 2 completa)
```

Passos, nesta ordem:

- [ ] Criar entidades/DAOs exatos da §2 (schema D4 congelado) sem apagar ainda
      o arquivo antigo; compilar.
- [ ] `AppDatabase` novo: `version = 1`, `exportSchema = true`, schemas em
      `app/schemas/` (configurar `ksp { arg("room.schemaLocation", ...) }`),
      **sem** `fallbackToDestructiveMigration` em nenhum build type.
- [ ] Semear catálogo de acomodações do modelo inicial (`isCustom = 0`) na
      criação do banco via `RoomDatabase.Callback.onCreate` ou repositório de
      inicialização idempotente — nunca em migração destrutiva.
- [ ] Adaptar domínio (`DeadlineLogic`) ao modelo `dueDate/dueTime/dueZoneId`
      (§2.4) e reescrever `DeadlineLogicTest` sobre ele (§4.1). O modelo em
      `dueMillis`/`hasTime`/`reminderOffsets` CSV **não sobrevive** ao Marco 1.
- [ ] Mover `remindersEnabled`/`onboardingDone` da tabela `profile` para o
      DataStore (§2.5); `profile` fica só com dados da pessoa/cartão.
- [ ] Apagar `data/Entities.kt` e referências ao modelo antigo; busca por
      `dueMillis`, `reminderOffsets`, `examId?` em acomodação retorna zero.
- [ ] Recriar o banco de desenvolvimento (permitido só pré-tag, §0) e conferir
      `app/schemas/.../1.json` commitado e revisado em diff.

### 1.3 Componente único de data/hora acessível (G6)

Construir uma vez no Marco 1, reusar em prova, prazo e (Marco 3) documento:

```kotlin
// ui/components/DateTimeField.kt — contrato, não implementação
@Composable
fun DateField(
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    label: String,                 // já resolvido de strings.xml pelo chamador
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,    // "Sem data" é estado válido, não erro
    errorText: String? = null
)

@Composable
fun OptionalTimeField(
    value: LocalTime?,             // null = sem hora (D4); nunca inventar 23:59
    onValueChange: (LocalTime?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorText: String? = null
)
```

Critérios: seletor Material 3 **e** digitação manual `dd/MM/aaaa` / `HH:mm`;
TalkBack lê rótulo, valor e erro; erro em texto literal (nunca só cor);
fonte do sistema a 200% sem cortar o campo; fuso exibido é o `dueZoneId`
registrado, não o do aparelho, quando divergirem (D4).

### 1.4 `AppContainer` manual (D9) e `Clock` injetável

```kotlin
// AppContainer.kt — criado na Application, sem framework de DI
class AppContainer(context: Context) {
    val clock: Clock                       // Clock.systemDefaultZone() em produção
    val database: AppDatabase              // instância única; worker usa esta via Application
    val preferences: PreferencesRepository // DataStore
    val examRepository: ExamRepository
    val deadlineRepository: DeadlineRepository
    val reminderScheduler: ReminderScheduler   // contrato §3.2 (Marco 2)
    // Marco 3 adiciona: documentRepository / documentVault (§3.1)
}
```

- [ ] `MainActivity` e `ReminderWorker` param de construir `Room.databaseBuilder`
      por conta própria; ambos obtêm dependências do `AppContainer` da
      `Application`. Banco com dois donos é proibido a partir daqui.
- [ ] Nenhuma regra de negócio chama `Instant.now()`/`System.currentTimeMillis()`
      direto; tudo recebe `Clock` (testes usam `Clock.fixed`).

### 1.5 Manifesto D7 e verificação do manifesto mesclado

Manifesto do app passa a declarar **somente**:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <!-- Herdadas do WorkManager, declaradas conscientemente (D7): -->
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <!-- Removidas do merge da biblioteca (C1): -->
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"
        tools:node="remove" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"
        tools:node="remove" />

    <application
        android:allowBackup="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        ... >
        <!-- MainActivity: único componente exportado -->
        <!-- FileProvider: exported=false, grantUriPermissions=true -->
    </application>
</manifest>
```

Checklist:

- [ ] Adicionar as 2 declarações conscientes + 2 remoções `tools:node="remove"`.
- [ ] Criar `res/xml/data_extraction_rules.xml` (Android 12+) e
      `res/xml/backup_rules.xml` negando banco e cofre em backup em nuvem **e**
      em transferência entre aparelhos (`<exclude domain="database" .../>`,
      `<exclude domain="file" path="vault/"/>` e equivalentes).
- [ ] `file_paths.xml` passa a expor somente:

```xml
<paths>
    <cache-path name="vault_share" path="vault-share/" />
    <cache-path name="vault_view" path="vault-view/" />
</paths>
```

      (Hoje expõe `shared/`; o compartilhar PDF do cartão que usava esse caminho
      é removido no mesmo marco, §1.1 — nenhum caminho fica órfão.)
- [ ] Nenhum componente exportado além da `MainActivity`; recebedores do
      WorkManager ficam como a biblioteca define.
- [ ] Não declarar `usesCleartextTraffic` (sem `INTERNET`, só sugere rede).
- [ ] **Verificação do manifesto mesclado** (o que vale é o APK, não o fonte):
      gerar `assembleRelease` (e `assembleDebug`) e inspecionar
      `app/build/intermediates/merged_manifests/<variant>/AndroidManifest.xml`
      ou `aapt2 dump permissions` no APK. Conferir:
      - presentes: exatamente `POST_NOTIFICATIONS`, `VIBRATE`, `WAKE_LOCK`,
        `RECEIVE_BOOT_COMPLETED` como `uses-permission`;
      - ausentes: toda a lista proibida da D7 (`INTERNET`,
        `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`,
        `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`,
        `CAMERA`, `RECORD_AUDIO`, `READ_CONTACTS`, `CALL_PHONE`,
        `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`,
        `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SYSTEM_ALERT_WINDOW`,
        `FOREGROUND_SERVICE`, `USE_BIOMETRIC`);
      - atenção: `android:permission="android.permission.BIND_JOB_SERVICE"` e
        `DUMP` aparecem como **atributo** de componentes do WorkManager no
        manifesto mesclado atual — não são `uses-permission` e não entram na
        conta. O teste automatizado (§4.2) lê só elementos `uses-permission`.
- [ ] Repetir a conferência a cada dependência nova (R4): manifesto da
      biblioteca inspecionado **antes** do merge, não depois.

### 1.6 Dependências e build (D9/R3)

- [ ] Criar `gradle/libs.versions.toml` com versões fixas (sem `+`); mover as
      versões inline atuais para o catálogo.
- [ ] Adicionar `androidx.datastore:datastore-preferences` (livre, Apache-2.0).
      É a única dependência nova dos Marcos 1–2. Nada de Coil/Glide/PDF de
      terceiros/DI.
- [ ] Wrapper commitado com `distributionSha256Sum`; build limpo sem
      `local.properties` nem caminho absoluto vazando.
- [ ] `minSdk 26`, `targetSdk/compileSdk 35` mantidos. R8 continua desligado
      até o Marco 5 (R7) — não ligar agora.

### 1.7 Critérios de aceite do Marco 1 (verificáveis)

1. Build limpo (`assembleDebug` + `assembleRelease`) e testes verdes.
2. App abre vazio, cria prova, cadastra prazo e mostra cartão como antes da
   refatoração (comportamento preservado, compartilhar do cartão só texto).
3. `app/schemas/.../1.json` commitado e idêntico ao schema da §2.
4. Manifesto mesclado de release passa no teste da §4.2 (4 permissões, zero
   proibidas).
5. Buscas retornam zero: `dueMillis`, `reminderOffsets`, `fallbackToDestructiveMigration`,
   `Text("` fora de preview, `shareCardPdf`.
6. Nenhum arquivo de UI acima de ~600 linhas; `App.kt` só navegação/scaffold.

---

## 2. Schema exato (D4 congelado) — Entities, DAOs, conversores, migrações

Banco `prova-acessivel.db`, `version = 1`, `exportSchema = true`, schemas em
`app/schemas/`. Sem tabela `settings` (DataStore é dono das preferências, C7).
Sem status `expired` gravado (C4). IDs `Long` autogerados, exceto
`documents.id` que é `String` UUID (nomeia arquivo e entra no AAD, D2).
Enums gravados como `TEXT` com nome estável; renomear enum exige migração.
Instantes gravados como `INTEGER` epoch-millis via conversor.

### 2.1 Entities (definições exatas)

```kotlin
// data/local/entity/ProfileEntity.kt
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,               // linha única; CHECK(id = 1) via SQL da criação
    val displayName: String? = null,
    val defaultCardPhrase: String = "",
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

// data/local/entity/AccommodationEntity.kt — catálogo (D1)
@Entity(tableName = "accommodations")
data class AccommodationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val description: String? = null,
    val isCustom: Boolean,        // 0 = modelo inicial semeado; 1 = criado pela pessoa
    val isDefault: Boolean,       // copiado p/ prova nova como REQUESTED (snapshot D1)
    val sortOrder: Int = 0,
    val createdAt: Instant
)
// Sem UNIQUE(label): homônimo personalizado é permitido no banco (D4);
// a UI evita duplicata acidental.

// data/local/entity/ExamEntity.kt
@Entity(
    tableName = "exams",
    indices = [Index("archivedAt"), Index("examAt")]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val organization: String? = null,
    val role: String? = null,
    val board: String? = null,
    val examAt: Instant? = null,
    val examZoneId: String? = null,            // IANA, ex. "America/Recife"
    val city: String? = null,
    val venue: String? = null,
    val room: String? = null,
    val editalReference: String? = null,
    val registrationNumber: String? = null,
    val competesAsPcd: PcdCompetition = PcdCompetition.UNSPECIFIED, // YES|NO|UNSPECIFIED
    val notes: String? = null,
    val archivedAt: Instant? = null,           // null = ativa (substitui o Boolean atual)
    val createdAt: Instant,
    val updatedAt: Instant
)

// data/local/entity/ExamAccommodationEntity.kt — junção D1
@Entity(
    tableName = "exam_accommodations",
    primaryKeys = ["examId", "accommodationId"],
    foreignKeys = [
        ForeignKey(ExamEntity::class, ["id"], ["examId"], onDelete = CASCADE),
        ForeignKey(AccommodationEntity::class, ["id"], ["accommodationId"],
                   onDelete = RESTRICT)   // item em uso não apaga do catálogo
    ],
    indices = [Index("accommodationId")]
)
data class ExamAccommodationEntity(
    val examId: Long,
    val accommodationId: Long,
    val state: AccommodationState,   // REQUESTED|APPROVED — estado único, nunca 2 booleanos
    val sortOrder: Int = 0,
    val updatedAt: Instant
)

// data/local/entity/DeadlineEntity.kt
@Entity(
    tableName = "deadlines",
    foreignKeys = [
        ForeignKey(ExamEntity::class, ["id"], ["examId"], onDelete = CASCADE),
        ForeignKey(DocumentEntity::class, ["id"], ["documentId"], onDelete = SET_NULL)
    ],
    indices = [Index("examId", "status"), Index("dueDate")]
)
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val templateKey: String? = null,
    val title: String,
    val dueDate: LocalDate? = null,      // TEXT ISO yyyy-MM-dd; null = sem data
    val dueTime: LocalTime? = null,      // TEXT HH:mm; null = sem hora (vence fim do dia, D4)
    val dueZoneId: String,               // IANA; padrão = fuso do aparelho ao criar
    val status: DeadlineStatus = DeadlineStatus.TODO, // TODO|DONE|WAITING|REJECTED
    val completedAt: Instant? = null,
    val sourceNote: String? = null,
    val notes: String? = null,
    val documentId: String? = null,      // FK SET NULL: apagar documento não apaga prazo
    val sortOrder: Int = 0,
    val createdAt: Instant,
    val updatedAt: Instant
)
// Não existe coluna `enabled` nem `reminderOffsets` (C3): lembrete mora na tabela filha.

// data/local/entity/DeadlineReminderEntity.kt
@Entity(
    tableName = "deadline_reminders",
    foreignKeys = [ForeignKey(DeadlineEntity::class, ["id"], ["deadlineId"],
                              onDelete = CASCADE)],
    indices = [Index(value = ["deadlineId", "offsetKind"], unique = true)]
)
data class DeadlineReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deadlineId: Long,
    val offsetKind: OffsetKind,          // D7|D3|D1|DAY|H2
    val enabled: Boolean = true
)

// data/local/entity/ReminderDeliveryEntity.kt — deduplicação D5
@Entity(
    tableName = "reminder_deliveries",
    primaryKeys = ["deadlineId", "offsetKind", "dueKey"],
    foreignKeys = [ForeignKey(DeadlineEntity::class, ["id"], ["deadlineId"],
                              onDelete = CASCADE)]
)
data class ReminderDeliveryEntity(
    val deadlineId: Long,
    val offsetKind: OffsetKind,
    val dueKey: String,                  // "<dueDate>|<dueTime ou ->|<dueZoneId>"
    val deliveredAt: Instant,
    val channel: DeliveryChannel         // NOTIFICATION|FOREGROUND_BANNER
)
// Em release, FOREGROUND_BANNER não é gravado (D6); o valor existe p/ debug.

// data/local/entity/DocumentEntity.kt — tabela nasce no Marco 1, uso no Marco 3
@Entity(
    tableName = "documents",
    foreignKeys = [ForeignKey(ExamEntity::class, ["id"], ["examId"],
                              onDelete = SET_NULL)],  // apagar prova não apaga documento
    indices = [Index("examId"), Index("category")]
)
data class DocumentEntity(
    @PrimaryKey val id: String,          // UUID; arquivo é vault/<id>.enc (caminho não gravado)
    val examId: Long? = null,
    val category: String,                // chave estável de categoria (strings.xml exibe)
    val displayName: String,             // sanitizado na importação (D2)
    val mimeType: String,                // detectado por magic bytes, nunca o declarado
    val sizeBytes: Long,
    val sha256: String,                  // hex minúsculo do conteúdo em claro
    val issuedDate: LocalDate? = null,
    val expiresDate: LocalDate? = null,
    val notes: String? = null,
    val importedAt: Instant
)

// data/local/entity/ExamDayPlanEntity.kt — uso no Marco 4, schema já congelado
@Entity(
    tableName = "exam_day_plans",
    foreignKeys = [ForeignKey(ExamEntity::class, ["id"], ["examId"], onDelete = CASCADE)]
)
data class ExamDayPlanEntity(
    @PrimaryKey val examId: Long,
    val departureTime: LocalTime? = null,
    val arrivalTargetTime: LocalTime? = null,
    val transportNotes: String? = null,
    val venueNotes: String? = null,
    val sensoryPlan: String? = null,
    val planB: String? = null,
    val afterExamNotes: String? = null,
    val updatedAt: Instant
)

// data/local/entity/DayChecklistItemEntity.kt
@Entity(
    tableName = "day_checklist_items",
    foreignKeys = [ForeignKey(ExamEntity::class, ["id"], ["examId"], onDelete = CASCADE)],
    indices = [Index("examId", "section", "sortOrder")]
)
data class DayChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val section: DaySection,             // BEFORE|TRAVEL|ARRIVAL|DURING|AFTER
    val label: String,
    val enabled: Boolean = true,
    val done: Boolean = false,
    val sortOrder: Int = 0,
    val notes: String? = null
)
```

Enums de domínio (nomes estáveis, gravados como `TEXT`):

```kotlin
enum class PcdCompetition { YES, NO, UNSPECIFIED }
enum class AccommodationState { REQUESTED, APPROVED }
enum class DeadlineStatus { TODO, DONE, WAITING, REJECTED }
enum class OffsetKind { D7, D3, D1, DAY, H2 }
enum class DeliveryChannel { NOTIFICATION, FOREGROUND_BANNER }
enum class DaySection { BEFORE, TRAVEL, ARRIVAL, DURING, AFTER }
```

Regras fechadas que o schema impõe (D4):

- `Vencido/Hoje/Próximo/Sem data` são **derivados** em domínio puro (§2.4);
  nenhum caminho grava `expired`.
- Sem hora (`dueTime = NULL`): vence 23:59:59 de `dueDate` em `dueZoneId`;
  exibição mostra só a data, nunca "23:59" inventado.
- Com hora: vence em `dueDate + dueTime` em `dueZoneId`; fuso divergente do
  aparelho só aparece como equivalente local no **detalhe**, não na lista.
- Excluir prova: cascata apaga prazos/lembretes/entregas/junções/plano/checklist;
  documentos ficam com `examId = NULL`; trabalhos de lembrete cancelados pelo
  repositório na mesma operação lógica (G7, §3.3).
- Arquivar prova: não apaga nada; suspende lembretes (D5) e sai das listas ativas.
- Renomear acomodação personalizada renomeia em todas as provas (rótulo vem do
  catálogo); UI avisa "Este nome aparece em N provas." (D1).

### 2.2 TypeConverters exatos

```kotlin
// data/local/Converters.kt
class Converters {
    @TypeConverter fun instantToLong(v: Instant?): Long? = v?.toEpochMilli()
    @TypeConverter fun longToInstant(v: Long?): Instant? = v?.let(Instant::ofEpochMilli)

    @TypeConverter fun localDateToString(v: LocalDate?): String? = v?.toString() // ISO
    @TypeConverter fun stringToLocalDate(v: String?): LocalDate? = v?.let(LocalDate::parse)

    @TypeConverter fun localTimeToString(v: LocalTime?): String? =
        v?.format(DateTimeFormatter.ofPattern("HH:mm"))
    @TypeConverter fun stringToLocalTime(v: String?): LocalTime? = v?.let(LocalTime::parse)

    @TypeConverter fun pcdToString(v: PcdCompetition) = v.name
    @TypeConverter fun stringToPcd(v: String) = PcdCompetition.valueOf(v)
    @TypeConverter fun accStateToString(v: AccommodationState) = v.name
    @TypeConverter fun stringToAccState(v: String) = AccommodationState.valueOf(v)
    @TypeConverter fun statusToString(v: DeadlineStatus) = v.name
    @TypeConverter fun stringToStatus(v: String) = DeadlineStatus.valueOf(v)
    @TypeConverter fun offsetToString(v: OffsetKind) = v.name
    @TypeConverter fun stringToOffset(v: String) = OffsetKind.valueOf(v)
    @TypeConverter fun channelToString(v: DeliveryChannel) = v.name
    @TypeConverter fun stringToChannel(v: String) = DeliveryChannel.valueOf(v)
    @TypeConverter fun sectionToString(v: DaySection) = v.name
    @TypeConverter fun stringToSection(v: String) = DaySection.valueOf(v)
}
```

Conversor de enum com `valueOf` é deliberado: valor desconhecido no banco é
erro de migração e deve falhar alto em teste, nunca virar padrão silencioso.
`LocalTime` grava só `HH:mm` (segundos não existem no domínio de prazo).

### 2.3 DAOs exatos (só acesso a dados; nenhuma regra de negócio)

```kotlin
@Dao interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1") fun observe(): Flow<ProfileEntity?>
    @Query("SELECT * FROM profile WHERE id = 1") suspend fun get(): ProfileEntity?
    @Insert(onConflict = REPLACE) suspend fun upsert(profile: ProfileEntity)
}

@Dao interface ExamDao {
    @Query("SELECT * FROM exams WHERE archivedAt IS NULL ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<ExamEntity>>   // ordem fina (próximo prazo) é do domínio
    @Query("SELECT * FROM exams WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<ExamEntity>>
    @Query("SELECT * FROM exams WHERE id = :id") fun observeById(id: Long): Flow<ExamEntity?>
    @Query("SELECT * FROM exams WHERE id = :id") suspend fun byId(id: Long): ExamEntity?
    @Insert suspend fun insert(exam: ExamEntity): Long
    @Update suspend fun update(exam: ExamEntity)
    @Query("UPDATE exams SET archivedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun archive(id: Long, at: Instant)
    @Query("UPDATE exams SET archivedAt = NULL, updatedAt = :at WHERE id = :id")
    suspend fun restore(id: Long, at: Instant)
    @Query("DELETE FROM exams WHERE id = :id") suspend fun delete(id: Long)
}

@Dao interface DeadlineDao {
    @Query("SELECT * FROM deadlines WHERE examId = :examId ORDER BY sortOrder, id")
    fun observeByExam(examId: Long): Flow<List<DeadlineEntity>>
    @Query("""SELECT d.* FROM deadlines d JOIN exams e ON e.id = d.examId
              WHERE e.archivedAt IS NULL AND d.status != 'DONE' AND d.dueDate IS NOT NULL""")
    fun observeOpenWithDueDate(): Flow<List<DeadlineEntity>>  // Início + banner D6
    @Query("SELECT * FROM deadlines WHERE id = :id") suspend fun byId(id: Long): DeadlineEntity?
    @Insert suspend fun insert(item: DeadlineEntity): Long
    @Insert suspend fun insertAll(items: List<DeadlineEntity>): List<Long>
    @Update suspend fun update(item: DeadlineEntity)
    @Query("DELETE FROM deadlines WHERE id = :id") suspend fun delete(id: Long)
}

@Dao interface ReminderDao {
    @Query("SELECT * FROM deadline_reminders WHERE deadlineId = :deadlineId")
    suspend fun remindersOf(deadlineId: Long): List<DeadlineReminderEntity>
    @Query("SELECT * FROM deadline_reminders WHERE enabled = 1")
    suspend fun allEnabled(): List<DeadlineReminderEntity>     // entrada do reconciliador
    @Query("DELETE FROM deadline_reminders WHERE deadlineId = :deadlineId")
    suspend fun deleteForDeadline(deadlineId: Long)
    @Insert(onConflict = REPLACE)
    suspend fun insertAll(items: List<DeadlineReminderEntity>)
    // replaceAll(deadlineId, kinds) = deleteForDeadline + insertAll numa @Transaction
    // no repositório; DAO não expõe transação composta solta.
    @Query("""SELECT EXISTS(SELECT 1 FROM reminder_deliveries
              WHERE deadlineId = :deadlineId AND offsetKind = :kind AND dueKey = :dueKey)""")
    suspend fun wasDelivered(deadlineId: Long, kind: OffsetKind, dueKey: String): Boolean
    @Insert(onConflict = IGNORE) suspend fun markDelivered(d: ReminderDeliveryEntity): Long
}

@Dao interface AccommodationDao {
    @Query("SELECT * FROM accommodations ORDER BY sortOrder, label COLLATE NOCASE")
    fun observeCatalog(): Flow<List<AccommodationEntity>>
    @Query("SELECT * FROM accommodations WHERE isDefault = 1 ORDER BY sortOrder, id")
    suspend fun defaults(): List<AccommodationEntity>          // snapshot D1 ao criar prova
    @Query("""SELECT a.id AS accommodationId, a.label AS label, a.description AS description,
                     j.state AS state, j.sortOrder AS sortOrder
              FROM exam_accommodations j JOIN accommodations a ON a.id = j.accommodationId
              WHERE j.examId = :examId ORDER BY j.sortOrder, a.label COLLATE NOCASE""")
    fun observeForExam(examId: Long): Flow<List<ExamAccommodationRow>>
    @Insert suspend fun insertCatalog(item: AccommodationEntity): Long
    @Update suspend fun updateCatalog(item: AccommodationEntity)
    @Insert(onConflict = REPLACE) suspend fun upsertJoin(row: ExamAccommodationEntity)
    @Query("""UPDATE exam_accommodations SET state = :state, updatedAt = :at
              WHERE examId = :examId AND accommodationId = :accommodationId""")
    suspend fun setState(examId: Long, accommodationId: Long,
                         state: AccommodationState, at: Instant)
    @Query("""DELETE FROM exam_accommodations
              WHERE examId = :examId AND accommodationId = :accommodationId""")
    suspend fun removeFromExam(examId: Long, accommodationId: Long)
    @Query("SELECT COUNT(*) FROM exam_accommodations WHERE accommodationId = :id")
    suspend fun usageCount(id: Long): Int                     // aviso de renomear (D1)
    @Query("DELETE FROM accommodations WHERE id = :id") suspend fun deleteCatalog(id: Long)
    // deleteCatalog falha por RESTRICT se estiver em uso — comportamento esperado.
}

data class ExamAccommodationRow(
    val accommodationId: Long, val label: String, val description: String?,
    val state: AccommodationState, val sortOrder: Int
)

@Dao interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>
    @Query("SELECT * FROM documents WHERE examId = :examId ORDER BY importedAt DESC")
    fun observeByExam(examId: Long): Flow<List<DocumentEntity>>
    @Query("SELECT * FROM documents WHERE id = :id") suspend fun byId(id: String): DocumentEntity?
    @Insert suspend fun insert(doc: DocumentEntity)
    @Update suspend fun update(doc: DocumentEntity)
    @Query("DELETE FROM documents WHERE id = :id") suspend fun delete(id: String)
    @Query("SELECT id FROM documents") suspend fun allIds(): List<String> // órfãos D2
}

@Dao interface DayPlanDao {
    @Query("SELECT * FROM exam_day_plans WHERE examId = :examId")
    fun observePlan(examId: Long): Flow<ExamDayPlanEntity?>
    @Query("""SELECT * FROM day_checklist_items WHERE examId = :examId
              ORDER BY section, sortOrder, id""")
    fun observeChecklist(examId: Long): Flow<List<DayChecklistItemEntity>>
    @Insert(onConflict = REPLACE) suspend fun upsertPlan(plan: ExamDayPlanEntity)
    @Insert(onConflict = REPLACE) suspend fun upsertItem(item: DayChecklistItemEntity)
    @Query("DELETE FROM day_checklist_items WHERE id = :id") suspend fun deleteItem(id: Long)
}
```

### 2.4 Domínio puro (sem Android, testável em JVM)

```kotlin
// domain/deadline/DeadlineDomain.kt — substitui o DeadlineLogic atual em millis
enum class DerivedStatus { OVERDUE, TODAY, UPCOMING, NO_DATE, DONE, WAITING, REJECTED }

fun dueInstant(item: DeadlineEntity): Instant?
// null se dueDate null; sem hora = dueDate 23:59:59 em dueZoneId (D4)

fun dueKey(item: DeadlineEntity): String
// "<dueDate>|<dueTime ou ->|<dueZoneId>"; muda só quando data/hora/fuso mudam (D5)

fun deriveStatus(item: DeadlineEntity, now: Instant): DerivedStatus
// DONE/WAITING/REJECTED vêm do status gravado; TODO deriva OVERDUE/TODAY/UPCOMING/NO_DATE
// comparando no fuso do prazo (dueZoneId), não no do aparelho (C6)

fun nextDeadline(items: List<DeadlineEntity>, now: Instant): DeadlineEntity?
fun cardSections(rows: List<ExamAccommodationRow>): CardSections
// approved = APPROVED; requested = REQUESTED; omissões da §23.1 do escopo (D1/D3)
```

### 2.5 Preferências (DataStore, dono único — C7)

```kotlin
// data/preferences/PreferencesRepository.kt
data class AppPreferences(
    val remindersEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val cardTextScale: Float = 1.0f        // texto maior/menor do cartão (D3)
)

interface PreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setRemindersEnabled(enabled: Boolean)  // termina reconciliando (D5)
    suspend fun setOnboardingDone(done: Boolean)
    suspend fun setCardTextScale(scale: Float)
}
```

Nenhuma preferência mora no Room a partir do Marco 1. Desligar
`remindersEnabled` cancela todos os trabalhos via reconciliador; religar
reagenda os futuros (sem disparar os que já passaram, §3.2).

### 2.6 Migrações e teste de schema (setup)

- `AppDatabase`: `@Database(entities = [...10 entidades...], version = 1,
  exportSchema = true)`, `@TypeConverters(Converters::class)`.
- KSP: `arg("room.schemaLocation", "$projectDir/schemas")`; `app/schemas/`
  commitado; diff de schema é revisado como código.
- **Pré-tag (agora):** recriar banco de desenvolvimento é permitido uma vez,
  ao aplicar o D4. Nenhum `fallbackToDestructiveMigration` entra no código
  para isso — apaga-se os dados do app de teste manualmente.
- **Pós-tag:** toda mudança de schema sobe `version`, traz `Migration`
  explícita registrada no `AppContainer` e teste com `MigrationTestHelper`
  a partir de **cada** versão já publicada:

```kotlin
// androidTest: MigrationTest (esqueleto do setup, entra com a primeira migração)
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)
    // Para cada versão publicada v: createDatabase(name, v) -> inserir linhas
    // representativas -> runMigrationsAndValidate(name, v+1, true, MIGRATION_v_v1)
    // -> conferir dados preservados e FKs íntegras (PRAGMA foreign_key_check vazio).
}
```

- Teste de schema no Marco 1 (sem migração ainda): abrir banco em memória,
  inserir prova + junção + prazo + lembrete, apagar a prova e conferir cascata
  e `documents.examId = NULL` (§4.2).

---

## 3. Contratos de comportamento (assinaturas completas)

### 3.1 `VaultCrypto` / `DocumentVault` (D2) — contrato congelado agora, uso no Marco 3

O cofre é implementado no Marco 3, mas as assinaturas entram neste plano porque
o schema (`documents`), o manifesto (`file_paths`) e o `AppContainer` dos
Marcos 1–2 já dependem delas. Nada aqui autoriza antecipar a UI do cofre.

```kotlin
// data/vault/VaultCrypto.kt
interface VaultCrypto {
    /**
     * Cifra em fluxo: lê [input] em buffer de 64 KiB, grava em [output] no
     * formato [magic "PAV1"][versão 1B][ivLen 1B][IV 12B][ciphertext+tag GCM].
     * AES-256-GCM, chave do Android Keystore alias "provaacessivel_vault_v1",
     * sem vínculo biométrico e sem setUserAuthenticationRequired na v1.
     * AAD = "<documentId>:<versãoDoFormato>".
     * Retorna SHA-256 (hex) e tamanho do conteúdo em claro, calculados no
     * mesmo fluxo. Não fecha os streams (quem chama é dono).
     */
    suspend fun encryptStream(
        input: InputStream, documentId: String, output: OutputStream
    ): Result<VaultDigest>

    /**
     * Decifra em fluxo validando magic, versão e tag GCM.
     * Adulteração de 1 byte ou arquivo trocado => Result.failure tipado
     * (VaultError.AuthenticationFailed), nunca exceção crua para a UI,
     * nunca apaga o arquivo cifrado.
     */
    suspend fun decryptStream(
        input: InputStream, documentId: String, output: OutputStream
    ): Result<Unit>
}

data class VaultDigest(val sha256: String, val sizeBytes: Long)

sealed interface VaultError {
    data object AuthenticationFailed : VaultError   // tag GCM/AAD não confere
    data object KeyUnavailable : VaultError         // chave invalidada/ausente (G4)
    data object UnsupportedFormat : VaultError      // magic/versão desconhecidos
    data object TooLarge : VaultError               // > 25 MiB durante a leitura
    data object UnsupportedType : VaultError        // magic bytes fora de PDF/JPEG/PNG/WebP
    data class Io(val cause: Throwable) : VaultError
}
```

```kotlin
// data/vault/DocumentVault.kt — arquivos; banco fica no DocumentRepository
interface DocumentVault {
    /**
     * Importação em fluxo único (G3): valida magic bytes e limite de 25 MiB
     * durante a leitura, hasheia e cifra para filesDir/vault/tmp-<uuid>.enc;
     * só renomeia para <documentId>.enc após o chamador confirmar a linha no
     * banco. Qualquer falha/cancelamento apaga o temporário e não deixa resíduo.
     * MIME retornado é o detectado, nunca o declarado pelo provedor.
     */
    suspend fun importToVault(
        source: InputStream, documentId: String
    ): Result<VaultImport>

    /** Imagem: decifra para memória com amostragem. Nenhum arquivo temporário. */
    suspend fun openImage(documentId: String, maxPx: Int): Result<Bitmap>

    /**
     * PDF: decifra para cacheDir/vault-view/<uuid>/documento.pdf (nome interno
     * fixo, sem nome do usuário) e devolve sessão; close() apaga o diretório.
     * Morte do processo antes do close é coberta pela limpeza de abertura (TTL).
     */
    suspend fun openPdf(documentId: String): Result<PdfSession>

    /**
     * Compartilhar: decifra para cacheDir/vault-share/<uuid>/<nomeSanitizado>
     * e devolve Uri do FileProvider (FLAG_GRANT_READ_URI_PERMISSION).
     * NÃO apagar ao voltar do seletor (C10): limpeza só por TTL de 24h.
     */
    suspend fun shareUri(documentId: String, displayName: String): Result<Uri>

    /** Apaga o .enc. Falha aqui não apaga a linha; órfão é limpo na abertura. */
    suspend fun deleteEncrypted(documentId: String): Result<Unit>

    /**
     * Limpeza de abertura: temporários de vault-view/vault-share com >24h e
     * arquivos em vault/ sem linha em documents com >24h são apagados.
     * Nunca apaga .enc com linha correspondente, mesmo se ilegível (G4).
     */
    suspend fun cleanupOnStart(knownDocumentIds: Set<String>)
}

data class VaultImport(val mimeType: String, val sizeBytes: Long, val sha256: String)

interface PdfSession : Closeable {
    val renderer: PdfRenderer   // nativo; nenhuma biblioteca de PDF de terceiros
    override fun close()        // fecha renderer/PFD e apaga o temporário
}
```

Regras que as assinaturas impõem (D2):

- Buffer fixo de 64 KiB em todo o fluxo; proibido `readBytes()` em documento.
- Nome de exibição sanitizado (sem `/`, sem `..`, máx. 120 caracteres); nome em
  disco é sempre o `documentId`, nunca o nome do usuário.
- Sem miniaturas na v1 (C16): lista mostra ícone por categoria/tipo.
- Erro literal ao falhar abertura: "Não foi possível abrir este documento
  neste aparelho. A cópia continua guardada; se o problema repetir, importe o
  documento de novo." Nunca crash, nunca apagar `.enc` por falha de leitura.
- `file_paths.xml` expõe só `vault-share/` e `vault-view/` (§1.5); nunca
  `filesDir/vault`.

### 3.2 Lembretes: `ReminderReconciler` + `ReminderWorker` (D5)

Substitui o `ReminderScheduler.schedule/cancel` atual (por prazo, nome com
índice e horário, sem deduplicação). A partir do Marco 2 existe **uma única
porta** de agendar/cancelar.

```kotlin
// domain/reminder/ReminderTargets.kt — domínio puro, testável em JVM
data class ReminderTarget(
    val deadlineId: Long,
    val offsetKind: OffsetKind,
    val dueKey: String,
    val fireAt: Instant            // horário-alvo (aproximado na entrega, D5)
)

fun reminderTargets(
    item: DeadlineEntity,
    enabledKinds: Set<OffsetKind>,
    now: Instant
): List<ReminderTarget>
// Regras §22 do escopo, fechadas:
// - D7/D3/D1: 09:00 no fuso do prazo, N dias antes de dueDate.
// - DAY: 09:00 ou 2h antes do vencimento, o que vier primeiro, nunca antes das 07:00.
// - H2: só existe se dueTime != null; alvo = vencimento - 2h.
// - Alvo já passado não agenda (sem disparo retroativo em massa).
// - Janela silenciosa 21:00-07:00 vale para o ALVO: alvo dentro dela é
//   deslocado para as 07:00 seguintes, salvo DAY/H2 já limitados acima.
// - Sem dueDate: nenhum alvo.
```

```kotlin
// notifications/ReminderScheduler.kt
interface ReminderScheduler {
    /**
     * Única porta de agendar/cancelar. Lê banco + preferências, calcula o
     * conjunto desejado de trabalhos e aplica o diff no WorkManager.
     * Idempotente: rodar 2x seguidas não duplica nem reagenda à toa.
     * Chamado em: criar/editar/marcar feito/reabrir/excluir prazo;
     * arquivar/restaurar/apagar prova; ligar/desligar lembretes;
     * abertura do app; volta ao primeiro plano (ON_START, junto do banner D6).
     * Reboot é coberto pelo WorkManager (RECEIVE_BOOT_COMPLETED, D7).
     */
    suspend fun reconcileAll()

    /** Cancela todos os trabalhos de uma prova (apagar/arquivar). */
    suspend fun cancelForExam(examId: Long)
}
```

Mecanismo fechado (D5):

- Um `OneTimeWorkRequest` por (prazo, antecedência), nome único
  `reminder-<deadlineId>-<offsetKind>`, `ExistingWorkPolicy.REPLACE`,
  `initialDelay = fireAt - agora`. Sem alarme exato, sem
  `SCHEDULE_EXACT_ALARM`. Tag comum `reminders` para cancelamento em massa
  ao desligar nas configurações.
- Entrada do worker: **só** `deadlineId`, `offsetKind` e `dueKey`. Título,
  prova e data são relidos do banco na hora do disparo (o desenho atual grava
  título/data no `inputData` e envelhece se a pessoa editar o prazo).
- **Tolerância declarada:** meta de engenharia = disparar em
  [alvo, alvo + 2h] em aparelho sem restrição agressiva de bateria. Interface
  e ajuda dizem "lembrete aproximado neste aparelho", nunca "alarme
  garantido". Isso é critério de aceite de texto (§4.4).
- Atraso para dentro da janela silenciosa **não** descarta a notificação;
  descarta em silêncio só se o prazo já estiver feito/excluído/arquivado ou
  os lembretes desligados.
- Permissão de notificação negada: nenhum erro repetido; prazos seguem no
  Início e no banner D6; configurações mostram aviso discreto com caminho
  para ativar. Permissão é pedida só em contexto (ao ativar lembretes),
  nunca na abertura fria.
- Canal único `prazos`, importância padrão, sem som customizado na v1.
  Conteúdo sem diagnóstico/nota/documento. Toque abre o detalhe (D6).

```kotlin
// notifications/ReminderWorker.kt — contrato do doWork(), nesta ordem
class ReminderWorker(...) : CoroutineWorker(...) {
    override suspend fun doWork(): Result {
        // 1. Lê deadlineId/offsetKind/dueKey da entrada; inválido => success (silêncio).
        // 2. Obtém dependências do AppContainer (nunca constrói banco próprio).
        // 3. Relê prazo e prova; se apagado/feito/arquivado/lembretes desligados
        //    ou dueKey não confere mais com o prazo atual => success sem postar.
        // 4. Deduplicação: wasDelivered(deadlineId, offsetKind, dueKey)?
        //    Se sim => success sem postar de novo.
        // 5. Sem permissão POST_NOTIFICATIONS (API 33+) => success sem postar
        //    e SEM marcar entregue (banner D6 continua sendo a garantia).
        // 6. Posta a notificação (NotificationFactory) e marca entregue
        //    (channel = NOTIFICATION) na mesma operação lógica.
        // 7. Falha transitória de banco => Result.retry() com backoff padrão;
        //    qualquer outra falha => success (lembrete não vira loop).
    }
    companion object {
        const val KEY_DEADLINE_ID = "deadline_id"
        const val KEY_OFFSET_KIND = "offset_kind"
        const val KEY_DUE_KEY = "due_key"
        fun uniqueName(deadlineId: Long, kind: OffsetKind) =
            "reminder-$deadlineId-${kind.name}"
    }
}
```

Editar data/hora/fuso muda `dueKey` e permite novo ciclo de lembretes; editar
só o título, não. Marcar feito cancela os trabalhos futuros daquele prazo via
reconciliador; reabrir reagenda os que ainda estão no futuro.

### 3.3 Repositórios (donos das operações compostas)

```kotlin
interface ExamRepository {
    suspend fun createExam(draft: ExamDraft, useTemplate: Boolean): Long
    // Transação única: prova + cópia dos defaults p/ junção como REQUESTED
    // (snapshot D1) + prazos do modelo (se useTemplate) + lembretes padrão.
    // Termina com reconcileAll().
    suspend fun updateExam(id: Long, draft: ExamDraft)      // não toca junção/perfil
    suspend fun archiveExam(id: Long)                       // suspende lembretes
    suspend fun restoreExam(id: Long)                       // reagenda futuros
    suspend fun deleteExam(id: Long, deleteDocumentsToo: Boolean)
    // Ordem (G7): cancelar trabalhos da prova -> apagar prova (cascata) ->
    // documentos: examId=NULL (padrão) ou, se deleteDocumentsToo, apagar
    // linha+arquivo de cada um (falha de arquivo vira órfão p/ limpeza D2).
}

interface DeadlineRepository {
    suspend fun save(draft: DeadlineDraft): Long
    // Valida (título não vazio; H2 exige hora), grava prazo + lembretes
    // (replaceAll transacional) e reconcilia.
    suspend fun markDone(id: Long)      // completedAt = clock; cancela futuros
    suspend fun reopen(id: Long)        // volta TODO; reagenda futuros
    suspend fun delete(id: Long): DeadlineSnapshot   // snapshot p/ desfazer
    suspend fun restore(snapshot: DeadlineSnapshot)  // restaura + reconcilia
}

data class DeadlineSnapshot(
    val deadline: DeadlineEntity,
    val reminders: List<DeadlineReminderEntity>
)
```

UI/ViewModel nunca chama DAO, WorkManager ou arquivo diretamente — sempre via
repositório/reconciliador. É isso que torna desfazer, arquivar e apagar
consistentes entre banco, trabalhos e (Marco 3) arquivos.

### 3.4 Cartão do fiscal (D3) — contrato que os Marcos 1–2 já respeitam

- Tela cheia em Compose + compartilhar **texto** apenas. Botão:
  `Compartilhar texto`. Botão de imagem/PDF **não existe** na v1 (o
  `shareCardPdf` atual é removido no Marco 1, §1.1).
- Tela acesa: `FLAG_KEEP_SCREEN_ON` ao entrar, removido ao sair, via
  `DisposableEffect`. Brilho só por `window.attributes.screenBrightness` ao
  tocar em `Aumentar brilho`, restaurado ao sair. Sem `WAKE_LOCK` para o cartão.
- Conteúdo lê só a junção da prova (D1): "deferidas" = `APPROVED`;
  "solicitadas, aguardando confirmação" = `REQUESTED`. Solicitado **nunca**
  aparece como deferido. Vazios são omitidos; diagnóstico/CID fora por padrão.
- Acessibilidade: título com `heading()`, listas na ordem visual, `Fechar`
  fixo ≥56dp alcançável com TalkBack, texto maior/menor sem sair da tela,
  contraste AA nos dois temas, fonte do sistema a 200% sem cortar o `Fechar`.
- Barra de navegação inferior não aparece no cartão nem em formulários.

### 3.5 Banner de fallback em primeiro plano (D6) — a garantia real

```kotlin
// domain/home/HomeAlert.kt — domínio puro
data class HomeAlert(val overdueCount: Int, val dueTodayCount: Int) {
    val total: Int get() = overdueCount + dueTodayCount
    val visible: Boolean get() = total > 0
}

fun homeAlert(items: List<DeadlineEntity>, now: Instant): HomeAlert
// Conta só prazos TODO/WAITING de provas ativas com dueDate, derivados
// OVERDUE/TODAY no fuso de cada prazo. DONE/REJECTED/arquivada não contam.
```

```kotlin
// ui/home/HomeViewModel.kt — contrato de estado
data class HomeUiState(
    val alert: HomeAlert?,          // null = nenhum cartão de alerta
    val nextDeadline: DeadlineEntity?,
    val upcoming: List<DeadlineEntity>   // próximos 7 dias
)

// Eventos: onForeground() (ON_START) -> reconcileAll() + recalcular alerta
//          onAlertDismissed() -> esconde só nesta sessão
```

Comportamento fechado (D6):

- Ao abrir o app e ao voltar ao primeiro plano (`ON_START`): reconciliar
  lembretes (§3.2) e recalcular vencidos + hoje de provas ativas.
- Havendo item vencido/hoje não reconhecido nesta sessão, o **Início** mostra
  cartão de alerta no topo (ícone + texto, `liveRegion` educado para TalkBack):
  "N prazo(s) vencido(s) ou vencendo hoje. Toque para conferir." (plural via
  `<plurals>`). Não é diálogo modal, não bloqueia, não muda de tela sozinho.
- Toque no cartão leva à lista de prazos filtrada; `Entendi` esconde **só
  nesta sessão** — reaparece na próxima abertura se continuar vencido.
  Insistência calma, sem punição, sem streak.
- Banner **não** consome a entrega da notificação: em release não grava
  `reminder_deliveries`; se a notificação chegar depois, posta uma única vez.
- Deep link da notificação: `MainActivity` com extras `examId`/`deadlineId`;
  pilha resultante = Início → Detalhe da prova → Prazos, com voltar funcional.
  IDs inválidos/apagados caem no Início, sem crash.

---

## 4. Marco 2 — Provas, prazos e lembretes confiáveis

**Objetivo:** o núcleo que justifica o app, com a garantia do primeiro plano.
Só começa com o Marco 1 aceito (§1.7).

### 4.1 Escopo executável

- [ ] CRUD completo de prova e prazo sobre o schema D4 (formulários salvam só
      no botão `Salvar`, com diálogo ao sair com alterações; plano/perfil/
      configurações gravam na hora — C14 fechado, sem autosave de formulário).
- [ ] Criar prova com modelo de prazos: prazos do modelo + lembretes padrão
      (`D7/D3/D1/DAY` conforme o tipo) numa transação (§3.3).
- [ ] Acomodações da prova pela junção D1: adicionar do catálogo/criar
      personalizada, marcar solicitado/deferido, remover desta prova;
      perfil edita só os defaults (snapshot, sem efeito retroativo).
- [ ] Agrupamentos da lista de prazos por status derivado (vencido, hoje,
      próximos, sem data, concluídos), ordenação estável documentada.
- [ ] `ReminderReconciler` + `ReminderWorker` + deduplicação (§3.2);
      permissão de notificação pedida só em contexto.
- [ ] Início: próximo prazo, próximos 7 dias e cartão de alerta (§3.5).
- [ ] Desfazer exclusão de prazo restaurando item, lembretes e agendamento.
- [ ] Deep link da notificação com pilha Início → Prova → Prazos (§3.5).
- [ ] Texto de ajuda/configurações dizendo "lembrete aproximado neste
      aparelho" e o caminho para ativar notificações se negadas.

**Arquivos-chave:** `domain/deadline/*`, `domain/reminder/*`,
`domain/home/HomeAlert.kt`, `notifications/ReminderScheduler.kt`,
`notifications/ReminderWorker.kt`, `notifications/NotificationFactory.kt`,
`data/repository/ExamRepository.kt`, `data/repository/DeadlineRepository.kt`,
`ui/home/*`, `ui/exams/*`, `ui/deadlines/*`, `ui/card/*`.

### 4.2 Critérios de aceite do Marco 2 (verificáveis)

1. Criar prova com modelo, datar um prazo e receber o lembrete aproximado
   (janela [alvo, alvo + 2h] em aparelho de teste sem restrição agressiva).
2. Negar a permissão de notificação e continuar vendo o prazo no Início e no
   banner; nenhum erro repetido.
3. Marcar feito cancela lembretes futuros; reabrir reagenda; arquivar suspende;
   restaurar reagenda; apagar prova não deixa trabalho órfão.
4. Editar a data cancela o agendamento antigo e agenda o novo ciclo
   (`dueKey` novo); editar só o título não redispara lembrete já entregue.
5. Reiniciar o aparelho sem perder agendamento futuro (teste manual
   registrado com aparelho/versão do Android).
6. Tocar na notificação abre Início → Prova → Prazos; notificação de prazo
   apagado abre o Início sem crash.
7. Desfazer exclusão restaura prazo, lembretes e agendamento.
8. Cartão nunca mostra solicitado como deferido (teste §4.3) e compartilha
   só texto.

---

## 5. Testes mínimos anti-regressão (antes do Marco 3)

Regra: nenhum teste abaixo é opcional para fechar os Marcos 1–2. Teste que
depende de "agora" usa `Clock.fixed`; teste de lembrete não espera relógio real.
Nomes em pt-BR descrevendo o comportamento, como o `DeadlineLogicTest` atual.

### 5.1 Unitários JVM (`app/src/test/`) — domínio puro, sem Android

**Status derivado e vencimento (C4/C5/C6, D4)** — reescreve o
`DeadlineLogicTest` atual sobre `dueDate/dueTime/dueZoneId`:

- [ ] Prazo TODO ontem (sem hora) deriva `OVERDUE`; hoje deriva `TODAY`;
      amanhã deriva `UPCOMING`; sem data deriva `NO_DATE`.
- [ ] `DONE`/`WAITING`/`REJECTED` nunca derivam `OVERDUE`, mesmo com data passada.
- [ ] Sem hora vence às 23:59:59 de `dueDate` em `dueZoneId`: às 23:00 do dia
      ainda é `TODAY`; às 00:01 do dia seguinte é `OVERDUE`.
- [ ] Com hora vence na hora registrada: 1 minuto antes `TODAY`, 1 minuto
      depois `OVERDUE` (mesmo dia).
- [ ] Fuso jurídico: prazo 23:59 `America/Recife` continua `TODAY` para quem
      está em fuso adiantado onde já virou o dia local (e vice-versa).
- [ ] Editar a data de um prazo vencido "desvence" (prova que `expired` não é
      gravado).
- [ ] `dueKey` muda ao editar data, hora ou fuso; não muda ao editar título.

**Alvos de lembrete (D5)** — `reminderTargets` com `Clock.fixed`:

- [ ] `D7/D3/D1` disparam às 09:00 no fuso do prazo, N dias antes de `dueDate`.
- [ ] `DAY` sem hora dispara às 09:00 do dia; com hora limite às 10:00 dispara
      às 08:00 (2h antes, o que vier primeiro); com hora limite às 08:30
      dispara às 07:00 (piso), nunca antes.
- [ ] `H2` só existe com `dueTime != null`; sem hora, nenhum alvo `H2`.
- [ ] Alvo já passado não agenda (criar prazo para amanhã não dispara `D7`
      retroativo); alvo futuro agenda normalmente.
- [ ] Alvo dentro da janela silenciosa 21:00–07:00 é deslocado para as 07:00
      seguintes (exceto `DAY`/`H2` já limitados pela regra acima).
- [ ] Sem `dueDate`, nenhum alvo; tipo desligado (`enabled = false`) não gera alvo.
- [ ] Prazo em fuso diferente do aparelho: alvo calculado no fuso do prazo.

**Junção e cartão (D1/D3)** — `cardSections` e snapshot:

- [ ] Item `REQUESTED` aparece só em "solicitadas", nunca em "deferidas".
- [ ] Item fora da junção não aparece no cartão; perfil não alimenta o cartão.
- [ ] Ordenação por `sortOrder` da junção, empate por rótulo crescente.
- [ ] Seções vazias são omitidas (sem título órfão no cartão/texto).

**Banner de fallback (D6)** — `homeAlert`:

- [ ] Conta vencidos + hoje só de provas ativas e status `TODO`/`WAITING`.
- [ ] `DONE`/`REJECTED`/prova arquivada/sem data não contam.
- [ ] Sem item pendente, `visible = false` (nenhum cartão no Início).

**Conversores (§2.2):**

- [ ] Round-trip de `Instant`, `LocalDate`, `LocalTime` (`HH:mm`) e de cada enum.
- [ ] Valor de enum desconhecido falha alto (não vira padrão silencioso).

### 5.2 Instrumentados (`app/src/androidTest/`) — banco, manifesto, worker

**Schema e cascata (D4)** — Room em memória:

- [ ] Inserir prova + junção + prazo + lembretes + documento vinculado; apagar
      a prova apaga junção/prazos/lembretes/entregas e deixa
      `documents.examId = NULL` (documento sobrevive).
- [ ] Apagar item de catálogo em uso falha por `RESTRICT`; remover da prova
      apaga só a junção.
- [ ] `deadline_reminders` rejeita duplicata `(deadlineId, offsetKind)` (índice único).
- [ ] `reminder_deliveries` rejeita duplicata `(deadlineId, offsetKind, dueKey)`.
- [ ] Criar prova copia defaults como `REQUESTED`; editar `isDefault` depois
      não altera a junção existente (snapshot D1).
- [ ] `PRAGMA foreign_key_check` vazio após as operações acima.

**Manifesto mesclado (D7)** — o teste que trava a contradição C1:

- [ ] Teste lê os `uses-permission` do manifesto do APK instalado
      (`PackageManager.getPackageInfo(..., GET_PERMISSIONS)`) e afirma:
      conjunto **exatamente** `{POST_NOTIFICATIONS, VIBRATE, WAKE_LOCK,
      RECEIVE_BOOT_COMPLETED}`; qualquer permissão proibida da lista D7 falha
      o build de teste. Roda em debug e release.
- [ ] `FileProvider` resolve URI só dentro de `cacheDir/vault-share` e
      `vault-view`; caminho em `filesDir/vault` lança `IllegalArgumentException`.

**Reconciliador e worker (D5)** — WorkManager de teste (`TestDriver`):

- [ ] `reconcileAll()` duas vezes seguidas mantém o mesmo conjunto de trabalhos
      únicos (idempotente, sem duplicar).
- [ ] Editar data cancela o trabalho antigo e agenda o novo; marcar feito
      cancela; reabrir reagenda; arquivar cancela; restaurar reagenda;
      apagar prova não deixa trabalho com o nome daquela prova/prazo.
- [ ] Desligar lembretes nas configurações cancela tudo; religar agenda só os
      alvos futuros.
- [ ] Worker com prazo apagado/feito/arquivado ou `dueKey` velho termina em
      sucesso **sem** postar notificação.
- [ ] Worker executado duas vezes para o mesmo `(prazo, tipo, dueKey)` posta
      **uma** notificação (deduplicação persistida).
- [ ] Sem permissão de notificação: worker não posta, não marca entregue e
      não entra em loop de retry.

**Contrato do cofre (D2)** — testes entram com o Marco 3, mas as assinaturas
da §3.1 já nascem com estes casos escritos como pendentes nomeados:

- [ ] Round-trip cifra/decifra; adulteração de 1 byte falha tipado;
      importação cancelada não deixa linha nem arquivo; temporário com 25h é
      limpo na abertura; falha de decifragem nunca apaga o `.enc`.

### 5.3 UI/acessibilidade mínimos (Compose, instrumentados)

- [ ] Fluxo crítico com TalkBack/semântica: criar prova → datar prazo → abrir
      cartão → fechar, sem beco sem saída; títulos anunciados como heading.
- [ ] Cartão com fonte do sistema a 200%: `Fechar` visível e alcançável,
      solicitado não aparece como deferido, compartilhar é só texto.
- [ ] Barra inferior ausente no cartão e nos formulários; presente nos destinos
      principais.
- [ ] Banner de alerta aparece com prazo vencido, some com `Entendi` na sessão
      e reaparece em nova abertura se continuar vencido.
- [ ] Alvos de toque ≥48dp nos controles dos fluxos acima (≥56dp no `Fechar`
      do cartão).

### 5.4 Textos e promessas (critério de aceite, não sugestão)

- [ ] Busca no código e em `strings.xml` não encontra: "alarme garantido",
      "leitura automática de edital", garantia de deferimento, botão
      "Compartilhar imagem/PDF" na v1.
- [ ] Ajuda/configurações contêm literalmente "lembrete aproximado neste
      aparelho" e o aviso de perda de dados da D8 nos três pontos
      (primeira abertura, configurações, primeiro documento — o terceiro
      entra no Marco 3).
- [ ] Política de privacidade lista as 4 permissões em linguagem simples;
      promessa pública é "sem internet, sem localização, sem acesso aos seus
      arquivos fora do seletor" (não "só duas permissões").

### 5.5 Portão para o Marco 3

O Marco 3 (cofre) só começa quando, cumulativamente:

1. Marcos 1 e 2 aceitos pelos critérios §1.7 e §4.2, com evidência.
2. Suíte §5.1 + §5.2 + §5.3 verde em build limpo.
3. Manifesto mesclado de release conferido pelo teste, não só a olho.
4. Schema `1.json` commitado sem diff pendente.
5. Nenhum item da lista de buscas proibidas (§1.7 item 5) presente no código.

---

## 6. Ordem de execução sugerida (commits pequenos, cada um compilando)

1. Catálogo de versões + DataStore; `AppContainer` + `Clock` (§1.4, §1.6).
2. Manifesto D7 + `data_extraction_rules`/`backup_rules` + `file_paths` (§1.5)
   e teste de manifesto (§5.2) — trava a C1 antes de qualquer função nova.
3. Quebra de `App.kt` por feature, movendo sem mudar comportamento (§1.1);
   remoção do `shareCardPdf` (D3) e externalização de strings por tela.
4. Schema D4: entidades/DAOs/conversores (§2), domínio novo (§2.4), testes
   JVM reescritos (§5.1); apagar `Entities.kt` e o modelo em millis.
5. `DateTimeField` único (§1.3) ligado aos formulários.
   → **Aceite do Marco 1 (§1.7).**
6. Repositórios de prova/prazo (§3.3) + CRUD completo + modelo de prazos.
7. `reminderTargets` + testes (§5.1); `ReminderReconciler`/`ReminderWorker`
   (§3.2) substituindo o agendador atual; testes de worker (§5.2).
8. Início com banner D6 (§3.5), deep link, desfazer exclusão.
   → **Aceite do Marco 2 (§4.2) e portão do Marco 3 (§5.5).**
