# Toque no Alvo

Jogo Android desenvolvido em Java, no qual o jogador deve tocar no alvo para acumular pontos antes que o tempo termine. O projeto inclui um WebService Java para registrar partidas e consultar o histórico e o ranking, com persistência em SQLite.

## Regras do jogo

1. Informe um apelido na tela inicial e toque em **Jogar**.
2. A partida dura **30 segundos** e apresenta um tabuleiro com **9 casas**.
3. Toque na casa que contém o alvo para ganhar **10 pontos**.
4. A cada acerto, o alvo muda para outra casa escolhida aleatoriamente.
5. Tocar em uma casa sem alvo produz um aviso visual, sem descontar pontos ou mudar o alvo.
6. Ao terminar o tempo, o jogo bloqueia os toques, mostra a pontuação final e tenta enviar o resultado ao servidor.
7. Escolha **Jogar novamente** para iniciar outra partida ou **Voltar ao início**.

O objetivo é marcar o maior número de pontos possível. O tempo continua passando quando o aplicativo fica em segundo plano.

## Principais funcionalidades

- Identificação do jogador por apelido.
- Placar e contagem regressiva durante a partida.
- Alvo com posição aleatória e indicação visual de toque incorreto.
- Recorde local salvo no dispositivo com `SharedPreferences` e exibido na tela inicial.
- Envio automático dos resultados ao WebService ao concluir a partida.
- Histórico com as **10 partidas mais recentes** ou as **10 maiores pontuações** do servidor.
- Exibição de jogador, data, horário e pontuação no histórico, com destaque para os três melhores resultados da lista exibida.
- Mensagens de carregamento, histórico vazio e falha de comunicação.
- Tema escuro (azul-marinho com destaque laranja e turquesa).
- Contador local de partidas jogadas e último apelido lembrado na tela inicial.
- Janela "Como jogar" com as regras.
- Barra de progresso do tempo, que fica vermelha nos últimos 5 segundos, e contador de erros.
- Animação ao acertar o alvo e vibração ao errar.
- Resumo ao final com acertos, erros e precisão, com aviso de novo recorde.
- Botão "Atualizar" no histórico e botão para sair da partida.

O recorde local pertence à instalação do aplicativo e é compartilhado pelos apelidos utilizados nela. O ranking considera as partidas armazenadas no servidor, podendo conter várias partidas do mesmo jogador.

## Integração com o WebService

O aplicativo se comunica por HTTP, enviando e recebendo dados em JSON. A classe `PartidasApi` utiliza `HttpURLConnection` e executa as requisições em segundo plano, sem bloquear a interface. Os limites de conexão e leitura são de 4 segundos cada.

O fluxo de registro é:

1. A partida termina e o aplicativo atualiza o recorde local, se a pontuação for maior que a anterior.
2. O aplicativo envia os dados com `POST /partidas`.
3. O servidor valida os dados e salva o resultado no SQLite.
4. A tela de histórico consulta os resultados com `GET /partidas`, conforme a ordenação selecionada.

### Endereços

| Ambiente | Endereço |
| --- | --- |
| Servidor no computador | `http://127.0.0.1:8080/partidas` |
| Aplicativo no emulador Android | `http://10.0.2.2:8080/partidas` |

Na configuração atual, o servidor escuta apenas em `127.0.0.1`. O aplicativo está configurado para acessar esse serviço pelo emulador Android.

### Endpoints

| Método | Rota | Comportamento |
| --- | --- | --- |
| `POST` | `/partidas` | Registra uma partida e retorna `201` com o identificador criado. |
| `GET` | `/partidas` | Retorna até 10 partidas, das mais recentes para as mais antigas. |
| `GET` | `/partidas?ordem=recentes` | Retorna até 10 partidas, das mais recentes para as mais antigas. |
| `GET` | `/partidas?ordem=pontuacao` | Retorna até 10 partidas, da maior pontuação para a menor. |

As consultas retornam `200` e um array JSON, vazio quando não existem partidas. No ranking, empates são ordenados pela data mais recente e, depois, pelo maior identificador.

### Exemplo de registro

Corpo enviado em `POST /partidas`, com `Content-Type: application/json; charset=UTF-8`:

```json
{
  "jogador": "Ana",
  "data": "2026-12-08T15:00:00.000Z",
  "pontuacao": 250,
  "duracao": 30,
  "novoRecorde": true
}
```

| Campo | Significado |
| --- | --- |
| `jogador` | Apelido obrigatório, com até 30 caracteres. |
| `data` | Data e horário do encerramento da partida em ISO 8601, enviados em UTC. |
| `pontuacao` | Pontuação final, como inteiro não negativo. |
| `duracao` | Duração da partida em segundos, como inteiro positivo. |
| `novoRecorde` | Indica se a partida superou o recorde local do dispositivo. |

Exemplo de resposta:

```json
{
  "id": 1
}
```

O indicador `novoRecorde` é calculado pelo aplicativo; ele não representa um recorde global do servidor. Os resultados são armazenados em `servidor/partidas.sqlite3` ao executar o serviço pelo Gradle. A tabela é criada automaticamente na inicialização.

### Quando o servidor está indisponível

É possível jogar e atualizar o recorde local sem o servidor. Porém, o registro da partida e a consulta do histórico dependem da comunicação com o WebService. Se o envio falhar, o aplicativo mostra uma mensagem; não há fila local nem reenvio automático das partidas.
