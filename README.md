# JaVoid Bot

![Java](https://img.shields.io/badge/Java-21-orange)
![JDA](https://img.shields.io/badge/JDA-6.7.0-blue)
![Maven](https://img.shields.io/badge/Maven-3.9+-red)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED)
[![License](https://img.shields.io/badge/license-MIT-green)](./LICENSE)

## Table of Contents

- [About](#about)
- [Requirements](#requirements)
- [Getting Started](#getting-started)
    - [1. Configure your environment](#1-configure-your-environment)
    - [2. Build and run](#2-build-and-run)
- [Usage](#usage)

## About

JaVoid is a Discord bot built for the **Void** community server. It greets new members with a
generated welcome card, lets members pick the color of their name through a role panel, and brings a handful of
slash commands with humor (all replies are in Brazilian Portuguese).

Main features:

- **Welcome card:** when a member joins, the bot posts a welcome message in a configured channel together with a
  generated card with the member's avatar and name.
- **Color roles:** `/cor` sends a panel where members choose a color from a select menu. The bot creates the color
  roles automatically (without duplicates) and keeps them right below its own role. Choosing a new color replaces
  the previous one, and a button removes the color entirely.
- **Slash commands:** a set of fun commands, listed in [Usage](#usage).

## Requirements

- Java 21+ (or Docker with Docker Compose)
- A Discord bot token
- Make (optional)

The project ships with the Maven Wrapper, so a global Maven installation is not required.

The bot needs the **Server Members Intent** enabled in the Discord Developer Portal (Bot → Privileged Gateway
Intents) and, in the server, the **Manage Roles** permission (color roles) and **Manage Messages** / **Read Message
History** (`/limpar`).

> For the colors to be applied over every other role, the bot's role must sit **above** any role that has a color
> (e.g. an admin role). Discord only lets a bot move roles that are below its own highest role.

### Make targets

| Command                | Description                                                                                                 |
|------------------------|-------------------------------------------------------------------------------------------------------------|
| `make help`            | Show all available commands                                                                                 |
| `make env`             | Create `.env` from `.env.example` if missing                                                                |
| `make build`           | Clean and build the executable JAR                                                                          |
| `make compile`         | Compile the project                                                                                         |
| `make verify`          | Run Maven verification                                                                                      |
| `make clean`           | Clean Maven build artifacts                                                                                 |
| `make run`             | Build and run the bot locally                                                                               |
| `make dev`             | Create `.env` if missing, then build and start the containers in the background                             |
| `make down`            | Stop and remove the containers                                                                              |
| `make logs`            | Follow the container logs                                                                                   |
| `make discloud`        | Package the JAR + `discloud.config` into `discloud.zip`                                                     |
| `make discloud-upload` | Check `DISCLOUD_TOKEN` and `DISCLOUD_APP_ID`, build the JAR, package `discloud.zip` and send it to Discloud |
| `make format`          | Format the code with Spotless                                                                               |
| `make format-check`    | Check formatting without changing files                                                                     |
| `make hooks`           | Install the git hooks (`core.hooksPath` → `.githooks`)                                                      |

> Make is native on Linux and macOS. On Windows, use WSL or the Maven Wrapper commands shown below.

## Getting Started

### 1. Configure your environment

Create a `.env` file in the project root (or run `make env`) based on `.env.example`:

```bash
cp .env.example .env
```

| Variable             | Required | Description                                                                                         |
|----------------------|----------|-----------------------------------------------------------------------------------------------------|
| `DISCORD_TOKEN`      | Yes      | Your Discord bot token                                                                              |
| `WELCOME_CHANNEL_ID` | Yes      | ID of the text channel where welcome messages are sent                                              |
| `GEMINI_API_KEY`     | No       | API key from [Google AI Studio](https://aistudio.google.com/). Without it, `/resumo` is unavailable |
| `GEMINI_MODEL`       | No       | Gemini model used by `/resumo` (default: `gemini-3.5-flash-lite`)                                   |
| `TMDB_API_KEY`       | No       | API key from [TMDB](https://www.themoviedb.org/settings/api). Without it, `/filmes` is unavailable  |

Variables set in the system environment take precedence over the ones in `.env`. The bot refuses to start if a
required variable is missing or blank.

### 2. Build and run

**Local with Make (Linux/macOS):**

```bash
make run
```

**Local without Make:**

```bash
# Linux/macOS
./mvnw clean package
java -jar target/javoid-bot.jar

# Windows
mvnw.cmd clean package
java -jar target\javoid-bot.jar
```

**Docker:**

```bash
make dev
```

Without Make: `docker compose up --build -d` (stop with `docker compose down`).

**Discloud:**

```bash
make discloud
```

Then upload the generated `discloud.zip` to Discloud and set the environment variables there.

To update an existing Discloud app straight from the terminal, export your API token and app ID, then run the upload:

```bash
export DISCLOUD_TOKEN=<your-discloud-api-token>
export DISCLOUD_APP_ID=<your-app-id>
make discloud-upload
```

`make discloud-upload` checks both variables first, then builds the JAR, packages `discloud.zip` and sends it.

## Usage

Slash commands are registered globally when the bot starts.

| Command                                                          | Description                                                                                                                                    |
|------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| `/ajuda`                                                         | Lists the available commands                                                                                                                   |
| `/ping`                                                          | Replies with PONG!                                                                                                                             |
| `/cor`                                                           | Sends the color panel to choose or remove your name color                                                                                      |
| `/limpar [amount]`                                               | Removes the latest messages from the channel (server only, requires Manage Messages)                                                           |
| `/vagas <cargo> [cidade] [estado] [modalidade] [contrato] [pcd]` | Searches the latest 5 job openings on Gupy and sends them as an ephemeral message                                                              |
| `/filmes <titulo>`                                               | Searches a movie or series on TMDB (title in Portuguese or English) and sends an embed with title, summary, release year and poster            |
| `/resumo`                                                        | Summarizes the last 150 messages of the channel in 5–6 lines (requires the **Message Content** intent enabled in the Discord Developer Portal) |
| `/salve`                                                         | Greets you with good morning/afternoon/evening (São Paulo time) plus a random message                                                          |
| `/desmotivacional`                                               | Your daily dose of discouragement                                                                                                              |
| `/reclamar`                                                      | Complaints only, no solutions                                                                                                                  |
| `/memes <meme>`                                                  | Sends a meme chosen from a list.                                                                                                               |

## Code Style and Git Hooks

Formatting is enforced by [Spotless](https://github.com/diffplug/spotless) with Palantir Java Format.

```bash
./mvnw spotless:apply   # format
./mvnw spotless:check   # verify only
```

The hooks live in `.githooks/` and are enabled automatically (`git config core.hooksPath .githooks`) the first time
Maven runs inside a git checkout (`./mvnw initialize`, or `make hooks`).

- **`pre-commit`**: runs `spotless:check` when Java/POM files are staged.
- **`pre-push`**: runs `spotless:check` and `./mvnw verify` for the whole project.

Bypass in exceptional cases with `--no-verify`, or disable the automatic setup with `-Dskip.git.hooks=true`.

## License

This project is licensed under the [MIT License](./LICENSE).
