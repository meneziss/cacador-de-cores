# Caçador de Cores 🎯

Trabalho final da disciplina de **Desenvolvimento de Aplicações Mobile** (PUC Goiás).

É um jogo de reflexo e atenção feito em **Android nativo com Java e layouts XML** (Android Studio).
Os círculos coloridos vão aparecendo na tela e encolhendo; o jogador tem que tocar **só nos da cor pedida**
no topo da tela, antes que eles sumam. A cor pedida muda a cada 8 segundos e o jogo vai ficando mais rápido.
No fim de cada partida o resultado é enviado para um WebService em JSON, e a tela de histórico
mostra as últimas partidas e o ranking buscando do mesmo WebService.

O visual dos círculos é inspirado em jogos de ritmo como o osu!. O ícone do app e a imagem da tela inicial usam a logo do osu! como homenagem (a logo é marca do osu!/ppy, não faz parte deste trabalho).

**Autora:** Maria Clara Menezes

---

## Como jogar

| Ação | Resultado |
|------|-----------|
| Tocar num círculo da cor pedida | +10 pontos × combo |
| Acertar 5 seguidos | combo sobe (x2, x3... até x5) |
| Tocar na cor errada | −15 pontos, −2 segundos e o combo zera (a tela pisca vermelho) |
| Deixar um círculo da cor certa sumir | o combo zera |
| Círculo dourado com relógio | +3 segundos |

A partida dura **45 segundos** (fora os bônus/penalidades). Antes de começar tem uma contagem 3, 2, 1.

## Requisitos do enunciado e onde estão

| Requisito | Onde foi feito |
|-----------|----------------|
| Android Studio + Java + layouts XML (sem Kotlin/Compose/engine) | todo o código em `app/src/main/java`, telas em `app/src/main/res/layout` |
| Tela inicial com nome do jogo, nova partida, histórico e recorde | `MainActivity` + `activity_main.xml` |
| Pontuação em tempo real, tempo limite, feedback visual e jogar novamente | `JogoView` (Canvas) + `JogoActivity` |
| Recorde salvo em SharedPreferences | `dados/Preferencias.java` |
| AlertDialog no fim com "Jogar novamente" ou "Voltar" | `JogoActivity.mostrarDialogoFim()` |
| (Opcional) AlertDialog para confirmar a desistência ao apertar "voltar" durante a partida | `JogoActivity.mostrarDialogoDesistencia()` |
| POST ao fim de cada partida (jogador, data, pontos, duração, recorde) | `rede/WebServiceClient.enviarJogada()` |
| GET para consultar | `WebServiceClient.buscarRecentes()` e `buscarRanking()` |
| Sem dados mockados | o histórico só mostra o que vem do servidor |
| Funcionar offline | o jogo não depende de rede; se o POST falhar a partida fica numa fila no SharedPreferences e é reenviada depois |
| Histórico com RecyclerView: 10 mais recentes, top 10, as 3 maiores pontuações destacadas nas duas abas, mensagem de lista vazia/erro | `historico/HistoricoActivity` + `JogadaAdapter` |

Extras: efeitos sonoros (acerto, erro, bônus, contagem, troca de cor e fim de jogo, com o som de acerto ficando mais agudo conforme o combo), animações simples (placar "pulando", troca de cor, anéis e textos flutuantes nos toques), círculo bônus de tempo e combo.

## Arquitetura

```
app/src/main/java/com/example/cacadordecores/
├── MainActivity.java          tela inicial (recorde, nome do jogador, botões)
├── jogo/
│   ├── JogoActivity.java      placar, tempo, cor alvo, fim de jogo (AlertDialog) e envio do resultado
│   ├── JogoView.java          View customizada com o loop do jogo, desenho no Canvas e toques
│   ├── Circulo.java           cada círculo da tela (posição, cor, tempo de vida)
│   └── Sons.java              efeitos sonoros com SoundPool (arquivos em res/raw)
├── historico/
│   ├── HistoricoActivity.java tela de histórico (abas "Últimas 10" e "Ranking top 10")
│   └── JogadaAdapter.java     adapter do RecyclerView (3 maiores pontuações em ouro, prata e bronze)
├── rede/
│   └── WebServiceClient.java  chamadas HTTP (HttpURLConnection + org.json) numa thread separada
└── dados/
    ├── Jogada.java            modelo da partida + conversão de/para JSON
    └── Preferencias.java      SharedPreferences: recorde, nome do jogador e fila offline
```

- O loop do jogo roda dentro do `onDraw()` do `JogoView`, usando `postInvalidateOnAnimation()` e o tempo
  real entre os frames (então a velocidade é a mesma em qualquer celular).
- O `JogoView` avisa a `JogoActivity` pela interface `JogoView.Listener` (pontos, tempo, cor alvo e fim de jogo).
- As chamadas de rede rodam num `ExecutorService` e o resultado volta para a tela por um `Handler` da thread principal.
- Não foi usada nenhuma biblioteca de rede (Retrofit, Volley etc.), só `HttpURLConnection` e `org.json` que já vêm no Android.

## WebService

Foi usado o WebService disponibilizado pelo professor (PHP + MySQL):

`https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`

As partidas deste jogo usam o campo **grupo = `cacador-de-cores`**, assim o histórico só mostra as partidas do Caçador de Cores.

**POST** (ao fim de cada partida) — `Content-Type: application/json`

```json
{
  "jogador": "Maria Clara",
  "grupo": "cacador-de-cores",
  "data": "2026-12-09",
  "pontuacao": 480,
  "duracao": 47,
  "recorde": true
}
```

**GET** últimas 10: `...jogadas.php?grupo=cacador-de-cores&limite=10`

**GET** ranking: `...jogadas.php?grupo=cacador-de-cores&limite=500` → o app ordena por pontuação
(empate: menor duração na frente) e pega os 10 primeiros, porque a API devolve ordenado por data.

Resposta do GET:

```json
{
  "sucesso": true,
  "jogadas": [
    {"id": 80, "jogador": "Maria Clara", "grupo": "cacador-de-cores",
     "data": "2026-12-09", "pontuacao": 480, "duracao": 47}
  ]
}
```

Obs.: a tabela do servidor guarda jogador, grupo, data, pontuação e duração. O campo `recorde` é enviado no JSON
e o recorde fica salvo no aparelho (SharedPreferences), que é o que aparece na tela inicial.

Todas as requisições e respostas aparecem no **Logcat** com a tag `WebService` (dá pra filtrar por ela no Android Studio).

### Sem internet

- O jogo funciona normalmente, porque nada da partida depende da rede.
- Se o POST falhar, aparece um aviso e a partida vai para uma fila no SharedPreferences. Ela é reenviada
  quando a próxima partida for enviada com sucesso ou quando a tela inicial for aberta de novo.
- No histórico aparece a mensagem de erro de conexão com o botão "Tentar novamente".

## Como rodar

1. Abrir o Android Studio → **File > Open** → selecionar a pasta `CacadorDeCores`.
2. Esperar o Gradle sincronizar (precisa de internet na primeira vez).
3. Escolher um emulador ou celular e clicar em **Run ▶**.

Ou instalar direto o APK `CacadorDeCores.apk` (está na pasta de entrega) no celular/emulador.

- minSdk 26 (Android 8.0), targetSdk 34
- Gradle 8.7, Android Gradle Plugin 8.5.2, Java 8 (compatibilidade do código)
- Dependências: `appcompat`, `material` e `recyclerview`
- Permissão: `INTERNET`
