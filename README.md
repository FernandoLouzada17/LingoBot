# 🤖 LingoBot — Tutor de Inglês Interativo com IA

Aplicativo Android nativo desenvolvido em **Kotlin** e **Jetpack Compose** que combina trilha gamificada de aprendizado (estilo Duolingo) com um mascote robô animado em palco interativo (estilo Buddy.ai) e tutoria inteligente via **Google Gemini**.

[![Download APK](https://img.shields.io/badge/Download-APK%20Android-38BDF8?style=for-the-badge&logo=android&logoColor=white)](https://github.com/FernandoLouzada17/LingoBot/releases/latest)

---

## ✨ Funcionalidades

* **🎮 Aprenda Antes de Escrever:** cada fase segue uma progressão didática completa — Cartões de Aula com pronúncia, Jogo dos Pares, Quiz Rápido, Montagem de Frases em Blocos, Completar Palavra e Desafio de Escrita no final.
* **🔁 Sistema de Domínio Obrigatório:** questões erradas retornam automaticamente para o final da fase como *Revisão de Erro* até o aluno acertar 100% e liberar o próximo nível.
* **🤖 Robô Interativo em Canvas (60 fps):** mascote articulado com propulsor, piscada natural, boca sincronizada com a fala, patrulha livre pelo palco, reação ao toque na tela, giro 360° com confetes ao acertar e acompanhamento enquanto o usuário digita.
* **🌌 8 Mundos Futuristas Animados:** cada fase possui seu próprio cenário sci-fi em tela cheia (*Estação Orbital*, *Bio-Domo Solar*, *Floresta Biônica*, *Metrópole Neon*, *Galáxia Quântica*, *Base Submarina*, *Núcleo Cristal* e *Horizonte Estelar*).
* **🗣️ Voz Híbrida do Robô (IA + Motor Rápido Local):** síntese neural via **Gemini TTS** em streaming com cache em disco + motor local com filtro DSP customizado no `AudioTrack` (~100 ms) para resposta instantânea, sem travar por limite de cota (`429`) e sem cair na voz padrão do sistema.
* **💬 Chat IA Livre (A1 a C1):** conversação aberta por texto ou microfone (`SpeechRecognizer`) com explicações em português, foco prático em inglês e correção gramatical em tempo real.
* **🔑 Configuração de Chave IA no Próprio App:** permite testar a trilha e a voz do robô imediatamente em **Modo Demo**, ou colar sua própria chave gratuita do Google AI Studio na aba **Chave IA** para desbloquear todos os recursos de IA com segurança.

---

## 📲 Como Baixar e Testar no Android

1. Acesse a aba **[Releases](https://github.com/FernandoLouzada17/LingoBot/releases/latest)** deste repositório.
2. Baixe o arquivo **`LingoBot-v1.0.0.apk`** no seu celular Android.
3. Toque no arquivo baixado e autorize a opção **"Instalar apps desconhecidos"** caso o Android solicite.

### 🔓 Modo Demo vs. Modo IA Completo
* **Funciona na hora (sem chave):** a **Trilha de Fases**, os jogos interativos, os **8 cenários futuristas** e a voz do **Robô Rápido** já funcionam assim que você abre o app.
* **Para ativar o Chat IA, fases dinâmicas e voz neural:**
  1. Toque na aba **Chave IA** na barra inferior do aplicativo.
  2. Toque em **"Gerar chave gratuita no Google AI Studio"** (ou acesse [aistudio.google.com/apikey](https://aistudio.google.com/apikey)).
  3. Cole a sua chave no campo `GEMINI_API_KEY` e toque em **Salvar**.

> 🔒 **Privacidade e Segurança:** o APK público não contém nenhuma chave embutida. A chave informada fica armazenada exclusivamente no seu aparelho (`SharedPreferences`) e é enviada apenas diretamente para a API oficial do Google Gemini.

---

## 🛠️ Tecnologias Utilizadas

* **Linguagem:** Kotlin
* **Interface e Animações:** Jetpack Compose, Material 3, Custom Canvas API
* **Inteligência Artificial:** Google Gemini API (`generateContent` + `streamGenerateContent` SSE)
* **Áudio e Voz:** `AudioTrack` (PCM 16-bit com filtro DSP robótico customizado), Android `SpeechRecognizer` e `TextToSpeech` local via `synthesizeToFile`
* **Rede e Persistência:** OkHttp, Gson, SharedPreferences

---

## 💻 Como Rodar o Projeto no Android Studio

1. Clone o repositório:
   ```bash
   git clone [https://github.com/FernandoLouzada17/LingoBot.git](https://github.com/FernandoLouzada17/LingoBot.git)
   ```
2. Abra a pasta `LingoBot` no **Android Studio**.
3. *(Opcional)* Para já iniciar com sua chave no modo de desenvolvimento, crie ou edite o arquivo `local.properties` na raiz do projeto:
   ```properties
   GEMINI_API_KEY=SUA_CHAVE_AQUI
   ```
   *(Se deixar em branco, você também pode inserir a chave diretamente pela aba **Chave IA** dentro do aplicativo).*
4. Aguarde a sincronização do Gradle e clique em **Run (▶)** em um dispositivo Android ou emulador.

---

## 👨‍💻 Autor

Desenvolvido por **Fernando Louzada** — [GitHub](https://github.com/FernandoLouzada17)
