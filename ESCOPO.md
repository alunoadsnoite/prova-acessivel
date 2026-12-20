# Prova Acessível — Escopo do MVP

**Status:** proposta para aprovação de Valdenor antes de qualquer código  
**Plataforma:** Android nativo, offline, software livre  
**Distribuição pretendida:** GitHub + F-Droid  
**Data da proposta:** 20/12/2026

## 1. Ideia em uma frase

Um aplicativo Android offline para concurseiros PcD e autistas não perderem prazos nem direitos: organizar cada prova/edital, o laudo e os pedidos de atendimento especializado e tempo adicional, guardar os documentos no próprio aparelho, preparar o plano do dia da prova e mostrar um cartão de acomodações claro para a equipe de aplicação.

## 2. Problema que resolve

Quem concorre como PcD/autista costuma enfrentar uma segunda prova antes da prova:

- prazos diferentes para inscrição, envio de laudo, pedido de atendimento especializado, tempo adicional, isenção e recursos;
- exigências que mudam por banca e edital (formato do laudo, validade, CID, assinatura, janela de envio);
- documentos espalhados em e-mail, nuvem, galeria e papel;
- risco de descobrir tarde que o pedido foi indeferido ou que falta um documento;
- sobrecarga no dia da prova: deslocamento, espera, ruído, luz, fila, comunicação com fiscal e itens permitidos/proibidos.

O Prova Acessível **não lê edital automaticamente e não promete interpretar regras**. Ele transforma o que a pessoa conferiu no edital em prazos, checklists e lembretes locais — sem conta, sem nuvem e sem enviar documento para servidor nenhum.

## 3. Público principal

- Concurseiros PcD e autistas adultos.
- Pessoas com ansiedade, TDAH ou outras condições que também precisam de atendimento especializado, quando aplicável ao edital.
- Familiares/acompanhantes que ajudam na organização, usando o aparelho da própria pessoa candidata.

O app deve falar em linguagem simples, direta e literal, sem infantilizar e sem presumir diagnóstico. Campos de condição/laudo são opcionais e escritos pela pessoa.

## 4. Nome e pacote sugeridos

- **Nome do app:** Prova Acessível
- **Nome curto/launcher:** Prova Acessível
- **Pacote Android sugerido:** `io.github.alunoadsnoite.provaacessivel`
- **Repositório sugerido:** `alunoadsnoite/prova-acessivel`
- **Licença sugerida:** GPL-3.0-or-later, alinhada a app livre comunitário e sem dependências proprietárias.

Alternativas de nome, se quiser diferenciar mais: **Prova sem Barreira**, **Meu Edital PcD** e **Rota da Prova**. A recomendação é manter **Prova Acessível**: é descritivo, pesquisável e não limita o público a um diagnóstico.

> Decisão para aprovação: nome, pacote e licença acima.

## 5. Princípios do MVP

1. **Offline de verdade:** funciona em modo avião; manifesto sem permissão `INTERNET`.
2. **Sem conta e sem nuvem:** nenhum cadastro, login, analytics, anúncio ou rastreador.
3. **A pessoa manda nos dados:** importar, exportar, compartilhar e apagar são ações explícitas.
4. **Manual e transparente:** datas e exigências vêm do edital conferido pela pessoa; o app só organiza e lembra.
5. **Previsível e calmo:** navegação estável, poucas decisões por tela, salvamento automático, desfazer quando possível e nenhum streak/gamificação.
6. **Acessibilidade desde a primeira tela:** não é tema posterior; é critério de aceite.
7. **Pequeno para terminar:** uma prova bem organizada vale mais que dez funções pela metade.

## 6. Fluxo completo e telas do MVP

### 6.1 Primeira abertura (preparo guiado, pulável)

Objetivo: deixar o essencial pronto num dia calmo, em menos de 3 minutos.

1. **Boas-vindas** — o que o app faz, o que ele não faz (não lê edital, não envia documentos) e aviso de privacidade em linguagem simples.
2. **Como quer ser chamado(a)** — nome opcional para o cartão; pode ficar vazio.
3. **Acomodações que costuma pedir** — seleção editável (ex.: tempo adicional, sala com menos estímulos, fonte ampliada, ledor, transcritor, mobiliário acessível, acompanhante quando previsto, pausas quando previstas, local de fácil acesso). Texto livre para outras.
4. **Lembretes** — explicar e pedir permissão de notificação somente se a pessoa ativar; funciona sem notificação.
5. **Criar primeira prova** ou **explorar vazio** — sem bloquear o uso.

Botões: `Continuar`, `Pular por agora`, `Voltar`. Nada de conta.

### 6.2 Início

- Próximo prazo em destaque, com prova, data/hora e quantos dias faltam.
- Lista curta: **Hoje / próximos 7 dias**.
- Provas ativas em cartões grandes.
- Atalhos: `Nova prova`, `Documentos`, `Cartão de acomodações`.
- Estado vazio acolhedor, com um único próximo passo claro.

Status sempre com ícone **e texto** (nunca só cor): `A fazer`, `Feito`, `Aguardando banca`, `Indeferido — ver recurso`, `Vencido`.

### 6.3 Minhas provas

- Lista de provas ativas e arquivadas.
- Busca simples por órgão, cargo ou banca.
- Ordenação por próximo prazo.
- Arquivar/restaurar sem apagar documentos vinculados sem confirmação explícita.

### 6.4 Nova prova (assistente curto)

Campos mínimos:

- Órgão/concurso e cargo.
- Banca organizadora (opcional).
- Data provável da prova (opcional, pode mudar).
- Cidade/local, quando souber.
- Link ou referência do edital **colado manualmente** (apenas texto guardado; o app não baixa nem interpreta).
- Concorre como PcD? `Sim / Não / Prefiro não informar` — usado só para sugerir itens do checklist.
- Acomodações pretendidas, herdadas do perfil e editáveis nesta prova.

Ao salvar, o app oferece o **modelo de prazos** para a pessoa ligar/desligar itens e preencher as datas do edital.

### 6.5 Detalhe da prova

Abas ou seções em uma página rolável, nesta ordem:

1. **Resumo:** cargo, banca, data da prova, próximo prazo e progresso do checklist.
2. **Prazos:** checklist configurável (seção 7).
3. **Documentos desta prova:** atalhos para o cofre filtrado.
4. **Dia da prova:** plano e itens para levar.
5. **Cartão:** prévia do cartão de acomodações desta prova.
6. **Notas:** texto livre local (ex.: número de inscrição, sala, observações do edital). Avisar para não guardar senha.

Ações: editar, arquivar, exportar resumo, apagar prova (com confirmação e explicação do que será apagado).

### 6.6 Prazos e checklist

- Lista cronológica, agrupada em `Vencidos`, `Hoje`, `Próximos`, `Concluídos`.
- Cada item: título, data/hora limite, status, nota, documento vinculado opcional e lembrete.
- Adicionar item próprio, duplicar, editar e excluir com desfazer.
- Marcar como feito registra data/hora da conclusão.
- Item vencido não some nem pune: continua visível com próximo passo sugerido em texto neutro (ex.: “Confira se cabe recurso no edital”).

### 6.7 Cofre de documentos

