# Camhouse Mobile AI

## Objetivo
Executar análise de imagem no próprio telefone Android, sem exigir DVR, NVR, computador ou servidor local e sem enviar quadros de vídeo a um servidor Camhouse.

## Implementado nesta etapa
- Dependência Google ML Kit Object Detection 17.0.2.
- Classe nativa `LocalAiDetector`, que recebe um `Bitmap` e executa detecção/acompanhamento de objetos no dispositivo.
- Retorna caixas delimitadoras, identificadores de rastreamento e rótulos genéricos fornecidos pelo modelo padrão.
- Painel do aplicativo informa claramente que o motor local está integrado, mas aguarda a conexão dos fluxos de vídeo.

## Limitações atuais
- O detector ainda não está ligado a um fluxo RTSP/ONVIF; portanto, nenhuma câmera está sendo analisada em tempo real nesta versão.
- O modelo padrão do ML Kit oferece rótulos genéricos. Não é correto anunciar que já reconhece de forma confiável pessoas, veículos ou animais. Para isso será necessário integrar e validar um modelo de vigilância específico.
- O processamento local depende da capacidade do telefone. Analisar quatro fluxos continuamente pode exceder a capacidade térmica, de memória ou bateria de alguns aparelhos.
- A primeira disponibilização do modelo do ML Kit pode depender do Google Play Services e de download do modelo. Os quadros enviados ao detector são processados no aparelho por esta classe; não há envio dos quadros para um servidor Camhouse.
- Não há ainda melhoria de imagem por IA. Redução de ruído, super-resolução e melhoria noturna exigem modelos próprios, avaliação de desempenho e comparação para evitar inventar detalhes.

## Próximas etapas técnicas
1. Implementar cliente RTSP e descoberta ONVIF compatível com Android.
2. Conectar quadros amostrados dos fluxos ao `LocalAiDetector`, com limite adaptativo de FPS e resolução.
3. Integrar modelo de vigilância com classes pessoa/veículo/animal, validando licença, precisão e desempenho em celulares de entrada e intermediários.
4. Implementar serviço Android em primeiro plano para análise durante uso em segundo plano, com notificação persistente e controles de bateria.
5. Implementar melhoria de imagem local em modo sob demanda, começando por redução de ruído e nitidez; depois avaliar super-resolução.
6. Adicionar testes com câmeras ONVIF/RTSP reais e medições de bateria, temperatura, memória e latência.

## Princípio de privacidade
A análise é local por padrão. Qualquer sincronização ou backup em nuvem deve ser opcional, explícito e separado da inferência de IA. Não enviar vídeo, imagem ou credenciais a serviços de IA de terceiros.
