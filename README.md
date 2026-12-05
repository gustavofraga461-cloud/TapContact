# TapContact

Aplicativo Android para preparar um cartão de contato.

- Interface preta e vermelha.
- Cadastro local de nome e telefone.
- Verificação de disponibilidade do NFC.
- Créditos: **Desenvolvido por Gustavo Fraga**.

## Estado desta primeira versão

Esta é a base inicial compilável. Ela ainda **não transfere contatos por NFC**. A troca automática entre dois aparelhos será implementada e testada numa próxima etapa. Detectar que o NFC existe ou está ligado não significa que a transferência esteja pronta.

## Gerar APK

O GitHub Actions compila um APK de depuração a cada push na branch `main`. Abra a aba **Actions**, entre na execução concluída e baixe o artefato `TapContact-debug`.
