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

## Administração remota (próxima etapa)
A versão 1.2 ainda funciona localmente e não sincroniza comandos remotos. A arquitetura e os requisitos planejados estão documentados em `docs/ADMINISTRACAO_REMOTA.md`. O painel deverá permitir cadastrar aplicativos por pacote/URL, organizar categorias e grupos de dispositivos, sincronizar a interface e administrar clientes, licenças e créditos com autenticação e trilha de auditoria.

## Próximas etapas
Painel remoto multi-dispositivo, autenticação, sincronização segura, gestão de grupos e licenças/créditos administrativos exigem backend e painel web. A concessão de créditos permanece exclusiva do administrador: cada crédito equivale a 30 dias. Instalação/desinstalação silenciosa e remoção de aplicativos de terceiros dependem de provisionamento Device Owner/MDM e das permissões do dispositivo.