- Grade/lista por categoria: `Laudo`, `Documento de identidade`, `CIPTEA/carteira`, `Comprovante de inscrição`, `Pedido de atendimento`, `Deferimento/indeferimento`, `Cartão de local de prova`, `Outro`.
- Importar imagem/PDF pelo seletor de arquivos do Android (Storage Access Framework).
- Para cada documento: nome editável, categoria, prova vinculada opcional, data de emissão/validade opcional, nota e data de importação.
- Visualizar dentro do app quando possível; compartilhar somente por ação explícita, com aviso de que o arquivo sairá do cofre.
- Excluir pede confirmação; apagar o app apaga o cofre local.
- Aviso permanente e discreto: “Cópia no celular não substitui o documento original exigido pela banca.”

### 6.8 Plano do dia da prova

Checklist editável, com modelo inicial:

- **Antes de sair:** documento original, cartão de local, caneta permitida, água/lanche conforme edital, remédio de uso contínuo, fone/abafador **se permitido**, carregador, dinheiro/cartão do transporte.
- **Trajeto:** endereço colado manualmente, meio de transporte, horário de sair, horário-alvo de chegada, rota alternativa.
- **Chegada:** onde esperar, ponto mais calmo, banheiro, com quem falar se algo der errado.
- **Durante:** acomodações deferidas, como pedir ajuda ao fiscal, plano para pausa/saída se prevista, o que fazer se o ruído/luz incomodar.
- **Plano B:** contato de emergência opcional, transporte alternativo, frase pronta para pedir ajuda.
- **Depois:** registrar como foi, guardar cartão de respostas/folha quando permitido, anotar prazo de recurso.

Cada item pode ser ligado/desligado e reordenado de forma simples; sem mapa embutido e sem localização.

### 6.9 Cartão de acomodações para o fiscal

Tela cheia, alto contraste, texto grande e rolável:

- Título: **Pedido de atendimento — prova acessível**.
- Nome da pessoa (opcional), concurso/cargo e sala/local se preenchidos.
- Lista objetiva das acomodações **pedidas/deferidas**, marcando a diferença entre `solicitado` e `deferido` para não prometer direito ainda não confirmado.
- Frase curta e educada editável, por exemplo: “Olá, eu solicitei atendimento especializado neste concurso. Pode me orientar sobre a sala e as acomodações deferidas, por favor?”
- Botões grandes: `Aumentar texto`, `Editar`, `Compartilhar imagem/PDF` (manual), `Fechar`.
- Enquanto aberto: manter tela acesa; brilho reforçado apenas se a pessoa ativar.
- Sem QR code no MVP e sem expor diagnóstico por padrão. Campo de condição/laudo só aparece se a pessoa escrever e ativar explicitamente.

### 6.10 Perfil e acomodações padrão

- Nome opcional.
- Acomodações frequentes e frase padrão do cartão.
- Contato de emergência opcional, guardado só no aparelho.
- Preferências: tamanho do texto, contraste, reduzir movimento, vibração, lembretes.

### 6.11 Configurações, privacidade e dados

- Lembretes ligados/desligados e antecedência padrão.
- Bloqueio do app por PIN/biometria **se aprovado para a v1** (ver decisões).
- Exportar backup manual criptografado por senha **se aprovado para a v1**; caso contrário, exportar apenas resumo/cartão.
- Apagar todos os dados, com confirmação em duas etapas.
- Sobre: versão, licença, código-fonte, política de privacidade local e agradecimentos.

### 6.12 Ajuda e limites do app

- “Como usar com o edital” em 4 passos.
- “O que o app não faz”: não lê edital, não envia laudo, não garante deferimento, não substitui orientação da banca/órgão.
- Glossário curto: atendimento especializado, tempo adicional, laudo, deferido/indeferido, recurso.

## 7. Checklist de prazos configurável por edital

O modelo inicial sugere itens, mas **todas as datas nascem vazias** e são preenchidas pela pessoa a partir do edital. Nenhum prazo é calculado como verdade jurídica.

Itens sugeridos:

1. Ler o edital e marcar exigências PcD/atendimento.
2. Fazer inscrição.
3. Pedir isenção da taxa, se for o caso.
4. Pagar a taxa / confirmar inscrição.
5. Enviar laudo médico e documentos PcD.
6. Solicitar atendimento especializado.
7. Solicitar tempo adicional.
8. Conferir deferimento/indeferimento do atendimento.
9. Recurso contra indeferimento, se previsto.
10. Conferir local de prova e acessibilidade do prédio.
11. Imprimir/separar cartão de local e documento original.
12. Dia da prova.
13. Conferir gabarito preliminar.
14. Recurso contra gabarito/questões, se previsto.
15. Conferir resultado e próximas etapas.

Cada item permite:

- ativar/desativar;
- data e hora limite;
- antecedência do lembrete: no dia, 1 dia, 3 dias, 7 dias ou personalizada simples;
- status e nota;
- vincular documento do cofre;
- registrar “fonte conferida” em texto livre (ex.: “Edital, item 6.2 — conferido em 20/12”).

Lembretes são locais (WorkManager/AlarmManager conforme a precisão necessária), sem servidor. Se a permissão de notificação for negada, o prazo continua visível no início do app.

## 8. Modelo de dados local

Banco local Room/SQLite, somente no aparelho. Sem sincronização.

### Entidades principais

- **Profile**
  - `id`, `displayName?`, `defaultCardPhrase`, `emergencyContactName?`, `emergencyContactPhone?`, `createdAt`, `updatedAt`.

- **Accommodation**
  - `id`, `label`, `description?`, `isDefault`, `sortOrder`, `isCustom`.
  - Relação com prova guardando `requested` e `approved` separadamente.

- **Exam** (prova/concurso)
  - `id`, `title`, `organization?`, `role?`, `board?`, `examDateTime?`, `city?`, `venue?`, `room?`, `editalReference?`, `registrationNumber?`, `competesAsPcd` (`yes/no/unspecified`), `notes?`, `archivedAt?`, `createdAt`, `updatedAt`.

- **DeadlineItem**
  - `id`, `examId`, `templateKey?`, `title`, `dueAt?`, `status` (`todo/done/waiting/rejected/expired` derivado quando aplicável), `completedAt?`, `reminderOffsetsMinutes[]`, `sourceNote?`, `notes?`, `documentId?`, `sortOrder`.

- **DocumentItem**
  - `id`, `examId?`, `category`, `displayName`, `mimeType`, `encryptedFileName`, `sizeBytes`, `issuedAt?`, `expiresAt?`, `notes?`, `importedAt`, `sha256?` para integridade local.

- **ExamDayPlan**
  - `id`, `examId`, `departureAt?`, `arrivalTargetAt?`, `transportNotes?`, `venueNotes?`, `sensoryPlan?`, `planB?`, `afterExamNotes?`.

- **DayChecklistItem**
  - `id`, `examId`, `section` (`before/travel/arrival/during/after`), `label`, `enabled`, `done`, `sortOrder`, `notes?`.

- **Settings**
  - tema/contraste, escala de texto, reduzir movimento, vibração, lembretes, antecedência padrão, bloqueio do app.

### Arquivos do cofre

- Ao importar, copiar o arquivo para armazenamento privado do app e **criptografar a cópia** com AES-GCM, chave protegida pelo Android Keystore.
- Não guardar caminho original nem depender da galeria/downloads.
- Miniaturas, se existirem, também ficam privadas e podem ser desativadas.
- Compartilhar/exportar gera arquivo temporário somente após confirmação e o remove depois do uso quando possível.
- `android:allowBackup="false"` no MVP para documento sensível não ir para backup automático; a contrapartida é avisar que trocar/perder o celular sem exportação manual perde os dados.

