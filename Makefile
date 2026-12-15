.DEFAULT_GOAL := help

JAR     := target/javoid-bot.jar
MVN ?= ./mvnw
DISCLOUD_ZIP := discloud.zip
DISCLOUD_API := https://api.discloud.app/v2

.PHONY: help env format format-check hooks build compile verify clean run dev down logs discloud discloud-upload check-discloud

help: ## Show available targets
	@awk 'BEGIN {FS = ":.*## "} /^[a-zA-Z_-]+:.*## / {printf "  \033[36m%-10s\033[0m %s\n", $$1, $$2}' $(MAKEFILE_LIST)

env: ## Create .env from .env.example if missing
	@test -f .env || cp .env.example .env

format: ## Format the code with Spotless
	$(MVN) spotless:apply

format-check: ## Check code formatting without changing files
	$(MVN) spotless:check

hooks: ## Install the git hooks (core.hooksPath -> .githooks)
	$(MVN) -q initialize

build: ## Clean and build the executable JAR
	$(MVN) clean package

compile: ## Compile the project
	$(MVN) compile

verify: ## Run Maven verification
	$(MVN) verify

clean: ## Clean Maven build artifacts
	$(MVN) clean

run: build ## Build and run the bot locally
	java -jar $(JAR)

dev: env ## Create .env if missing, then build and start containers in the background
	docker compose up --build -d

down: ## Stop and remove containers
	docker compose down

logs: ## Follow container logs
	docker compose logs -f

discloud: build ## Package JAR + discloud.config into discloud.zip for upload
	@rm -f $(DISCLOUD_ZIP)
	zip -j $(DISCLOUD_ZIP) $(JAR) discloud.config
	@echo "Created $(DISCLOUD_ZIP):"
	@unzip -l $(DISCLOUD_ZIP)

check-discloud:
	@test -n "$$DISCLOUD_TOKEN" || { echo "DISCLOUD_TOKEN is not set."; exit 1; }
	@test -n "$$DISCLOUD_APP_ID" || { echo "DISCLOUD_APP_ID is not set."; exit 1; }

discloud-upload: check-discloud discloud ## Build and send discloud.zip to Discloud (needs DISCLOUD_TOKEN and DISCLOUD_APP_ID)
	@printf 'api-token: %s' "$$DISCLOUD_TOKEN" | curl --fail-with-body -sS -X PUT \
		-H @- \
		-F "file=@$(DISCLOUD_ZIP)" \
		"$(DISCLOUD_API)/app/$$DISCLOUD_APP_ID/commit"
	@echo
