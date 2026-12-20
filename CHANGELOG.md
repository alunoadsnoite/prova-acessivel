# Changelog

## Idiomas — português, inglês, espanhol e francês

- Seletor de idioma em Perfil e acomodações: seguir o idioma do aparelho
  (padrão), Português (Brasil), English, Español ou Français. A troca vale
  na hora, fica guardada neste aparelho e vale também para as notificações
  de prazo. Textos escritos pela pessoa e nomes já cadastrados não são
  traduzidos.

## Marco 3 — Cofre de documentos criptografado

- Importação pelo seletor de arquivos do Android (PDF, JPEG ou PNG, até
  25 MB), com tipo conferido pelos magic bytes do arquivo e cópia cifrada
  com AES-256-GCM e chave no Android Keystore, sem biometria nesta versão.
- Lista com busca e filtro por categoria, vínculo opcional com uma prova,
  datas de emissão/validade com alerta textual de validade vencida e notas.
- Abrir imagem em memória, sem temporário; abrir PDF pelo visualizador
  nativo sobre temporário apagado ao fechar; compartilhar só após
  confirmação, com cópia temporária que expira em 24 horas; excluir com
  confirmação. Metadados no banco local, nenhum arquivo em texto puro.
- Aviso de perda ao importar o primeiro documento: trocar de celular ou
  apagar o app sem exportar apaga os documentos guardados.

## Marco 4 — Plano do dia da prova

- Plano do dia por prova: horário de sair e de chegada, trajeto, chegada,
  durante a prova, plano B e depois, com compartilhar em texto.
- Checklist marcável com modelo inicial em 5 seções (antes de sair, trajeto,
  chegada, durante, depois), itens desativáveis e novos, progresso e
  desmarcar todos. Sem mapa nem localização.

## Correção — abertura com dados da primeira fatia de teste

- Quem instalou a primeira fatia de teste e depois esta versão via o app
  fechar ao abrir: o banco antigo tinha o mesmo nome e a mesma versão, mas
  outro formato. Agora o app detecta isso antes de ler os dados e mostra uma
  tela explicando, com opção de apagar os dados do app e começar de novo.
  Nada é apagado sem confirmação.

## Marcos 1 e 2 — fundação, provas, prazos e lembretes

- Schema local congelado (Room v1, schema exportado e versionado), preferências
  no DataStore, sem migração destrutiva.
- Manifesto com somente 4 permissões; backup automático desligado.
- Provas e prazos com CRUD completo, modelo de 15 prazos, agrupamento por
  vencimento, desfazer exclusão de prazo.
- Lembretes por reconciliador único, sem duplicar, com banner na tela inicial
  e abertura direta na prova ao tocar na notificação.
- Cartão em tela cheia com compartilhar somente texto.

## 0.1.0 — primeira fatia do MVP

- Cadastro, edição e arquivamento de provas.
- Modelo de 15 prazos do edital com status e lembretes locais.
- Acomodações solicitadas × deferidas por prova, herdadas do perfil.
- Cartão de acomodações em tela cheia com texto ajustável, compartilhar texto.
- Perfil com nome, frase para a equipe e acomodações frequentes.
- Offline de verdade: sem permissão de internet, sem conta e sem nuvem.