> Decisão para aprovação: backup manual criptografado já na v1 ou fica para v1.1. Recomendação: se entrar, que seja simples e testado; se atrasar o MVP, deixar para v1.1 sem prometer nuvem.

## 9. Acessibilidade — requisitos, não enfeite

- **TalkBack:** rótulos e descrições em todos os controles, ordem de foco lógica, títulos de seção anunciados, status lido em texto, nenhuma informação só em imagem.
- **Alvos de toque:** mínimo de **48dp**; ações principais preferencialmente 56dp ou mais, com espaçamento para evitar toque acidental.
- **Contraste:** texto normal e controles em conformidade WCAG AA (mínimo 4,5:1; texto grande 3:1), temas claro/escuro conferidos.
- **Texto maior:** respeitar escala do sistema e oferecer ajuste interno; layout testado com fonte grande sem cortar botão nem esconder ação.
- **Não depender de cor:** prazo vencido, feito e aguardando têm ícone, texto e posição claros.
- **Movimento:** respeitar “reduzir movimento”; sem animações decorativas, piscadas ou rolagem automática.
- **Linguagem:** frases curtas, verbos claros, sem jargão desnecessário; erros dizem o que aconteceu e como corrigir.
- **Previsibilidade:** salvar automaticamente, confirmar exclusões, oferecer desfazer, não mudar a tela sozinho ao chegar lembrete.
- **Entrada de dados:** teclado adequado por campo, datas com seletor acessível e opção de digitar, máscaras que não atrapalhem leitor de tela.
- **Cartão do fiscal:** texto grande, alto contraste, rolagem simples e botão de fechar sempre alcançável.

Critério prático: uma pessoa usando TalkBack e outra usando fonte a 200% conseguem criar prova, marcar prazo, importar documento e abrir o cartão sem ajuda e sem beco sem saída.

## 10. Privacidade e segurança

- Sem conta, login, nuvem, analytics, anúncios, SDK de rastreamento ou Firebase.
- Manifesto **sem `INTERNET`**; permissões previstas apenas:
  - notificações, opcional e pedida em contexto;
  - vibração, opcional para lembrete;
  - biometria somente se o bloqueio do app entrar na v1.
- Documentos importados ficam criptografados no armazenamento privado.
- Nenhum diagnóstico é exigido; nome, contato e notas são opcionais.
- Exportação/compartilhamento sempre manual, com aviso do destino escolhido pela pessoa.
- Apagar dados remove banco, arquivos do cofre, lembretes e preferências.
- Política de privacidade curta dentro do app e no repositório, em português simples.
- O app não orienta a fraudar laudo, não preenche pedido pela pessoa e não garante deferimento.

## 11. Tecnologia sugerida

- Kotlin + Jetpack Compose, seguindo o padrão dos apps TEA do Valdenor.
- Room para dados locais; DataStore para preferências.
- WorkManager para lembretes locais; notificações apenas com consentimento.
- Storage Access Framework para importar documentos sem pedir acesso amplo a arquivos.
- Android Keystore + AES-GCM para cópias do cofre.
- Sem Google Play Services e sem dependência proprietária.
- Testes unitários para prazos/status/criptografia de arquivo e testes de interface para fluxos críticos.
- `minSdk` e `targetSdk` definidos na criação do projeto conforme os outros apps e exigências atuais do F-Droid, sem travar a decisão neste escopo.

## 12. Fora da v1

Para proteger prazo, privacidade e manutenção, ficam fora do MVP:

- leitura automática de edital, PDF ou site de banca;
- cadastro de editais “oficiais” mantido por servidor ou comunidade;
- sincronização em nuvem, conta, login social ou compartilhamento entre aparelhos;
- envio de laudo/pedido para banca pelo app;
- interpretação jurídica, cálculo automático de direito ou promessa de deferimento;
- banco de questões, simulados ou integração paga com INSS/TI Aprova Web;
- mapas, GPS, localização em tempo real ou cálculo de rota;
- OCR de documentos, preenchimento automático de formulário e assinatura digital;
- chat, comentários, rede social, ranking ou gamificação;
- iOS e versão web;
- widget de tela inicial e atalho na tela de bloqueio, salvo se sobrar tempo depois do núcleo testado;
- tradução completa para outros idiomas na primeira entrega, além de preparar strings para tradução futura.

## 13. Esforço estimado

Estimativa para uma pessoa desenvolvedora reaproveitando padrões dos apps TEA, sem contar espera de revisão do F-Droid:

| Bloco | Esforço |
|---|---:|
| Projeto, tema acessível, navegação e perfil | 6–10 h |
| Provas + checklist de prazos + lembretes locais | 12–18 h |
| Cofre de documentos criptografado | 10–16 h |
| Plano do dia + cartão do fiscal | 6–10 h |
| Configurações, apagar dados, ajuda e textos | 4–6 h |
| Testes, TalkBack, fonte grande, correções | 8–12 h |
| Ícone, capturas, metadados e release F-Droid | 4–6 h |
| **Total do MVP** | **50–78 h** |

Em ritmo de fins de semana, algo como **3 a 5 fins de semana** de trabalho focado. O cofre criptografado e os lembretes são os pontos com maior risco de estourar; se precisar enxugar, a ordem de corte é: backup manual, biometria e compartilhamento em imagem/PDF do cartão — nunca acessibilidade, offline ou prazos.

## 14. Critérios de pronto do MVP

O MVP está pronto para publicar quando:

1. Criar, editar, arquivar e apagar uma prova funciona sem internet.
2. O modelo de prazos pode ser ligado/desligado, datado, marcado e lembrado localmente.
3. Importar, abrir, vincular e apagar documento do cofre funciona para PDF e imagem comuns.
4. Plano do dia e cartão do fiscal podem ser editados e abertos rapidamente.
5. Fechar e reabrir o app não perde dados; reiniciar o aparelho não apaga lembretes futuros.
6. Negar notificação não quebra nenhum fluxo.
7. TalkBack, fonte grande, temas claro/escuro e alvos de 48dp foram testados nos fluxos principais.
8. Não há permissão `INTERNET`, conta, analytics ou dependência proprietária.
9. Apagar todos os dados realmente remove banco, cofre e lembretes.
10. Textos revisados para não prometer leitura de edital, deferimento ou orientação jurídica.
11. Testes automatizados essenciais passam e há pelo menos uma instalação limpa testada em aparelho/emulador.
12. README, licença, política de privacidade, ícone, capturas e metadados estão prontos.

## 15. Critérios para GitHub/F-Droid

- Repositório público com código-fonte completo e instruções de build.
- Licença livre clara na raiz e nos metadados.
- Build reproduzível a partir de tag de release, com `versionCode`/`versionName` coerentes.
- Sem binários opacos, sem Firebase, sem Google Play Services e sem rastreadores.
- Metadados Fastlane em português brasileiro: nome, descrição curta, descrição completa, capturas, ícone e changelog.
- Descrição honesta: offline, manual, sem leitura automática de edital e sem envio de documentos.
- Política de privacidade no repositório e dentro do app.
- Solicitar inclusão na categoria de acessibilidade quando aplicável ao catálogo, sem prometer aprovação ou prazo de revisão.
- Release inicial pequena e estável; correções rápidas para prazo/lembrete/documento têm prioridade sobre função nova.

