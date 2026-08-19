# InsightX — AI Business Intelligence Copilot

Upload your business data (CSV / Excel / PDF) → ask questions in plain English → get
dashboards, "why did this happen" explanations, sales forecasts, and recommendations.

```
"Why did sales drop this month?"   -> root-cause breakdown by product/region + AI explanation
"What will next month's sales be?" -> XGBoost forecast + AI summary
"What's our refund policy?"        -> answered from an uploaded PDF (RAG)
```

## How it's built

Three services, each doing one job:

```
┌─────────────┐        ┌──────────────────┐        ┌────────────────────┐
│  Next.js     │ ─────▶ │  Spring Boot API  │ ─────▶ │  Python ML service  │
│  (frontend)  │ ◀───── │  (backend)        │ ◀───── │  (FastAPI)          │
└─────────────┘        └──────────────────┘        └────────────────────┘
                            │        │
                            ▼        ▼
                       Postgres   LLM API
                       + pgvector  (OpenAI-compatible)
```

- **frontend/** — Next.js. Upload page + dashboard with charts (Recharts) + AI chat box.
- **backend/** — Spring Boot (Java). Parses uploaded files, stores sales data in Postgres,
  does RAG over PDFs using pgvector, and routes chat questions to either the forecast
  model, the root-cause analysis, or the document search.
- **ml-service/** — FastAPI (Python). Does the actual number-crunching:
  - `forecast.py` — XGBoost regression with lag features for sales forecasting
  - `anomaly.py` — z-score based anomaly detection on the revenue time series
  - `root_cause.py` — compares current vs. previous period by product/region to find
    what's actually driving a change

The backend never does the ML itself — it just fetches the relevant numbers from
Postgres, sends them to the ML service, and hands the result to the LLM to be explained
in plain English.

## Project layout

```
insightx/
├── backend/          Spring Boot API (Java 17, Maven)
├── ml-service/        FastAPI ML microservice (Python)
├── frontend/          Next.js app
├── data/               sample_sales_data.csv - test data, 240 rows across 5 products / 4 regions
├── docker-compose.yml
└── .env.example
```

## Running it locally

### Option A — Docker (easiest)

```bash
cp .env.example .env
# edit .env and add your LLM_API_KEY

docker-compose up --build
```

- Frontend: http://localhost:3000
- Backend API: http://localhost:8080
- ML service: http://localhost:8000

### Option B — run each service by hand (better for development)

**1. Postgres with pgvector**
```bash
docker run -d --name insightx-postgres -p 5432:5432 \
  -e POSTGRES_DB=insightx -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres \
  pgvector/pgvector:pg16
```

**2. ML service**
```bash
cd ml-service
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

**3. Backend**
```bash
cd backend
export LLM_API_KEY=sk-...
mvn spring-boot:run
```

**4. Frontend**
```bash
cd frontend
cp .env.local.example .env.local
npm install
npm run dev
```

Then open http://localhost:3000, upload `data/sample_sales_data.csv`, go to the
Dashboard, and try asking:
- "Why did revenue drop in November?"
- "What will next month's sales look like?"

## Configuration

All config is via environment variables (see `.env.example` and
`backend/src/main/resources/application.properties`):

| Variable | Purpose |
|---|---|
| `LLM_API_KEY` | API key for your LLM provider |
| `LLM_API_URL` | Chat completions endpoint (defaults to OpenAI's) |
| `LLM_EMBEDDING_URL` | Embeddings endpoint, used for RAG over PDFs |
| `LLM_MODEL` / `LLM_EMBEDDING_MODEL` | Model names |
| `ML_SERVICE_URL` | Where the backend finds the Python ML service |

`LLMService.java` is written against the OpenAI-style chat completions format, which
most providers (OpenAI, Azure OpenAI, self-hosted via vLLM/Ollama) speak. To use
Anthropic's Claude API instead, point `LLM_API_URL` at
`https://api.anthropic.com/v1/messages` and adjust the request/response shape in
`LLMService.ask()` — the messages format is slightly different.

## Deploying to Google Cloud (Cloud Run + Cloud SQL)

This deploys all 3 services to Cloud Run and the database to Cloud SQL. Run these from
the project root, in a terminal with `gcloud` installed and authenticated
(`gcloud init` first if you haven't).

```bash
# ---- 0. project setup ----
export PROJECT_ID=your-gcp-project-id
export REGION=us-central1
gcloud config set project $PROJECT_ID

gcloud services enable run.googleapis.com sqladmin.googleapis.com \
  artifactregistry.googleapis.com secretmanager.googleapis.com cloudbuild.googleapis.com

gcloud artifacts repositories create insightx --repository-format=docker \
  --location=$REGION

# ---- 1. database: Cloud SQL for Postgres (pgvector is supported natively on PG 15+) ----
gcloud sql instances create insightx-db \
  --database-version=POSTGRES_15 \
  --tier=db-f1-micro \
  --region=$REGION \
  --root-password=Sandesh

gcloud sql databases create insightx --instance=insightx-db

# note the connection name, you'll need it below - looks like:
# your-project:us-central1:insightx-db
gcloud sql instances describe insightx-db --format="value(connectionName)"

# ---- 2. secrets ----
echo -n "your-llm-api-key" | gcloud secrets create llm-api-key --data-file=-
echo -n "Sandesh" | gcloud secrets create db-password --data-file=-

# ---- 3. build & push images (Cloud Build - no local Docker needed) ----
gcloud builds submit ml-service --tag $REGION-docker.pkg.dev/$PROJECT_ID/insightx/ml-service
gcloud builds submit backend --tag $REGION-docker.pkg.dev/$PROJECT_ID/insightx/backend

# ---- 4. deploy ml-service first (backend depends on its URL) ----
gcloud run deploy insightx-ml \
  --image=$REGION-docker.pkg.dev/$PROJECT_ID/insightx/ml-service \
  --region=$REGION --allow-unauthenticated

export ML_URL=$(gcloud run services describe insightx-ml --region=$REGION --format="value(status.url)")

# ---- 5. deploy backend, connected to Cloud SQL via unix socket ----
export CONNECTION_NAME=$(gcloud sql instances describe insightx-db --format="value(connectionName)")

gcloud run deploy insightx-backend \
  --image=$REGION-docker.pkg.dev/$PROJECT_ID/insightx/backend \
  --region=$REGION --allow-unauthenticated \
  --add-cloudsql-instances=$CONNECTION_NAME \
  --set-env-vars="SPRING_DATASOURCE_URL=jdbc:postgresql:///insightx?cloudSqlInstance=$CONNECTION_NAME&socketFactory=com.google.cloud.sql.postgres.SocketFactory&user=postgres" \
  --set-env-vars="ML_SERVICE_URL=$ML_URL" \
  --set-secrets="SPRING_DATASOURCE_PASSWORD=db-password:latest,LLM_API_KEY=llm-api-key:latest"

export BACKEND_URL=$(gcloud run services describe insightx-backend --region=$REGION --format="value(status.url)")

# ---- 6. build the frontend WITH the backend URL baked in, then deploy ----
gcloud builds submit frontend \
  --tag $REGION-docker.pkg.dev/$PROJECT_ID/insightx/frontend \
  --substitutions=_API_URL=$BACKEND_URL \
  --config=- <<EOF
steps:
  - name: gcr.io/cloud-builders/docker
    args: ['build', '--build-arg', 'NEXT_PUBLIC_API_URL=\${_API_URL}', '-t', '$REGION-docker.pkg.dev/$PROJECT_ID/insightx/frontend', '.']
images: ['$REGION-docker.pkg.dev/$PROJECT_ID/insightx/frontend']
EOF

gcloud run deploy insightx-frontend \
  --image=$REGION-docker.pkg.dev/$PROJECT_ID/insightx/frontend \
  --region=$REGION --allow-unauthenticated
```

Open the URL printed by the last command — that's your live frontend.

**Why the backend connects the way it does**: `pom.xml` includes
`com.google.cloud.sql:postgres-socket-factory`, which lets the JDBC driver talk to
Cloud SQL over a secure unix socket (mounted automatically by
`--add-cloudsql-instances`) instead of a plain TCP connection — no IP allowlisting or
manual SSL certs needed. `application.properties` reads the datasource URL/user/password
from env vars, so the socket-factory URL above overrides the local default without
touching code.

**Why the frontend is built the way it is**: Next.js inlines `NEXT_PUBLIC_*` variables
into the JS bundle at build time, not read at runtime — so the backend's Cloud Run URL
has to be known and passed as a `--build-arg` *before* the frontend image is built,
which is why step 6 deploys the backend first, then builds the frontend.

## Deploying to AWS

This is a straightforward 3-tier deployment:

- **Database**: RDS for PostgreSQL, with the `pgvector` extension enabled (RDS supports
  it natively — just run `CREATE EXTENSION vector;`, which `schema.sql` already does
  automatically on backend startup).
- **Backend + ML service**: package each as a Docker image (Dockerfiles are already in
  `backend/` and `ml-service/`) and run them on ECS Fargate, behind an Application Load
  Balancer. Two small services, each with their own task definition.
- **Frontend**: either ECS Fargate alongside the others, or a static/SSR host like
  Amplify Hosting / Vercel, pointed at the backend's ALB URL via `NEXT_PUBLIC_API_URL`.
- **File uploads**: for production, swap the in-memory multipart handling for direct
  upload to S3 first, then have the backend read from there — avoids holding large
  files in request memory.
- **Secrets**: store `LLM_API_KEY` and DB credentials in AWS Secrets Manager, injected
  into the ECS task definitions as environment variables.

## Notes on the current implementation (things to harden before production)

This is a working end-to-end build, not a production-hardened one. A few known
shortcuts, so nothing here is a surprise later:

- No authentication/authorization — anyone hitting the API can upload files or query
  data. Add Spring Security + JWT (or your auth provider of choice) before exposing
  this publicly.
- CSV/Excel column matching is name-based and best-effort (`parseCsv`/`parseExcel` in
  `FileParserService`) — very different spreadsheet layouts may need extra mapping
  logic.
- The RAG search in `RagService` is a plain brute-force `ORDER BY embedding <=> ?`
  query — fine for the volume of documents a small business would upload, but add an
  `ivfflat`/`hnsw` index in `schema.sql` if the document count grows large.
- `npm audit` will flag some Next.js/axios advisories tied to features this app
  doesn't use (App Router RSC, custom servers, etc.) — worth a quick `npm audit fix`
  pass before shipping.
