# LauncherTV 1.3

Launcher Android para TV Box e Smart TVs com Android TV / Google TV.

## Interface 1.3
- Identidade premium azul e preto, tela horizontal e modo imersivo.
- Menu lateral com Início, Aplicativos, Favoritos e Configurações.
- Área de destaque em formato amplo e cartões com foco azul e animações suaves.
- Catálogo automático dos aplicativos instalados que podem ser abertos.
- Opção **Adicionar** para escolher aplicativos e fixá-los nos Favoritos.
- Favoritos persistidos localmente entre reinicializações.
- Menu de contexto por pressão longa para abrir ou favoritar aplicativos.
- Navegação por controle remoto (D-pad/OK), tecla Menu e toque.
- Atualização da lista ao retornar à tela.
- Pode ser escolhida como aplicativo HOME nas configurações do Android.

## Administração remota
A branch `feature/remote-admin-foundation` contém a fundação inicial de backend Node.js/PostgreSQL e painel administrativo. Esta versão Android 1.3 ainda funciona localmente; a conexão remota não é simulada nem ativada sem domínio HTTPS, pareamento seguro e integração validada. Consulte `backend/README.md` e `docs/ADMINISTRACAO_REMOTA.md`.

Regras de negócio preservadas: somente o administrador concede créditos; cada crédito corresponde a 30 dias; toda concessão deve ter histórico e auditoria. Instalação/remoção silenciosa de aplicativos exige provisionamento Device Owner/MDM.

## Compilação
O GitHub Actions compila o APK de depuração e publica dois artefatos: APK e pacote completo do código-fonte correspondente ao commit compilado. Acompanhe em **Actions → Build Android APK**.