## 16. Riscos e cuidados

- **Informação de edital desatualizada:** mitigar com datas manuais, campo de fonte conferida e avisos claros.
- **Documento sensível no celular:** criptografia, backup automático desligado, compartilhamento explícito e opção de apagar tudo.
- **Lembrete que não toca:** testar permissão, economia de bateria e reinicialização; manter próximo prazo visível no app.
- **Escopo crescer:** qualquer ideia nova entra na lista “depois da v1”, salvo correção de acessibilidade/segurança.
- **Fragmentação do portfólio:** reaproveitar tema, componentes e lições dos apps TEA; manter o app pequeno e com manutenção leve.
- **Expectativa jurídica:** o app organiza; quem decide atendimento/tempo adicional é a banca conforme o edital e a legislação aplicável.

## 17. Decisões para Valdenor aprovar

1. Nome **Prova Acessível**, pacote `io.github.alunoadsnoite.provaacessivel` e licença GPL-3.0-or-later.
2. Bloqueio por PIN/biometria já na v1 ou v1.1. **Recomendação:** v1.1, se atrasar o núcleo; cofre já nasce criptografado e privado.
3. Backup manual criptografado por senha já na v1 ou v1.1. **Recomendação:** v1.1, com aviso claro de perda ao trocar de aparelho.
4. Cartão do fiscal apenas em tela na v1, com compartilhar texto/imagem se couber. **Recomendação:** tela primeiro; PDF depois.
5. Começar só em pt-BR, com strings preparadas para tradução. **Recomendação:** sim.

## 18. Próximo passo após aprovação

Com o escopo aprovado, criar o repositório e o esqueleto Android acessível nesta ordem:

1. tema, navegação, perfil e primeira abertura;
2. provas e prazos com lembretes;
3. cofre criptografado;
4. plano do dia e cartão;
5. testes de acessibilidade e pacote de release para GitHub/F-Droid.

Nenhum repo ou código foi criado nesta etapa.


---

# Parte II — Especificação detalhada do MVP

Esta parte transforma o escopo em especificação implementável. Os textos entre aspas são textos literais sugeridos para a interface em pt-BR, sujeitos apenas a revisão ortográfica final.

## 19. Mapa de navegação

Navegação inferior com quatro destinos fixos, sempre na mesma ordem:

1. **Início**
2. **Provas**
3. **Documentos**
4. **Cartão**

Acesso secundário pelo topo ou menu: **Perfil e acomodações**, **Configurações**, **Ajuda e limites do app**, **Sobre e privacidade**.

Regras de navegação:

- Voltar do Android retorna à tela anterior sem perder texto digitado.
- Formulários salvam rascunho automaticamente ao sair da tela, exceto documento ainda não importado.
- Nenhuma tela exige conta, internet ou permissão para ser aberta.
- Ações destrutivas nunca ficam ao lado de ações principais sem separação visual e confirmação.
- O cartão do fiscal abre em tela cheia e sai apenas por botão `Fechar` ou gesto/botão voltar.

## 20. Telas, campos, ações e estados

### 20.1 Primeira abertura — boas-vindas

**Objetivo:** explicar o app em menos de um minuto.

Conteúdo literal sugerido:

> **Prova Acessível**  
> Organize prazos, laudo, atendimento especializado e o dia da prova em um só lugar.  
>   
> O app funciona sem internet e não envia seus documentos para nenhum servidor.  
> Ele não lê o edital por você: confira as datas e exigências no edital e registre aqui para não perder nenhum prazo.

Ações:

- `Começar` — primária, largura total.
- `Pular preparo` — secundária; vai ao Início vazio.

Estado de erro: nenhum; tela puramente informativa.

### 20.2 Primeira abertura — nome e acomodações frequentes

Campos:

| Campo | Tipo | Obrigatório | Regra |
|---|---|---:|---|
| Como quer aparecer no cartão? | texto curto | Não | Máx. 80 caracteres; pode ficar vazio |
| Acomodações que costuma pedir | seleção múltipla + texto livre | Não | Itens editáveis; nenhum diagnóstico é pedido |
| Outra acomodação | texto | Não | Adiciona item personalizado |
| Frase para a equipe da prova | texto multilinha | Não | Vem preenchida com o texto padrão da seção 23 |

Acomodações iniciais sugeridas, todas desmarcadas:

- Tempo adicional
- Atendimento especializado
- Sala com menos pessoas/ruído, quando prevista
- Local de fácil acesso
- Fonte ampliada
- Ledor
- Transcritor
- Mobiliário acessível
- Pausas, quando previstas
- Acompanhante, quando previsto
- Outra

Ações: `Salvar e continuar`, `Pular`, `Voltar`.

Estado vazio: se nada for marcado, mostrar: “Tudo bem. Você pode escolher depois em Perfil e acomodações.” Não bloquear.

### 20.3 Primeira abertura — lembretes

Texto literal:

> **Quer receber lembretes neste aparelho?**  
> Os lembretes são locais e funcionam sem internet. Você pode desligar quando quiser. Sem lembrete, os prazos continuam aparecendo na tela inicial.

Ações:

- `Ativar lembretes` — só então pedir `POST_NOTIFICATIONS` no Android 13+.
- `Agora não` — não pede permissão e não insiste na próxima abertura.

Se a permissão for negada: “Lembretes desligados. Você pode ativar depois nas configurações do app ou do Android.” Botão `Continuar`.

### 20.4 Início

Seções, nesta ordem:

1. Saudação curta opcional com nome: “Olá, [nome]” ou apenas “Início”.
2. **Próximo prazo**: título do item, prova, data/hora, contagem (“hoje”, “amanhã”, “em 5 dias”, “venceu ontem”) e botão `Ver prazo`.
3. **Próximos 7 dias**: até cinco itens, ordenados por data; `Ver todos` leva a Provas.
4. **Minhas provas ativas**: cartões com órgão/cargo, próximo prazo e progresso textual, ex.: “4 de 11 itens feitos”.
5. Atalhos grandes: `Nova prova`, `Adicionar documento`, `Abrir cartão`.

Estado vazio literal:

> **Nenhuma prova cadastrada ainda**  
> Cadastre sua primeira prova e registre os prazos do edital. O app lembra você neste aparelho, sem internet.  
> [Cadastrar primeira prova]

Estado sem prazo próximo, mas com prova:

> **Nenhum prazo nos próximos 7 dias**  
> Suas provas continuam guardadas. Confira o edital se alguma data mudou.

Estado com prazo vencido: cartão no topo com ícone de alerta e texto “Prazo vencido”, nunca apenas fundo vermelho.

### 20.5 Lista de provas

Campos de busca/filtro:

- Busca por órgão, cargo ou banca.
- Filtro segmentado: `Ativas`, `Arquivadas`, `Todas`.

Cada cartão mostra:

- órgão/concurso;
- cargo;
- banca, se houver;
- data da prova ou “Data da prova não informada”;
- próximo prazo ou “Sem próximo prazo”;
- progresso do checklist em texto.

Ações por cartão: abrir, editar, arquivar/restaurar, apagar. Apagar fica em menu secundário e exige confirmação.

Estados vazios:

