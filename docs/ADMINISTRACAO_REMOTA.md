# Administração remota da LauncherTV

## Objetivo

Criar um painel web privado, controlado exclusivamente pelo proprietário, para administrar uma rede de dispositivos LauncherTV sem precisar operar cada TV localmente.

## Regras já definidas

- O administrador é o único que pode criar/adicionar créditos e conceder licenças.
- O cliente não compra, adiciona ou libera créditos dentro da launcher.
- 1 crédito corresponde a 30 dias de licença.
- Após confirmar o pagamento fora do aplicativo, o administrador escolhe o cliente/dispositivo e concede 30 dias, consumindo manualmente 1 crédito.
- Registrar cada concessão, administrador responsável, dispositivo, data de início, vencimento e saldo de créditos.
- O administrador pode cadastrar aplicativos, definir nome/ícone/pacote, organizar categorias e decidir em quais dispositivos ou grupos o aplicativo aparece.
- A launcher sincroniza a configuração autorizada e atualiza a tela sem exigir edição local.
- Aplicativos de terceiros já instalados podem ser listados e iniciados. Instalação, remoção ou bloqueio forçado de apps exigem permissões compatíveis com Android Enterprise/Device Owner ou MDM; não prometer controle silencioso em aparelhos comuns.

## Componentes planejados

1. **Painel web do proprietário:** autenticação forte, cadastro de clientes, dispositivos, grupos, catálogo de aplicativos e configurações de layout.
2. **Serviço/API:** autenticação por dispositivo, entrega de configuração assinada, validação de licença e registro de eventos.
3. **Banco de dados:** clientes, dispositivos, aplicativos, grupos, créditos, licenças, concessões e auditoria.
4. **Aplicativo Android:** identificação do dispositivo, pareamento seguro, sincronização periódica, cache da última configuração válida e apresentação apenas dos aplicativos autorizados.
5. **Controle de licença:** estado ativo/suspenso/expirado, vencimento e tolerância de indisponibilidade definida pelo administrador.

## Segurança obrigatória

- Não colocar senha mestra, chave privada ou segredo administrativo dentro do APK.
- Cada dispositivo deve possuir credencial própria revogável.
- API exclusivamente HTTPS; tokens com escopo e rotação.
- Ações administrativas devem ser autorizadas no servidor, não apenas escondidas na interface Android.
- Toda concessão ou alteração deve gerar histórico imutável.
- O dispositivo deve rejeitar configurações inválidas e preservar a última configuração válida.

## Etapas de implementação

- **Etapa 1 — concluída nesta versão 1.2:** remover a descrição do aplicativo selecionado na área de destaque e manter ícone, nome e realce visual.
- **Etapa 2:** escolher e provisionar o backend, domínio e banco de dados; implementar autenticação e cadastro de dispositivos.
- **Etapa 3:** painel web para catálogo de aplicativos, categorias, grupos e publicação de configurações.
- **Etapa 4:** sincronização no Android, pareamento, cache e atualização remota.
- **Etapa 5:** carteira administrativa de créditos, concessão manual de 30 dias, vencimentos, suspensão e auditoria.
- **Etapa 6:** testes em diferentes TV Boxes e validação das permissões disponíveis para instalação/remoção remota.

## Limite desta entrega

A versão 1.2 não contém ainda servidor, painel web, cadastro remoto de aplicativos ou licenciamento online. Esses recursos dependem da escolha e configuração de um backend seguro. Este documento registra o escopo para a implementação seguinte sem simular uma administração remota que ainda não existe.
