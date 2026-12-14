# Hipercool + Hanami Heaven para Mihon

Extensão personalizada em um único APK. Ela reúne a Hipercool (lerhentais.com) e a Hanami Heaven (hanamiheaven.org) em uma única fonte do Mihon, preservando a identidade da fonte personalizada já instalada.

## Como a junção funciona

- A busca e as listas consultam as duas fontes.
- Obras com títulos iguais depois de normalizar maiúsculas, acentos e pontuação são apresentadas como uma só obra. Obras sem correspondência continuam separadas.
- A lista de capítulos combina os capítulos das duas fontes e remove números repetidos. Quando o mesmo capítulo existe nos dois sites, a Hipercool tem prioridade; capítulos exclusivos da Hanami continuam disponíveis.
- Cada capítulo guarda sua origem, então o leitor abre as páginas no site que o publicou.
- A identidade Android, o ID da fonte personalizada e os URLs de capítulos Hipercool existentes são preservados para reduzir o risco de perder a biblioteca e o progresso já salvos.
- Os filtros atuais são os da Hipercool; filtros específicos da Hanami ainda não são combinados.

## Atualizações automáticas

O workflow consulta a Keiyoushi uma vez por hora e acompanha as implementações da Hipercool e da Hanami Heaven, além das bibliotecas Hiper e Madara. Ao detectar mudanças, ele atualiza as cópias das fontes, incrementa a versão, executa testes, compila, valida assinatura e metadados e publica o APK no repositório Mihon se todas as etapas passarem.

A atualização não é instantânea: sem webhook dos mantenedores da Keiyoushi, uma mudança pode levar até a próxima checagem agendada, e o GitHub pode atrasar execuções programadas. Alterações incompatíveis ou mudança divergente do domínio personalizado da Hipercool param a publicação para revisão manual.

O workflow manual de build deixa a publicação desativada por padrão. Ele pode gerar um APK assinado para revisão; a distribuição automática fica no workflow de checagem upstream.

## Identidade e compatibilidade

- Pacote Android: eu.kanade.tachiyomi.extension.pt.hipercoolcustom
- ID de fonte: 8732146057193845021
- Nome no Mihon: Hipercool + Hanami Heaven
- Base principal: https://lerhentais.com
- Aviso de conteúdo: NSFW (18+)

A extensão oficial da Hipercool continua com pacote e ID próprios. O APK personalizado mantém o mesmo pacote/assinatura da versão anterior. O validador rejeita APIs de link que a versão do Mihon usada no projeto remove durante a otimização.

## Assinatura e distribuição

O build usa uma chave permanente própria. O keystore, alias e senhas ficam nos GitHub Actions Secrets; o fingerprint público está em signing-key-fingerprint.txt. Nunca versione ou anexe o keystore ou suas senhas. Sem a mesma chave, o Android não instala uma atualização sobre a extensão já instalada.

O repositório de distribuição é https://github.com/davisinho456799-svg/hipercool-mihon-repo. Quando a primeira versão combinada for publicada, adicione no Mihon: https://raw.githubusercontent.com/davisinho456799-svg/hipercool-mihon-repo/main/repo.json

## Licenças

A implementação Hiper da Hipercool, a implementação Madara da Hanami Heaven e o código compartilhado são licenciados sob Apache License 2.0 pelos autores originais. Consulte THIRD_PARTY_NOTICES.md e LICENSE. Este projeto não é afiliado ao Mihon nem à Keiyoushi.
