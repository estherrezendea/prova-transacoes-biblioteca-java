# Entrega — Biblioteca

## Decisões técnicas

Mantive a divisão original entre terminal (`cli` e `Main`), regras (`service`), dados (`data`) e modelos. Ela já era suficiente para o tamanho do projeto. A disponibilidade desconta apenas empréstimos ativos; o prazo é de 14 dias, calculado com `LocalDate`. Buscas ignoram maiúsculas e acentos. Em qualquer recusa, o serviço informa o motivo.

Implementei também os três bônus, com auxílio de IA para ganhar produtividade: testes das regras principais, relatório de atrasados e persistência dos empréstimos em CSV. Escolhi um arquivo simples porque a prova não pede banco de dados. A gravação ocorre antes de alterar a lista em memória, para que uma falha de escrita não confirme um empréstimo ou uma devolução só durante a execução atual.

## O que mudei no projeto inicial

Completei as quatro tarefas: disponibilidade em `listar`, `buscar`, `emprestar`/`devolver` e `membro`. Acrescentei a data de devolução ao empréstimo para manter o histórico e identificar quais ainda estão ativos. A lista de empréstimos podia ser alterada diretamente; passei a devolver uma cópia e a concentrar as alterações em métodos da `Library`. Reaproveitei a mesma tabela de livros em `listar` e `buscar`.

O início com apenas “digite ajuda” me pareceu pouco intuitivo. Agora a tela inicial sugere `listar` e `membros`, e a ajuda apresenta os comandos em uma tabela curta. Acrescentei `membros` para que seja possível descobrir os IDs necessários para emprestar e devolver. Se alguém digitar `emprestar` ou `devolver` sem argumentos, o programa indica onde consultar esses IDs.

## O que ficou de fora

Livros e membros continuam cadastrados no código; só os empréstimos são salvos no arquivo. Não implementei cadastro, interface gráfica, banco de dados ou uso simultâneo por várias pessoas porque não são requisitos da prova. Os comandos de empréstimo e devolução ainda exigem IDs numéricos: uma entrada como `devolver 3 2` obriga a consultar as listas antes e não deixa claro, na hora de digitar, quais livro e membro foram escolhidos.

## Com mais tempo

Eu melhoraria primeiro esse fluxo de identificação, mostrando os nomes antes de confirmar a operação ou permitindo selecionar livro e membro pelo nome. Também implementaria interface gráfica e um banco de dados fariam sentido se o sistema precisasse cadastrar o acervo ou atender mais usuários.
