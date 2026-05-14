# Automated Documentation Microservice

End-to-end Spring Boot microservice that:
- Clones a GitHub repo or accepts a ZIP upload
- Parses Spring Boot controllers and methods
- Generates REST endpoint summaries + external call inventory
- Produces Mermaid/PlantUML diagrams
- Optionally calls an LLM (e.g., StarCoder2) for a project summary
- Packages results into a ZIP and can email it
- Supports evaluation against a golden set

## Run

```bash
./gradlew bootRun
```

## Analyze a Repo

```bash
curl -X POST "http://localhost:8080/api/docs/analyze" \
  -F githubUrl=https://github.com/your-org/your-repo \
  -F includeLlm=true \
  -F includeDiagrams=true \
  -F email=you@example.com
```

## Analyze a ZIP Upload

```bash
curl -X POST "http://localhost:8080/api/docs/analyze" \
  -F archive=@/path/to/source.zip \
  -F projectName=MyService
```

## Check Job Status

```bash
curl "http://localhost:8080/api/docs/jobs/{jobId}"
```

## Download Result

```bash
curl -O -J "http://localhost:8080/api/docs/jobs/{jobId}/download"
```

## Configuration

Environment variables (see `src/main/resources/application.yml`):
- `LLM_ENDPOINT_URL`, `LLM_API_KEY`, `LLM_MODEL`
- `LLM_PROVIDER` (`generic` | `gemini` | `disabled`)
- `AUTODOC_WORKDIR`
- `AUTODOC_EMAIL_ENABLED`, `SMTP_HOST`, `SMTP_USERNAME`, `SMTP_PASSWORD`

## Gemini Setup

Use Google AI Studio endpoint format and set:
- `LLM_PROVIDER=gemini`
- `LLM_ENDPOINT_URL=https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent`
- `LLM_API_KEY=YOUR_KEY`

## Evaluation (Improvement)

Place a golden set at `.autodoc/golden.json` inside the repo:

```json
{
  "endpoints": [
    {"method": "GET", "path": "/api/health"}
  ]
}
```

The analysis result will include precision/recall metrics.
