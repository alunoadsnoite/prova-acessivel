# Prova Acessível

App Android **offline** para concurseiros PcD e autistas não perderem prazos nem direitos:
organize cada prova/edital, o laudo e os pedidos de atendimento especializado e tempo
adicional, receba lembretes locais e mostre um cartão de acomodações claro para a equipe
de aplicação.

- **Sem conta, sem nuvem, sem anúncios e sem permissão de internet.** Tudo fica no aparelho.
- **Não lê o edital por você.** Confira datas e exigências no edital e registre no app.
- Não envia documentos à banca, não garante deferimento e não substitui as regras do edital.
- Acessibilidade desde a primeira tela: TalkBack, alvos de toque de 48dp+, contraste AA,
  texto grande, status nunca só por cor e linguagem simples.

O escopo completo do MVP está em [ESCOPO.md](ESCOPO.md).

## Estado atual (0.1.0 — primeira fatia)

Já funciona:

- Cadastro/edição/arquivamento de prova (órgão, cargo, banca, data, local, sala,
  referência do edital, número de inscrição, concorre como PcD).
- Modelo de 15 prazos do edital (laudo, atendimento, tempo adicional, recurso…) com
  datas preenchidas pela pessoa, status (a fazer / feito / aguardando banca / indeferido)
  e agrupamento vencidos → hoje → próximos → sem data → concluídos.
- Lembretes locais (WorkManager): 7/3/1 dias antes às 9h, no dia e 2h antes,
  sem disparar retroativo; negar a notificação não quebra nada.
- Acomodações por prova separando **solicitada** de **deferida**, herdadas do perfil.
- Cartão de acomodações em tela cheia, texto ajustável, tela acesa, compartilhar
  como texto ou PDF simples.
- Perfil com nome do cartão, frase para a equipe e acomodações frequentes.

Ainda falta do MVP (próximas fatias):

- Cofre de documentos criptografado (laudo, comprovantes) com seletor de arquivos.
- Plano do dia da prova (trajeto, itens, plano B).
- Primeira abertura guiada, ajuda/glossário e apagar todos os dados.
- Seletor de data/hora acessível (hoje a data é digitada em dd/mm/aaaa).
- Ícone final, capturas e metadados completos para o F-Droid.
- Biometria e backup manual criptografado (decididos para a v1.1).

## Como compilar

Requisitos: JDK 17 e Android SDK (platform 35, build-tools 35).

```bash
./gradlew testDebugUnitTest assembleDebug
```

O APK de debug sai em `app/build/outputs/apk/debug/app-debug.apk`.
Para testar no aparelho: ative a depuração USB ou copie o APK e instale manualmente
(o app não está na Play Store nem no F-Droid ainda).

## Privacidade

Veja [PRIVACY.md](PRIVACY.md). Resumo: nenhum dado sai do aparelho; as únicas
permissões são notificações (opcional, ao ativar lembretes) e vibração.

## Licença

GPL-3.0-or-later — veja [LICENSE](LICENSE).
