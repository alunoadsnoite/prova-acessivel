# Prova Acessível

Aplicativo Android **offline e de código aberto** para pessoas PcD e autistas que
prestam concursos públicos organizarem, em um só lugar, as provas, os prazos do
edital e os pedidos de atendimento especializado e tempo adicional — sem conta,
sem nuvem, sem anúncios e **sem permissão de internet**. Tudo o que você
registra fica somente no seu aparelho.

> **Estado do projeto:** versão de desenvolvimento, Marcos 1 a 5 do plano
> concluídos e aprovados em aparelho (provas, prazos, lembretes, cofre de documentos, plano do dia, onboarding e ajuda). O aplicativo ainda **não está na Play
> Store nem no F-Droid**; por enquanto, a instalação é manual, a partir do código
> ou de um APK de depuração (veja [Como compilar e testar](#como-compilar-e-testar)).

## Para quem é

- Pessoas com deficiência (PcD) que concorrem às vagas reservadas e precisam
  cumprir prazos de laudo, comprovação e recursos.
- Pessoas autistas que solicitam atendimento especializado, tempo adicional ou
  outras acomodações previstas no edital.
- Qualquer concurseiro que precise acompanhar vários editais ao mesmo tempo e
  queira os prazos organizados sem depender de conta, internet ou serviço externo.

Nenhum diagnóstico é exigido para usar o aplicativo. Nome, frase para a equipe e
acomodações são opcionais e escritos pela própria pessoa.

## O problema que ele resolve

Em um concurso, perder um prazo pode significar perder um direito: o laudo fora
do período de envio, o pedido de atendimento especializado fora da janela do
edital, o recurso contra o indeferimento fora do prazo. Essas datas ficam
espalhadas em editais longos, em linguagem jurídica, e mudam a cada concurso.

O Prova Acessível organiza esse trabalho em uma lista única e literal:

1. Você cadastra cada prova e copia do edital as datas que valem para você.
2. O aplicativo mostra o que está vencido, o que vence hoje e o que vem depois.
3. Lembretes locais avisam antes de cada prazo, mesmo sem internet.
4. No dia da prova, um cartão em tela cheia mostra, de forma clara, as
   acomodações **deferidas** para a equipe de aplicação.

## O que o aplicativo não faz

Para não criar expectativa errada, isto é dito de forma direta:

- **Não lê o edital por você.** Não há leitura automática de PDF nem de site da
  banca. Confira datas e exigências no edital oficial e registre no aplicativo.
- **Não envia documentos à banca.** Laudo, pedidos e recursos continuam sendo
  enviados pelos canais oficiais do concurso, por você.
- **Não garante deferimento.** Quem decide sobre atendimento especializado,
  tempo adicional e vagas reservadas é a banca, conforme o edital e a lei.
- **Não substitui o edital.** Em caso de diferença entre o que está no
  aplicativo e o edital, vale o edital.
- **Não tem conta nem sincronização.** Se o aparelho for perdido ou trocado sem
  uma exportação manual (recurso planejado para a v1.1), os dados se perdem.

## Funcionalidades atuais (Marcos 1 a 4)

### Provas

- Cadastro, edição, arquivamento e exclusão de provas, com órgão, cargo, banca,
  data e hora, local, sala, referência do edital, número de inscrição e a
  indicação de que concorre como PcD.
- Exclusão com opção de desfazer.
- Abertura segura: se houver dados de uma versão de teste antiga em formato
  incompatível, o aplicativo explica a situação em uma tela própria e só apaga
  qualquer coisa depois da sua confirmação explícita. Nada é apagado em silêncio.

### Prazos do edital

- Modelo inicial de 15 prazos típicos de um edital (inscrição, laudo, pedido de
  atendimento especializado, tempo adicional, resultados, recursos, prova e
  outros), que você aceita, ajusta ou ignora.
- Datas e horas preenchidas por você, com seletor de data/hora e digitação
  manual em `dd/mm/aaaa` e `HH:mm`. Prazo sem data é um estado válido, não erro.
- Status de cada prazo: **a fazer**, **feito**, **aguardando banca** ou
  **indeferido**, sempre com ícone e texto — nunca só por cor.
- Lista agrupada em: vencidos → hoje → próximos → sem data → concluídos.
- Aviso na tela inicial com os prazos vencidos e os de hoje, mesmo que a
  notificação esteja desligada ou negada.

### Lembretes locais

- Lembretes gerados no próprio aparelho (WorkManager), sem servidor: 7, 3 e 1
  dias antes às 9h, no dia do prazo e 2 horas antes quando há hora definida.
- O lembrete é **aproximado neste aparelho**: pode atrasar até cerca de 2 horas
  conforme a economia de bateria do Android. Ele não dispara para prazos já
  vencidos no momento do cadastro.
- Negar a permissão de notificação não quebra nenhum fluxo: os prazos continuam
  visíveis na tela inicial.
- Toque na notificação abre o aplicativo já na prova e nos prazos relacionados.

### Acomodações e cartão para a equipe

- Acomodações frequentes cadastradas no perfil e herdadas por cada prova.
- Em cada prova, separação clara entre acomodação **solicitada** e acomodação
  **deferida**. Uma acomodação solicitada nunca aparece como deferida.
- **Cartão de acomodações em tela cheia**, com texto ajustável e tela mantida
  acesa enquanto o cartão está aberto, para mostrar à equipe de aplicação.
- Compartilhamento do cartão **somente como texto**, apenas quando você toca em
  compartilhar e escolhe o aplicativo de destino.

### Plano do dia da prova

- Em cada prova, plano do dia com horário de sair, horário-alvo de chegada,
  trajeto, onde esperar, o que fazer durante a prova, plano B e depois.
- Checklist marcável com modelo inicial (antes de sair, trajeto, chegada,
  durante e depois), itens ativáveis/desativáveis, itens novos e progresso.
- Compartilhar o plano em texto, só quando você toca em compartilhar.
- Sem mapa e sem localização: endereço e rota são os que você registrar.
  Confira no edital o que é permitido levar.

### Cofre de documentos

- Importe cópias de laudo, identidade, CIPTEA, comprovante de inscrição,
  pedido de atendimento, deferimento/indeferimento e cartão de local de
  prova pelo seletor de arquivos do Android — PDF, JPEG ou PNG, até 25 MB.
- Cada cópia é cifrada no aparelho com AES-256-GCM e chave guardada no
  Android Keystore. Os metadados (nome, categoria, prova vinculada, datas)
  ficam no banco local; nenhum documento sai do aparelho sem você tocar em
  compartilhar e escolher o destino.
- Abrir imagem mostra a cópia na memória, sem arquivo temporário. Abrir PDF
  usa o visualizador nativo do Android sobre uma cópia temporária apagada ao
  fechar. Compartilhar gera cópia temporária que expira em 24 horas.
- Sem miniaturas e sem biometria nesta versão. A cópia no celular não
  substitui o documento original exigido pela banca, e o aplicativo não envia
  o laudo para ninguém.

### Perfil

- Nome que aparece no cartão, frase para a equipe de aplicação, acomodações
  frequentes e liga/desliga dos lembretes.

## O que ainda falta

O plano completo está em [ESCOPO.md](ESCOPO.md),
[REVISAO-ARQUITETURA.md](REVISAO-ARQUITETURA.md) e
[PLANO-MARCOS-1-2.md](PLANO-MARCOS-1-2.md). Resumo:

- **Marco 5 — Endurecimento e F-Droid:** revisão de segurança e acessibilidade,
  ícone e capturas finais, metadados completos e submissão ao F-Droid.
- **Também previstos para o MVP:** primeira abertura guiada, ajuda/glossário em
  linguagem simples e apagar todos os dados dentro do aplicativo.
- **v1.1 (decidido, fora da v1):** biometria para abrir o cofre e backup manual
  criptografado para trocar de aparelho sem perder os dados.

## Privacidade e permissões

Detalhes em [PRIVACY.md](PRIVACY.md). Resumo:

- **Sem conta, sem login, sem nuvem, sem analytics, sem anúncios e sem
  rastreadores.** Ninguém sabe que você usa o aplicativo.
- **Sem permissão de internet.** O aplicativo funciona em modo avião e não tem
  como enviar dados para fora do aparelho.
- Provas, prazos, acomodações e perfil ficam em um banco de dados local
  (Room/SQLite) e em preferências locais (DataStore).
- O backup automático do Android está **desligado** para este aplicativo
  (`allowBackup="false"`), para os dados não irem para a nuvem da conta Google.
  Consequência direta: trocar ou perder o celular sem exportação manual apaga
  os dados.
- Compartilhar o cartão (somente texto) só acontece quando você toca em
  compartilhar e escolhe o destino. Confira o destinatário antes de enviar.

As únicas permissões declaradas são estas quatro:

| Permissão | Para quê |
| --- | --- |
| `POST_NOTIFICATIONS` | Mostrar os lembretes de prazo. Opcional: é pedida só ao ativar os lembretes e pode ser negada. |
| `VIBRATE` | Vibrar junto com a notificação do lembrete. |
| `WAKE_LOCK` | Acordar o aparelho por instantes para entregar o lembrete no horário aproximado. |
| `RECEIVE_BOOT_COMPLETED` | Reagendar os lembretes depois que o aparelho é reiniciado. |

Sem internet, sem localização e sem acesso a arquivos fora do seletor do
Android. As permissões de rede e de serviço em primeiro plano que a biblioteca
de lembretes declararia são removidas de propósito no manifesto.

## Acessibilidade

Acessibilidade é requisito do projeto, não recurso extra:

- Compatível com **TalkBack**: rótulos em todos os controles, títulos como
  cabeçalhos e ordem de leitura lógica.
- **Alvos de toque de 48dp ou mais** nos botões e itens acionáveis.
- **Contraste WCAG AA** nos temas claro e escuro.
- **Status nunca só por cor:** cada estado tem ícone e texto.
- Texto grande respeitado: o layout acompanha o tamanho de fonte do sistema e
  o cartão de acomodações tem ajuste próprio de tamanho.
- **Linguagem direta e literal**, sem infantilizar e sem prometer o que o
  aplicativo não faz. Interface em português brasileiro, inglês, espanhol e francês
  (seletor em Perfil e acomodações; padrão segue o aparelho), com textos
  externalizados em `strings.xml` para tradução futura.
- Sem animações obrigatórias, sem contagem regressiva piscando e sem punição
  por atraso: prazo vencido é informação, não bronca.

## Tecnologia

- Kotlin e Jetpack Compose (Material 3), aplicativo Android nativo.
- Room para o banco local, com schema versionado e exportado em `app/schemas/`.
- DataStore para preferências; WorkManager para os lembretes locais.
- Sem Firebase, sem Google Play Services, sem SDK proprietário e sem biblioteca
  de injeção de dependências (montagem manual em `AppContainer`).
- Pacote: `io.github.alunoadsnoite.provaacessivel` · Android 8.0 (API 26) ou
  superior · alvo API 35.

## Estrutura do projeto

```text
prova-acessivel/
├── app/
│   ├── schemas/                  # schema do Room exportado e versionado
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/io/github/alunoadsnoite/provaacessivel/
│       │   │   ├── MainActivity.kt
│       │   │   ├── AppContainer.kt        # montagem manual das dependências
│       │   │   ├── data/                  # Room (entidades/DAOs), preferências, repositórios
│       │   │   ├── domain/                # regras de prazo, lembrete e modelos
│       │   │   ├── notifications/         # agendamento e entrega dos lembretes
│       │   │   └── ui/                    # telas Compose por funcionalidade
│       │   └── res/                       # strings pt-BR, temas, ícone, file_paths
│       ├── test/                          # testes unitários (JVM)
│       └── androidTest/                   # testes instrumentados e de interface
├── fastlane/metadata/android/pt-BR/       # textos para o F-Droid
├── ESCOPO.md                              # escopo detalhado do MVP
├── REVISAO-ARQUITETURA.md                 # decisões de arquitetura (D1–D9)
├── PLANO-MARCOS-1-2.md                    # plano executável dos Marcos 1 e 2
├── PRIVACY.md                             # política de privacidade
├── CHANGELOG.md
└── LICENSE                                # GPL-3.0-or-later
```

## Como compilar e testar

Requisitos: **JDK 17** e **Android SDK** (platform 35, build-tools 35), com o
caminho do SDK em `local.properties` ou na variável `ANDROID_HOME`.

```bash
# testes unitários e APK de depuração
./gradlew testDebugUnitTest assembleDebug

# testes instrumentados (precisa de aparelho ou emulador conectado)
./gradlew connectedDebugAndroidTest
```

O APK de depuração sai em `app/build/outputs/apk/debug/app-debug.apk`. Para
testar no aparelho, ative a depuração USB ou copie o APK e instale manualmente
permitindo a instalação. Como o aplicativo ainda não está em nenhuma loja, o
Android pode pedir essa confirmação — é esperado.

Roteiro rápido de teste manual:

1. Cadastre uma prova marcando que concorre como PcD e aceite o modelo de prazos.
2. Coloque a data de um prazo para amanhã e ative os lembretes no perfil.
3. Marque uma acomodação como deferida e abra o cartão de acomodações.
4. Confira se uma acomodação apenas solicitada **não** aparece como deferida.

## Contribuindo

Relatos de problema, sugestões de texto em linguagem simples e testes com
TalkBack e fonte grande são muito bem-vindos. Ao contribuir, mantenha as regras
do projeto: nada de permissão de internet, conta, analytics ou SDK proprietário;
textos da interface em `strings.xml`; e nenhuma promessa de leitura automática
de edital ou de deferimento.

## Licença

Software livre sob a licença **GPL-3.0-or-later** — veja [LICENSE](LICENSE).
Você pode usar, estudar, modificar e redistribuir o aplicativo nos termos dessa
licença.
