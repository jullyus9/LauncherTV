# LauncherTV Remote API — fundação inicial

Serviço Node.js + PostgreSQL e painel web inicial. Esta é uma base de desenvolvimento, ainda não uma implantação pública pronta para clientes.

## Recursos presentes nesta etapa
- Login administrativo com senha armazenada em hash bcrypt e token JWT de curta duração.
- Proteção de cabeçalhos, limite de tentativas de login, CORS por origem e validação de entrada básica.
- Cadastro/listagem de clientes e catálogo de aplicativos.
- Cadastro de dispositivos e pareamento por código de uso único, com validade de 15 minutos.
- Direcionamento de aplicativos para dispositivos/grupos e publicação de revisão de configuração.
- Carteira administrativa de créditos e registro de movimentações.
- Endpoint transacional para conceder exatamente 30 dias a um dispositivo, consumindo um crédito.
- Registro de auditoria para ações administrativas.
- Endpoint de configuração/licença para dispositivos pareados.

## Executar localmente
1. Instale Docker e Docker Compose.
2. Copie `.env.example` para `.env` e defina valores fortes e exclusivos, inclusive `POSTGRES_PASSWORD`.
3. Defina `JWT_SECRET` com pelo menos 32 caracteres aleatórios e configure `ADMIN_EMAIL` e `ADMIN_PASSWORD`.
4. Execute `docker compose up --build`.
5. Publique somente atrás de proxy HTTPS. O painel ficará em `/admin`.

Não exponha a porta do PostgreSQL. Não publique `.env`, tokens, senhas ou chaves. Use um domínio e certificados TLS antes de conectar dispositivos reais. Para um banco externo que exija TLS, configure `PGSSLMODE=require`.

## Limitações e próximos passos obrigatórios
A fundação ainda requer integração do aplicativo Android ao fluxo de pareamento e sincronização; interface completa para gestão de clientes, dispositivos, grupos, licenças e histórico; migrações versionadas para instalações já existentes; testes automatizados de API e banco; proteção CSRF adequada ao método de sessão escolhido; rotação e revogação individual de credenciais/token de dispositivos; política de backup; monitoramento; revisão de segurança; e testes de carga/compatibilidade. O token inicial do dispositivo expira em 30 dias. Não conectar TVs de clientes nem usar em produção antes de concluir essas tarefas.