- Sem nenhuma prova: mesmo texto do Início vazio.
- Busca sem resultado: “Nenhuma prova encontrada para ‘[termo]’. Confira a escrita ou limpe a busca.” Botão `Limpar busca`.
- Arquivadas vazias: “Nenhuma prova arquivada.”

### 20.6 Nova prova / editar prova

Campos:

| Campo | Tipo | Obrigatório | Validação/observação |
|---|---|---:|---|
| Órgão ou concurso | texto | Sim | 2–100 caracteres |
| Cargo | texto | Sim | 2–100 caracteres |
| Banca organizadora | texto | Não | Livre, sem lista fechada |
| Data e hora da prova | data/hora | Não | Pode ser alterada; avisar se estiver no passado, sem bloquear |
| Cidade | texto | Não | Livre |
| Local da prova | texto | Não | Preencher quando a banca divulgar |
| Sala/bloco | texto | Não | Aparece no cartão se preenchido |
| Referência do edital | texto/link colado | Não | Apenas guardado; app não baixa nem abre automaticamente |
| Número de inscrição | texto | Não | Não pedir senha; aviso abaixo do campo |
| Concorre como PcD? | Sim/Não/Prefiro não informar | Não | Só sugere checklist |
| Acomodações nesta prova | seleção + outra | Não | Herdadas do perfil, editáveis |
| Notas | multilinha | Não | Máx. sugerido 4.000 caracteres |

Texto de apoio sob inscrição:

> Guarde só o número de inscrição, se quiser. Não guarde senha neste app.

Ações: `Salvar prova`, `Cancelar`. Ao salvar prova nova, abrir a tela de modelo de prazos.

Erros:

- Campo obrigatório vazio: mensagem sob o campo e foco acessível no primeiro erro: “Informe o órgão ou concurso.”
- Data inválida: “Confira a data. Use dia, mês e ano válidos.”
- Sair com alterações: “Salvar as alterações antes de sair?” com `Salvar`, `Descartar`, `Continuar editando`.

### 20.7 Modelo de prazos da nova prova

Texto literal:

> **Prazos para acompanhar**  
> Estes são lembretes comuns. Confira o edital da sua prova, desligue o que não se aplica e preencha as datas. O app não lê o edital automaticamente.

Lista com interruptor por item da seção 7, todos ligados por padrão apenas quando a pessoa marcou que concorre como PcD; sem essa marcação, itens PcD começam desligados e podem ser ligados.

Ações: `Usar estes prazos`, `Começar sem prazos`, `Voltar`.

Depois de confirmar, abrir **Prazos da prova** para preencher datas. Item sem data aparece como “Data não informada” e não gera lembrete.

### 20.8 Detalhe da prova

Cabeçalho: órgão, cargo, banca, data/local e status geral.

Seções expansíveis ou blocos, nesta ordem fixa:

1. **Próximo passo** — item pendente mais urgente ou texto de conclusão.
2. **Prazos** — resumo e botão `Ver todos os prazos`.
3. **Documentos** — quantidade vinculada e botão `Ver documentos`.
4. **Dia da prova** — horário de sair/chegar e botão `Preparar o dia`.
5. **Cartão de acomodações** — prévia resumida e botão `Abrir cartão`.
6. **Notas da prova**.

Estado sem prazos: “Nenhum prazo cadastrado. Adicione as datas do edital para receber lembretes locais.” Botão `Adicionar prazo`.

Estado tudo feito: “Todos os prazos cadastrados estão marcados como feitos. Confira o edital se surgir uma nova etapa.” Sem confete, sem animação obrigatória.

### 20.9 Lista de prazos da prova

Agrupamento:

- `Vencidos`
- `Hoje`
- `Próximos`
- `Sem data`
- `Concluídos`

Cada item mostra título, data/hora ou “Data não informada”, status textual, lembrete ativo/inativo e documento vinculado, se houver.

Ações rápidas acessíveis: `Marcar como feito`, `Editar`, menu com `Duplicar`, `Desativar`, `Excluir`.

Estado vazio literal:

> **Nenhum prazo aqui ainda**  
> Adicione manualmente as datas do edital: laudo, atendimento especializado, tempo adicional e recursos.  
> [Adicionar prazo] [Usar modelo]

### 20.10 Novo prazo / editar prazo

Campos:

| Campo | Tipo | Obrigatório | Regra |
|---|---|---:|---|
| O que precisa ser feito? | texto | Sim | Ex.: “Enviar laudo médico” |
| Data limite | data | Não | Sem data não gera lembrete |
| Hora limite | hora | Não | Se vazia, tratar como 23:59 apenas para exibição “sem hora informada”; lembrete usa regra da seção 22 |
| Status | seleção | Sim | A fazer, Feito, Aguardando banca, Indeferido |
| Lembretes | seleção múltipla | Não | 7 dias, 3 dias, 1 dia, no dia, 2 horas antes |
| Documento vinculado | seleção do cofre | Não | Pode vincular depois |
| Fonte conferida | texto | Não | Ex.: “Edital, item 6.2” |
| Notas | multilinha | Não | Livre |

Ações: `Salvar prazo`, `Marcar como feito`, `Excluir prazo` (edição), `Cancelar`.

Validações:

- Título vazio: “Descreva o prazo em poucas palavras.”
- Lembrete depois do vencimento: ajustar automaticamente e avisar: “Um lembrete ficaria depois do prazo e foi removido.”
- Data no passado: permitir, com aviso “Esta data já passou. Salvar mesmo assim?”

### 20.11 Cofre de documentos — lista

Filtros:

- Categoria.
- Prova vinculada ou `Todos`.
- Busca por nome.

Cada item: ícone por tipo, nome, categoria, prova vinculada, validade se houver e tamanho aproximado.

Ações: `Adicionar documento`, abrir, editar dados, compartilhar, excluir.

Estado vazio literal:

> **Nenhum documento guardado**  
> Guarde cópias do laudo, comprovante de inscrição e deferimento neste aparelho. Nada é enviado para a internet.  
> [Adicionar documento]

Aviso fixo discreto:

> A cópia no celular ajuda a organizar. Leve o documento original exigido pela banca.

### 20.12 Adicionar documento

Fluxo:

1. `Escolher arquivo` abre o seletor do Android.
2. App copia e criptografa o arquivo no armazenamento privado.
3. Tela de dados do documento para revisar antes de concluir.

Campos:

| Campo | Tipo | Obrigatório | Regra |
|---|---|---:|---|
| Nome do documento | texto | Sim | Sugerir nome do arquivo, editável |
| Categoria | seleção | Sim | Lista da seção 6.7 |
| Prova vinculada | seleção | Não | Pode ficar sem prova |
| Data de emissão | data | Não | Informativa |
| Validade | data | Não | Se vencida, mostrar alerta textual |
| Notas | multilinha | Não | Não guardar senha |

Tipos aceitos no MVP: PDF, JPG, PNG e WebP. Limite sugerido: 25 MB por arquivo, com erro claro se exceder.

Erros literais:

- Tipo não aceito: “Este tipo de arquivo não é aceito aqui. Escolha um PDF ou imagem.”
- Arquivo grande: “Este arquivo é maior que 25 MB. Escolha uma cópia menor ou divida o documento.”
- Falha ao copiar/criptografar: “Não foi possível guardar o documento. Nenhuma cópia incompleta foi mantida. Tente novamente.”

Cancelar antes de concluir apaga a cópia temporária.

