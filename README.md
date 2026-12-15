# LauncherTV 1.2

Launcher Android para TV Box e Smart TVs com Android TV / Google TV.

## Interface 1.1
- Identidade visual azul e preto, com tela em paisagem e modo imersivo.
- Área de destaque atualizada em tempo real conforme o foco muda entre aplicativos.
- Ícones e nomes dos aplicativos em uma faixa horizontal navegável.
- Cartão de aplicativo selecionado com realce azul e animação suave.
- Área de destaque exibe somente o ícone e o nome do aplicativo, sem descrição abaixo.
- Navegação por controle remoto (D-pad/OK), tecla Menu para configurações e toque.
- Identificação automática dos aplicativos instalados que podem ser abertos.
- Atualização da lista ao retornar à tela.
- Pode ser escolhida como aplicativo HOME nas configurações do Android.

## Compilação
O GitHub Actions compila o APK de depuração a cada envio para main e publica o artefato LauncherTV-1.2.

## Administração remota — fundação em desenvolvimento
A base inicial do backend e painel administrativo está na branch `feature/remote-admin-foundation`, em `backend/`. Inclui API Node.js/PostgreSQL, login administrativo, cadastro de clientes/aplicativos/dispositivos/grupos, pareamento inicial, direcionamento de apps, publicação de configuração, carteira de créditos, concessão transacional de 30 dias e auditoria.

**Importante:** esta fundação ainda não está implantada em um servidor público e a versão Android 1.2 ainda não está integrada à API. O fluxo de pareamento e a sincronização no Android precisam ser finalizados e testados antes de conectar TVs reais. Consulte `backend/README.md` e `docs/ADMINISTRACAO_REMOTA.md`.

## Próximas etapas
Painel remoto multi-dispositivo, autenticação, sincronização segura, gestão de grupos e licenças/créditos administrativos exigem backend e painel web. A concessão de créditos permanece exclusiva do administrador: cada crédito equivale a 30 dias. Instalação/desinstalação silenciosa e remoção de aplicativos de terceiros dependem de provisionamento Device Owner/MDM e das permissões do dispositivo.