# TapContact 1.2 — NFC automático

Aplicativo Android de cartão de contato NFC com identidade visual preta/vermelha.

## Nesta versão
- Tela de recebimento redesenhada com tema preto/vermelho (sem o diálogo azul padrão).
- Tela de progresso enquanto o contato está sendo lido.
- Leitor NFC ativado automaticamente quando o TapContact está aberto; não existe mais botão “Receber”.
- O serviço HCE disponibiliza o cartão para leitura mesmo quando a tela principal do app emissor está fechada.
- Permite abrir a agenda do Android para salvar o contato recebido.
- Crédito: Desenvolvido por Gustavo Fraga.

## Como testar
1. No aparelho que vai receber, abra o TapContact e mantenha-o em primeiro plano.
2. No aparelho que vai enviar, deixe o TapContact instalado, NFC ligado e aparelho desbloqueado; a tela principal pode ficar fechada.
3. Aproxime as regiões NFC dos aparelhos e aguarde a tela de recebimento.

## Limitações reais do Android
- O Android não garante que um app receptor completamente fechado seja aberto só por aproximação NFC. Para leitura automática sem botão, o TapContact receptor precisa estar aberto e em primeiro plano.
- O modo leitor NFC desativa a emulação de cartão no mesmo aparelho enquanto está ativo. Por isso, o fluxo automático é: emissor com app fechado/em segundo plano e receptor com app aberto.
- Como o emissor precisa ficar com o app fechado para manter o HCE disponível, o Android não permite garantir que uma tela do TapContact apareça no emissor durante a transferência. Esta versão mostra a tela de progresso e confirmação no aparelho receptor.
- Compatibilidade depende do suporte NFC/HCE do aparelho e deve ser testada em dois Androids físicos.

## Build
O GitHub Actions executa `gradle :app:assembleDebug` a cada push na branch `main` e publica o APK como artifact.