### 20.13 Detalhe do documento

Mostra prévia quando possível, nome, categoria, prova, emissão/validade, tamanho e notas.

Ações:

- `Abrir` — visualização interna ou app escolhido pela pessoa para PDF, sempre por ação explícita.
- `Editar dados`
- `Compartilhar` — antes, diálogo literal:

> **Compartilhar este documento?**  
> O arquivo sairá do cofre e será entregue ao aplicativo que você escolher. Confira o destinatário antes de enviar.  
> [Cancelar] [Escolher aplicativo]

- `Excluir` — confirmação:

> **Excluir esta cópia?**  
> Só a cópia guardada neste app será apagada. O arquivo original fora do app não será alterado.  
> [Cancelar] [Excluir cópia]

Estado de validade vencida: “Validade informada vencida em [data]. Confira se a banca aceita este documento ou se é preciso emitir outro.”

### 20.14 Plano do dia da prova

Campos principais:

| Campo | Tipo | Obrigatório |
|---|---|---:|
| Horário de sair de casa | hora | Não |
| Horário-alvo de chegada | hora | Não |
| Transporte e trajeto | multilinha | Não |
| Endereço/local | texto | Não |
| Onde esperar com menos estímulo | multilinha | Não |
| Plano se houver ruído/luz/fila | multilinha | Não |
| Plano B de transporte | multilinha | Não |
| Contato de emergência | nome/telefone opcionais | Não |
| Depois da prova | multilinha | Não |

Checklists por seção: antes de sair, trajeto, chegada, durante e depois. Cada item pode ser marcado, editado, desativado ou excluído; botão `Adicionar item` por seção.

Itens-modelo com alerta de edital:

- “Documento original exigido no edital”
- “Cartão de local de prova, se exigido”
- “Caneta no tipo/cor exigidos”
- “Água e lanche somente se permitidos”
- “Fone/abafador somente se permitido pela banca”
- “Remédio de uso contínuo, conforme orientação médica e regra do edital”

Estado vazio: “Monte seu plano com calma: horário de sair, trajeto, itens para levar e plano B.” Botão `Usar modelo do dia da prova`.

### 20.15 Cartão de acomodações — escolha e edição

Se houver mais de uma prova ativa, primeiro escolher a prova. Se houver uma, abrir direto.

Campos editáveis:

- Mostrar nome: ligado/desligado.
- Nome exibido.
- Concurso/cargo, local e sala vindos da prova, editáveis só para o cartão se necessário.
- Acomodações solicitadas e deferidas, em listas separadas.
- Frase para a equipe.
- Tamanho do texto do cartão: padrão, grande, muito grande.
- Alto contraste do cartão: ligado/desligado, ligado por padrão.

Estado sem acomodação marcada:

> **Nenhuma acomodação marcada**  
> Escolha o que você solicitou ou o que foi deferido para o cartão ficar claro para a equipe da prova.  
> [Escolher acomodações]

### 20.16 Cartão de acomodações — tela cheia

Ver textos literais na seção 23. Requisitos:

- Rolagem vertical simples; nenhum carrossel.
- Botão `Fechar` fixo e alcançável, mínimo 56dp.
- Botões `Texto maior` e `Texto menor` sem sair do cartão.
- Tela permanece acesa enquanto o cartão está aberto.
- TalkBack lê título, identificação, listas e frase na ordem visual.
- Não mostrar diagnóstico, CID, laudo ou documento no cartão por padrão.

### 20.17 Perfil e acomodações

Campos: nome opcional, acomodações frequentes, frase padrão, contato de emergência opcional.

Ações: `Salvar`, `Restaurar frase padrão`.

Estado vazio: campos podem ficar vazios; mostrar “Você pode preencher só o que quiser mostrar no cartão.”

### 20.18 Configurações

Itens:

- Lembretes locais: ligado/desligado.
- Antecedência padrão para novos prazos.
- Vibração nos lembretes: ligado/desligado.
- Tema: sistema, claro, escuro.
- Contraste reforçado: ligado/desligado.
- Tamanho do texto no app: sistema, grande, muito grande.
- Reduzir movimento: seguir sistema, ligado, desligado.
- Bloqueio do app: somente se entrar na v1; caso contrário, não mostrar item morto.
- Exportar backup: somente se entrar na v1; caso contrário, não prometer.
- Apagar todos os dados.

Apagar tudo, confirmação em duas etapas:

> **Apagar todos os dados?**  
> Provas, prazos, documentos do cofre, plano do dia e preferências serão apagados deste aparelho. Isso não apaga arquivos fora do app.  
> [Cancelar] [Continuar]

Segunda confirmação exige tocar em `Apagar tudo agora`, sem pré-seleção.

### 20.19 Ajuda e limites

Seções curtas:

- Como usar com o edital.
- O que o app não faz.
- Documentos e privacidade.
- Lembretes e bateria.
- Glossário.

Texto central literal:

> O Prova Acessível organiza informações que você registrou. Ele não lê o edital, não envia documentos à banca, não garante atendimento ou tempo adicional e não substitui as regras do edital nem orientação profissional.

### 20.20 Sobre e privacidade

Mostra versão, licença, link/texto do código-fonte, política de privacidade local e permissões usadas em linguagem simples.

## 21. Regras de status e prazos

### Status gravados

- `A fazer`
- `Feito`
- `Aguardando banca`
- `Indeferido`

### Status derivados para exibição

- **Vencido:** data/hora limite passou e status é `A fazer`.
- **Hoje:** vence na data local atual e ainda não foi feito.
- **Sem data:** item ativo sem data; nunca aparece como vencido.
- **Concluído:** status `Feito`, com data/hora de conclusão.

Regras:

1. `Aguardando banca` não vira vencido automaticamente; mostra “aguardando retorno” e, se houver data de retorno cadastrada como outro prazo, esse outro prazo é quem vence.
2. `Indeferido` permanece visível e sugere criar prazo de recurso, sem criar automaticamente.
3. Marcar como feito cancela lembretes futuros daquele item.
4. Reabrir item feito limpa a conclusão e reagenda lembretes ainda futuros.
5. Editar data/hora cancela agendamentos antigos e cria novos.
6. Excluir item cancela lembretes e oferece desfazer por alguns segundos; desfazer restaura item e agendamento.
7. Arquivar prova suspende lembretes dela; restaurar reagenda apenas lembretes futuros.
8. Apagar prova/documento não apaga silenciosamente o outro: documento vinculado passa a “sem prova” ou a pessoa escolhe excluir também, com confirmação separada.
9. Fuso horário: guardar instante absoluto e exibir no fuso atual do aparelho; ao mudar fuso, recalcular textos “hoje/amanhã” e reagendar lembretes locais.
10. Relógio do aparelho alterado manualmente pode atrasar/adiantar lembrete; a tela inicial continua sendo a fonte visual de conferência.

## 22. Regras de lembrete

### Antecedências oferecidas

- 7 dias antes
- 3 dias antes
- 1 dia antes
- No dia do prazo
- 2 horas antes, somente se houver hora limite

Padrão para prazo novo com data: **3 dias, 1 dia e no dia**, editável antes de salvar. Para item de recurso criado a partir de indeferimento, sugerir **1 dia e no dia**, sem impor.

### Horário de disparo

