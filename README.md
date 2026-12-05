# TapContact 1.1

Aplicativo Android de cartão de contato NFC, com identidade visual preta e vermelha.

## Recursos desta versão
- Cartão digital com nome e telefone salvos localmente.
- Serviço Android Host Card Emulation (HCE) que disponibiliza o cartão por NFC quando a tela está ligada e desbloqueada, mesmo com a tela principal do app fechada.
- Modo receptor por NFC dentro do aplicativo.
- Ao receber, permite abrir a agenda Android para salvar o contato.
- Crédito: Desenvolvido por Gustavo Fraga.

## Limitação importante do Android
Esta implementação usa HCE para enviar e modo leitor para receber. Portanto, o celular que envia pode ficar com o app fechado (instalado, NFC ligado e aparelho desbloqueado). O celular que recebe precisa abrir o TapContact e tocar em “Receber contato” antes da aproximação. O Android não permite garantir uma troca bilateral automática entre dois apps completamente fechados apenas por NFC. Compatibilidade deve ser testada em dois aparelhos Android físicos com NFC.

## Build
GitHub Actions executa `gradle :app:assembleDebug` a cada push na branch main e publica o APK como artifact.
