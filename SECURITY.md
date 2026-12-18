# Camhouse

Aplicativo Android de monitoramento residencial, com prioridade para privacidade, operação local e liberdade de escolha de armazenamento.

## Princípios de privacidade
- Sem conta Camhouse obrigatória para funções locais.
- Sem publicidade, rastreadores ou monetização de imagens.
- Não enviar vídeo, áudio ou credenciais a servidores Camhouse.
- Armazenamento em nuvem opcional e escolhido pelo usuário.
- Coletar somente o mínimo necessário para o funcionamento.

## Segurança já preparada nesta base
- Tráfego HTTP em texto claro desativado no Manifest.
- Backup automático do Android desativado.
- WebView com acesso a conteúdo externo local bloqueado, sem acesso universal entre arquivos e sem conteúdo misto.
- Classe `CryptoVault` implementa AES-256-GCM com chave não exportável mantida pelo Android Keystore.

## Limites desta etapa
A classe CryptoVault é a fundação criptográfica, mas ainda não está conectada ao armazenamento das gravações nem ao cadastro de credenciais. Não afirmar que vídeos, preferências ou contas de nuvem já estão criptografados. Essa integração será feita antes de guardar segredos ou implementar upload de gravações.

A comunicação com câmeras depende dos protocolos oferecidos por cada modelo. ONVIF básico não garante reprodução de cartão SD; para isso pode ser necessário ONVIF Profile G ou API do fabricante.

## Modelo de nuvem
Quando houver integração, o cliente deve criptografar os arquivos antes do upload. Chaves de criptografia não devem ser enviadas ao provedor de armazenamento nem a servidores Camhouse. Credenciais de nuvem devem ser mantidas no Android Keystore ou substituídas por tokens temporários e de escopo mínimo.