- Lembretes de dias antes: às **09:00** no fuso local, salvo se a pessoa mudar a preferência global em versão futura.
- Lembrete “no dia”: às **09:00** ou 2 horas antes do limite, o que ocorrer primeiro, sem disparar antes das 07:00.
- Lembrete “2 horas antes”: exatamente na janela aproximada permitida pelo Android, sem prometer precisão de alarme.
- Não disparar lembrete novo entre **21:00 e 07:00**, exceto “2 horas antes” de prazo noturno cadastrado pela pessoa; nesse caso, respeitar a escolha dela.
- Se o horário calculado já passou ao criar/editar, não disparar retroativamente; mostrar no app como próximo/vencido.

### Conteúdo da notificação

Título: `Prazo da prova: [título do item]`  
Texto: `[órgão/cargo] — vence [hoje/amanhã/em X dias], [data e hora]. Toque para conferir.`

Exemplo literal:

> **Prazo da prova: Enviar laudo médico**  
> INSS / Técnico do Seguro Social — vence amanhã, 21/12/2026 às 23:59. Toque para conferir.

A notificação não mostra diagnóstico, nome de documento sensível nem nota privada. Tocar abre o detalhe do prazo.

### Deduplicação e limites

- Chave única por item + antecedência + data limite; editar não duplica.
- No máximo uma notificação por item por antecedência.
- Se vários prazos vencem no mesmo dia, agrupar quando o Android permitir, sem esconder o mais urgente.
- Item feito, excluído ou prova arquivada cancela notificações futuras.
- Negar permissão não gera erro repetido; o app mostra aviso discreto em Configurações.
- Usar trabalho local em segundo plano sem alarme exato no MVP; a interface deve dizer “lembrete aproximado”, não “alarme garantido”.
- Economia de bateria do fabricante pode atrasar; a Ajuda explica como conferir, sem pedir isenção ampla por padrão.

## 23. Textos literais dos cartões e avisos

### 23.1 Cartão do fiscal — modelo principal

> **Pedido de atendimento**  
>   
> Nome: [nome, se ativado]  
> Concurso: [órgão — cargo]  
> Local/sala: [local/sala, se preenchido]  
>   
> **Acomodações deferidas**  
> • [item deferido]  
> • [item deferido]  
>   
> **Acomodações solicitadas, aguardando confirmação**  
> • [item solicitado]  
>   
> Olá, eu solicitei atendimento especializado neste concurso. Pode me orientar sobre a sala e as acomodações deferidas, por favor?  
>   
> Obrigado(a).

Regras do texto:

- Se não houver item deferido, omitir a seção de deferidas; nunca transformar solicitado em deferido.
- Se não houver item solicitado pendente, omitir essa seção.
- Se nome/local estiverem vazios, omitir as linhas, sem mostrar “não informado” no cartão.
- A frase final é editável; o padrão não menciona diagnóstico.

### 23.2 Frases alternativas prontas

A pessoa pode trocar a frase padrão por uma destas, ou escrever a própria:

1. “Olá, eu solicitei atendimento especializado neste concurso. Pode me orientar sobre a sala e as acomodações deferidas, por favor?”
2. “Olá, preciso confirmar onde devo aguardar e quais acomodações foram deferidas para mim. Pode me ajudar?”
3. “Olá, estou com dificuldade para me comunicar agora. As acomodações que solicitei estão listadas nesta tela. Pode me orientar por escrito, por favor?”
4. “Olá, o ambiente está muito estimulante para mim. Existe um local mais calmo para aguardar, conforme o atendimento solicitado?”

### 23.3 Cartão resumido para compartilhar como texto

Somente por ação explícita:

> Prova Acessível — pedido de atendimento  
> Concurso: [órgão — cargo]  
> Acomodações deferidas: [lista ou “nenhuma registrada”]  
> Acomodações solicitadas: [lista ou “nenhuma registrada”]  
> Confira sempre o deferimento oficial da banca.

### 23.4 Avisos que devem aparecer sem alarmismo

- Ao criar prova: “Confira datas e exigências no edital. O app organiza o que você registrar.”
- Ao vincular laudo: “Este documento fica guardado neste aparelho. O app não envia o laudo para a banca.”
- Ao marcar indeferido: “Registrado como indeferido. Confira no edital se cabe recurso e qual é o prazo.”
- No plano do dia: “Itens permitidos mudam por banca. Confira o edital antes de levar fone, lanche ou remédio.”

## 24. Permissões Android exatas

### Permissões solicitadas no MVP

| Permissão | Quando | Obrigatória? | Motivo |
|---|---|---:|---|
| `android.permission.POST_NOTIFICATIONS` | Android 13+, só ao ativar lembretes | Não | Mostrar lembretes locais de prazo |
| `android.permission.VIBRATE` | Instalação, se vibração estiver no desenho final | Não para o núcleo | Vibrar discretamente no lembrete, conforme preferência |

### Permissões condicionais, apenas se a função entrar na v1

| Permissão | Condição |
|---|---|
| `android.permission.USE_BIOMETRIC` | Somente se bloqueio por biometria for aprovado para a v1 |

### Permissões que o MVP não pede

- `INTERNET`
- `ACCESS_NETWORK_STATE`
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`
- `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`
- `CAMERA`
- `RECORD_AUDIO`
- `READ_CONTACTS`
- `CALL_PHONE`
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`
- `SYSTEM_ALERT_WINDOW`
- `FOREGROUND_SERVICE`

Importação de documento usa o seletor de arquivos do sistema, sem acesso amplo ao armazenamento. Compartilhamento usa intent e `FileProvider`, sem permissão extra. Abrir referência de edital colada pela pessoa, se um dia houver botão, deve ser ação explícita para o navegador; no MVP, a referência é só texto guardado.

Componentes internos previstos:

- `FileProvider` para compartilhar cópia temporária somente após confirmação.
- Recebedores/serviços apenas os exigidos pelas bibliotecas locais de lembrete, sem componente de rede.
- `android:allowBackup="false"` e regras de extração de dados negando backup de banco/cofre no MVP.

## 25. Estrutura de pastas e arquitetura Kotlin/Compose

Estrutura sugerida, módulo único `app` no MVP para reduzir manutenção:

```text
prova-acessivel/
├── README.md
├── LICENSE
├── PRIVACY.md
├── CHANGELOG.md
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/
│   └── wrapper/
├── fastlane/
│   └── metadata/android/pt-BR/
│       ├── title.txt
│       ├── short_description.txt
│       ├── full_description.txt
│       ├── changelogs/
│       └── images/
│           ├── icon.png
│           └── phoneScreenshots/
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/io/github/alunoadsnoite/provaacessivel/
        │   │   ├── MainActivity.kt
        │   │   ├── ProvaAcessivelApp.kt
        │   │   ├── data/
        │   │   │   ├── local/
        │   │   │   │   ├── AppDatabase.kt
        │   │   │   │   ├── dao/
        │   │   │   │   ├── entity/
        │   │   │   │   └── converter/
        │   │   │   ├── repository/
        │   │   │   ├── vault/
        │   │   │   │   ├── DocumentVault.kt
        │   │   │   │   └── VaultCrypto.kt
        │   │   │   └── preferences/
        │   │   ├── domain/
        │   │   │   ├── model/
        │   │   │   ├── deadline/
        │   │   │   └── reminder/
        │   │   ├── notifications/
        │   │   │   ├── ReminderScheduler.kt
        │   │   │   ├── ReminderWorker.kt
        │   │   │   └── NotificationFactory.kt
        │   │   └── ui/
        │   │       ├── theme/
        │   │       ├── components/
        │   │       ├── navigation/
        │   │       ├── onboarding/
        │   │       ├── home/
        │   │       ├── exams/
        │   │       ├── deadlines/
        │   │       ├── documents/
        │   │       ├── dayplan/
        │   │       ├── card/
        │   │       ├── profile/
        │   │       ├── settings/
        │   │       └── help/
        │   └── res/
        │       ├── values/strings.xml
        │       ├── values/themes.xml
        │       ├── drawable/
        │       ├── mipmap-anydpi-v26/
        │       └── xml/file_paths.xml
        ├── test/
        │   └── java/io/github/alunoadsnoite/provaacessivel/
        └── androidTest/
            └── java/io/github/alunoadsnoite/provaacessivel/
```

Arquitetura:

- UI Compose com estado unidirecional; telas chamam ViewModels, ViewModels chamam repositórios.
- Room como fonte local de verdade; DataStore para preferências.
- Regras de prazo/lembrete em código puro testável, sem depender de tela.
- Cofre isolado em `data/vault`, com criptografia e limpeza de temporários testadas.
- Nenhuma camada de rede, cliente HTTP ou SDK de analytics.
- Strings fora do código desde o início, mesmo com pt-BR como único idioma da v1.
- Ícone adaptativo com símbolo simples de infinito/calendário/check, sem quebra-cabeça e sem texto pequeno.

## 26. Testes mínimos

### Testes unitários obrigatórios

1. Status derivado: vencido, hoje, amanhã, sem data, feito, aguardando banca e indeferido.
2. Cálculo de lembretes: 7/3/1 dias, no dia, 2 horas antes, horário silencioso e lembrete já passado.
3. Edição de prazo cancela agendamento antigo e não duplica notificação.
4. Marcar feito/reabrir/arquivar/restaurar agenda e cancela corretamente.
5. Modelo de prazos liga/desliga itens PcD conforme escolha inicial.
6. Validação de prova e prazo: obrigatórios, data inválida e data passada com aviso.
7. Cofre: criptografar e descriptografar arquivo de teste; arquivo adulterado falha sem expor conteúdo.
8. Excluir documento/prova não apaga o outro silenciosamente.
9. Apagar todos os dados limpa banco, arquivos e agendamentos.
10. Cartão omite nome/local vazios e nunca lista solicitado como deferido.

### Testes instrumentados/de interface obrigatórios

1. Primeira abertura pulando preparo chega ao Início vazio.
2. Criar prova, usar modelo, preencher um prazo e vê-lo no Início.
3. Marcar prazo como feito e desfazer.
4. Importar PDF/imagem de teste, vincular à prova, abrir dados e excluir cópia.
5. Montar plano do dia a partir do modelo e marcar item.
6. Abrir cartão em tela cheia, aumentar texto e fechar.
7. Negar notificação e continuar usando prazos.
8. Girar a tela e recriar a Activity sem perder formulário.
9. Fonte grande do sistema sem cortar ações principais nas telas críticas.
10. TalkBack: percorrer Início, Nova prova, Prazo, Documento e Cartão com rótulos compreensíveis.

### Testes manuais antes da release

- Modo avião durante todos os fluxos.
- Reiniciar o aparelho e conferir lembrete futuro.
- Mudar fuso horário e conferir exibição/agendamento.
- Tema claro/escuro e contraste reforçado.
- Aparelho com pouco espaço ao importar documento.
- PDF grande, imagem grande e arquivo inválido.
- Instalação limpa e atualização por cima da versão anterior, quando houver.
- Conferir manifesto final: sem `INTERNET` e sem permissão surpresa de biblioteca.

## 27. Checklist F-Droid passo a passo

### Antes de abrir o repositório

- [ ] Aprovar nome, pacote, licença e decisões da seção 17.
- [ ] Confirmar que não há código, imagem, fonte ou texto de terceiros sem licença compatível.
- [ ] Definir ícone sem quebra-cabeça e sem marca de banca/órgão.

### Repositório e build

- [ ] Criar repositório público `prova-acessivel` somente após aprovação do escopo.
- [ ] Adicionar `LICENSE`, `README.md`, `PRIVACY.md` e instruções de build.
- [ ] Usar Gradle Wrapper versionado e dependências livres, sem Firebase/Play Services/analytics.
- [ ] Garantir build limpo por linha de comando e em ambiente sem segredos.
- [ ] Remover chaves, senhas, arquivos pessoais e documentos de teste reais do histórico.
- [ ] Conferir `AndroidManifest.xml`: sem `INTERNET` e só permissões aprovadas.
- [ ] Definir `versionCode` e `versionName` iniciais e regra de incremento.

### Metadados no repositório

- [ ] Criar `fastlane/metadata/android/pt-BR/title.txt`.
- [ ] Criar descrição curta honesta, sem promessa de deferimento.
- [ ] Criar descrição completa explicando offline, manual e sem leitura de edital.
- [ ] Adicionar ícone e capturas reais do app, sem dados pessoais verdadeiros.
- [ ] Adicionar changelog da versão pelo `versionCode`.
- [ ] Revisar capturas: nada de laudo real, CPF, inscrição real ou nome de terceiro.

### Release no GitHub

- [ ] Rodar testes unitários e instrumentados essenciais.
- [ ] Gerar APK/AAB de conferência local, sem depender de loja proprietária.
- [ ] Criar tag de release coerente com a versão, por exemplo `v1.0.0`.
- [ ] Publicar notas de versão em português simples.
- [ ] Conferir que a tag contém exatamente o código que compila.

### Inclusão no F-Droid

- [ ] Ler as diretrizes atuais de inclusão e categoria de acessibilidade antes de enviar.
- [ ] Preparar metadados do pacote `io.github.alunoadsnoite.provaacessivel` no fluxo oficial do F-Droid/fdroiddata.
- [ ] Informar licença, código-fonte, rastreador de issues, categoria e descrição.
- [ ] Declarar build a partir da tag/commit, subpasta do app e uso de Gradle.
- [ ] Configurar detecção de novas versões por tags, se o projeto seguir esse padrão.
- [ ] Responder revisores sem adicionar dependência proprietária para “facilitar”.
- [ ] Após publicar, instalar pela F-Droid em aparelho de teste e conferir permissões, lembretes e cofre.
- [ ] Manter changelog e metadados a cada versão; correção de prazo/documento tem prioridade.

### Depois da publicação

- [ ] Acompanhar issues de acessibilidade e perda de dados como prioridade máxima.
- [ ] Não prometer data de revisão/aprovação do F-Droid.
- [ ] Só anunciar como “na F-Droid” depois que a ficha estiver pública e instalável.
- [ ] Registrar aprendizados para decidir v1.1: biometria, backup manual criptografado, widget e traduções.

## 28. Critério de aprovação deste detalhamento

Este escopo detalhado está aprovado quando Valdenor confirmar:

1. nome, pacote e licença;
2. telas e fluxo da seção 20;
3. regras de lembrete da seção 22;
4. textos do cartão da seção 23;
5. permissões da seção 24;
6. o que fica fora da v1;
7. decisões de biometria/backup/cartão em PDF.

Somente depois disso criar repositório e começar código.
