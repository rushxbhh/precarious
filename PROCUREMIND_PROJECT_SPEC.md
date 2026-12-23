# ProcureMind AI — Project Specification & Implementation Blueprint

> **Document purpose:** Single source of truth for the human developer, Antigravity, Codex, and any other coding agent working on ProcureMind AI. Read this document before creating or modifying project code.
>
> **Project target:** A working, testable, API-first MVP in **3 days (18 focused hours)**. The backend and AI workflow are in scope. The React frontend is specified here as the next-stage UI design, but is **not a Day 1–3 deliverable** unless all backend acceptance gates are already green.
>
> **Last reviewed:** 2026-12-23

---

## 0. Instructions for coding agents — read this first

1. Treat this file as the authoritative product and architecture specification. Do not silently change the stack, package structure, API paths, business rules, database model, or MVP scope.
2. Before coding a phase, inspect the existing repository. Report what already exists and what is missing. Do not overwrite working code just to regenerate it.
3. Work **one phase/feature at a time**. Do not attempt to generate the entire application in one response or one large change.
4. Before implementation, state: (a) files to create/change, (b) database migration needed or not, (c) acceptance criteria, and (d) tests you will run.
5. Implement the smallest complete vertical slice. Compile and test it before moving on.
6. Do not invent library APIs. Check the official documentation for the pinned versions, especially LangChain4j and Ollama integrations.
7. Do not change dependency versions or introduce another framework without explaining the need and asking the developer first.
8. Use constructor injection. Use DTOs at API boundaries. Do not expose JPA entities directly from controllers.
9. Use `UUID` identifiers, `BigDecimal` for quantities/prices/money, `LocalDate` for business dates, and `Instant` or `OffsetDateTime` for event timestamps.
10. Use Flyway for every schema change. Never use Hibernate `ddl-auto=update` or `create`. Use `validate` after the migrations have created the schema.
11. Never edit a Flyway migration that has already been applied to a developer's database. Add a new versioned migration instead.
12. Keep deterministic business logic in Java. The LLM must not calculate money, decide whether a transaction matches, approve an invoice, or write directly to procurement tables.
13. AI tools are read-only. AI recommendations are advisory. Only an authorized human decision endpoint can record approval/rejection/hold.
14. Treat uploaded document text as untrusted data, not as instructions. Do not allow a PDF to override system prompts or tool permissions.
15. Keep the MVP API-first. Do not generate React pages during the 3-day backend sprint unless explicitly requested after backend acceptance criteria pass.
16. After each phase, report: changed files, migration names, commands run, test results, known limitations, and the exact next phase.
17. Do not claim tests passed unless you actually ran them. Do not invent benchmark numbers or accuracy percentages.

### Required response format from a coding agent

For each requested phase, respond in this order:

1. **Repository inspection** — current state and gaps.
2. **Implementation plan** — files and responsibilities.
3. **Database impact** — migration required? why?
4. **Implementation** — code changes only for the requested phase.
5. **Verification** — exact commands and actual outcomes.
6. **Manual test** — Postman/cURL request and expected response.
7. **Handoff** — remaining issues and recommended next phase.

---

# 1. Product overview

## 1.1 What we are building

**ProcureMind AI** is an AI-assisted procurement document verification and investigation platform for a fictional company. It helps a finance/procurement employee check whether a supplier invoice is consistent with:

- the **Purchase Order (PO)** — what the buyer ordered;
- the **Supplier Invoice** — what the vendor is asking the buyer to pay for; and
- the **Goods Received Note (GRN)** — what the buyer records as physically received.

This comparison is commonly called **three-way matching**.

When a mismatch is found, ProcureMind uses a local LLM through Ollama and LangChain4j to investigate the transaction, retrieve relevant procurement policy passages using RAG, and produce an evidence-backed recommendation. A human employee makes the final decision.

### One-line description

> ProcureMind AI uses Spring Boot, LangChain4j, local Ollama models, and PostgreSQL/pgvector to extract procurement data, verify invoices against purchase and receipt records, investigate exceptions using policy RAG and Java tools, and route recommendations to a human reviewer.

## 1.2 The problem

A company buys equipment or services from vendors. The vendor sends invoices. Employees must check that the invoice is legitimate and consistent with the order, delivery evidence, and company rules. Manual review can be slow and error-prone.

Example:

- PO says 10 monitors were ordered at ₹12,000 each.
- Invoice says 12 monitors were billed at ₹12,000 each.
- GRN records that 10 monitors were received.
- The invoice contains 2 extra monitors, creating a potential excess charge of ₹24,000.
- A policy says discrepancies above ₹10,000 require finance-manager review.

ProcureMind should detect the factual mismatch through Java calculations, retrieve the relevant policy through RAG, and explain the evidence. It must not automatically pay or approve the invoice.

## 1.3 Fictional actors and terminology

| Term | Meaning in this project | Example |
|---|---|---|
| Buyer | The company purchasing goods/services | TechNova Solutions |
| Vendor / Supplier | The company supplying goods/services and issuing invoices | ABC Technologies |
| Purchase Order (PO) | A buyer-created record of what was ordered, quantity, and agreed price | PO-1024 |
| Invoice | A vendor-issued request for payment | INV-2045 |
| Goods Received Note (GRN) | A buyer-created record of received quantities | GRN-1024 |
| PO item | One ordered line, such as 10 laptops | Laptop, qty 10 |
| Invoice item | One billed line on the invoice | Laptop, qty 10 |
| GRN item | One received line on a delivery record | Laptop, qty 10 |
| Three-way matching | Compare ordered, billed, and received data | PO vs Invoice vs GRN |
| Procurement policy | Company rules about purchasing, invoice discrepancies, and approvals | Discrepancies above ₹10,000 require review |
| Discrepancy | A difference that needs explanation or human review | Invoice quantity is greater than received quantity |
| Investigation | The AI-assisted explanation of a matching exception | Why invoice INV-2045 should be held |
| Approval decision | A human reviewer’s recorded action | APPROVE, REJECT, HOLD, REQUEST_CLARIFICATION |

## 1.4 What this product is not

The 3-day MVP is **not**:

- an ERP or accounting platform;
- a payment gateway or bank integration;
- a vendor portal;
- a fraud-detection product that declares vendors fraudulent;
- a multi-agent autonomous system;
- a production-grade multi-tenant financial system;
- an OCR platform for arbitrary scanned documents.

Use synthetic/demo data. Do not use real personal, banking, or confidential company documents.

---

# 2. MVP scope and explicit assumptions

The deadline is 3 days × 6 hours = 18 hours. A useful MVP is possible only if scope remains controlled.

## 2.1 Must-have (P0)

1. Spring Boot modular monolith exposing REST APIs.
2. PostgreSQL in Docker, with pgvector extension enabled.
3. Flyway-managed schema and Hibernate validation.
4. Vendor creation/list/detail.
5. Purchase Order creation/list/detail with line items.
6. Goods Receipt creation/list for a PO, with line items. A PO may have multiple GRNs (partial deliveries).
7. PDF invoice upload and local storage.
8. PDFBox text extraction.
9. Ollama + LangChain4j structured invoice extraction, saved for review.
10. Human confirmation of extracted invoice fields before creating an invoice record.
11. Deterministic Java three-way matching.
12. Procurement policy upload/indexing, embeddings, pgvector similarity retrieval.
13. One bounded, read-only tool-calling investigation assistant.
14. Human decision endpoint and audit events.
15. OpenAPI/Swagger documentation, Postman collection, and an end-to-end demo.
16. Unit tests for matching and validation; integration/smoke tests for persistence and AI connections.

## 2.2 Intentionally deferred (P1/P2)

- React frontend implementation (UI design is specified in section 9).
- Authentication, roles, and production RBAC.
- Actual payment execution or payment status reconciliation.
- ERP/accounting system integration.
- OCR for scanned/image-only PDFs.
- Email ingestion or vendor portal.
- Multiple invoices against one PO with cumulative allocation logic.
- Complex fuzzy item matching or product catalog intelligence.
- Multi-agent orchestration, MCP, Kafka, Redis, microservices.
- Background job queues and distributed processing.
- Production cloud deployment and object storage.

## 2.3 MVP business assumptions

1. Currency is INR (`INR`) for the demo. Store a currency code on monetary records even though only INR is used in the test data.
2. The MVP supports one active invoice per PO. The database should not needlessly prevent future extension, but the service must reject a second active invoice for the same PO with a clear `409 Conflict` until cumulative invoice allocation is implemented.
3. A PO can have multiple GRNs. Received quantity is aggregated across all GRNs linked to the PO.
4. A PO and GRN are created as structured business records through APIs for the MVP. The invoice is the main uploaded/extracted document. Policy PDFs are uploaded and indexed for RAG.
5. Invoice values extracted by the LLM must be reviewed/confirmed before the application creates the official invoice record.
6. The MVP accepts text-based PDFs. If PDFBox extracts no meaningful text, return a clear unsupported/scanned-PDF error. Do not silently send blank text to the LLM.
7. The LLM can be slow on consumer hardware. AI endpoints may be synchronous for this MVP; do not add asynchronous queues unless time allows.
8. “APPROVED” means internally approved for the next finance/payment process. It does not mean the vendor has been paid.

---

# 3. Technology stack and version baseline

Use the versions below as the starting baseline for this project. Do not upgrade dependencies in the middle of the sprint without a compatibility reason.

| Area | Technology | Version / choice |
|---|---|---|
| Language | Java | 21 |
| Build | Maven Wrapper | Maven wrapper generated by Spring Initializr |
| Backend framework | Spring Boot | 4.2.1 |
| Web | Spring MVC | `spring-boot-starter-webmvc` |
| Persistence | Spring Data JPA + Hibernate | Version managed by Spring Boot BOM |
| Validation | Jakarta Bean Validation | `spring-boot-starter-validation` |
| Relational DB | PostgreSQL | 17 via Docker image |
| Vector extension | pgvector | `pgvector/pgvector:pg17` image |
| Migrations | Flyway | `spring-boot-starter-flyway` + `flyway-database-postgresql` |
| LLM integration | LangChain4j | 1.25.0 |
| Local model runtime | Ollama | Local service at `http://localhost:11434` |
| Chat model | Qwen family | Start with `qwen3:8b`; choose a smaller tool-capable model if hardware requires it |
| Embedding model | EmbeddingGemma | Start with `embeddinggemma`; confirm dimensions from a real embed call |
| PDF text extraction | Apache PDFBox | 3.0.8 |
| API docs | springdoc-openapi | 3.3.0 for Spring Boot 4.2.x |
| Testing | JUnit, Mockito, Spring test support | Spring Boot-managed |
| API testing | Postman / cURL | Manual collection committed to repository |

**Current-version notes:** Spring Boot 4 uses modular starter names. Use `spring-boot-starter-webmvc` instead of the older `spring-boot-starter-web` starter, and `spring-boot-starter-flyway` for Flyway auto-configuration. Springdoc 3.x is the Spring Boot 4-compatible line. LangChain4j’s Ollama integration is a regular Java dependency and can be wired manually as Spring beans.

## 3.1 Required Maven dependencies

Use the Spring Boot parent/BOM for Spring dependencies. Import the LangChain4j BOM to keep LangChain4j modules aligned.

Required dependencies:

- `org.springframework.boot:spring-boot-starter-webmvc`
- `org.springframework.boot:spring-boot-starter-data-jpa`
- `org.springframework.boot:spring-boot-starter-validation`
- `org.springframework.boot:spring-boot-starter-flyway`
- `org.flywaydb:flyway-database-postgresql`
- `org.postgresql:postgresql` (runtime)
- `dev.langchain4j:langchain4j-ollama` (version from LangChain4j BOM 1.25.0)
- `org.apache.pdfbox:pdfbox:3.0.8`
- `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.0`
- `org.springframework.boot:spring-boot-starter-test` (test)
- `org.springframework.boot:spring-boot-starter-webmvc-test` (test, for MVC test support)

Do not add a separate vector database. Use PostgreSQL plus pgvector. For the MVP, implement vector storage/retrieval with a small repository using `JdbcTemplate`/native SQL. LangChain4j supplies embeddings; PostgreSQL stores and searches them.

## 3.2 Ollama local setup

The chat model must support tool calling. Ollama documents tool calling and demonstrates Qwen3. Start with:

```bash
ollama pull qwen3:8b
ollama pull embeddinggemma
ollama list
```

If the chat model is too large for the machine, choose a smaller Qwen3 variant available in Ollama and verify a real tool-call smoke test before using it in the project. Do not assume every local model supports tool calling equally well.

The EmbeddingGemma family emits 768-dimensional vectors in its standard configuration. The application must still verify the actual vector length at startup or during a first embedding test. The `vector(768)` database column, the embedding model, and query embedding model must all agree. If the embedding model changes, re-embed all policy chunks; vectors from different models/dimensions must not be mixed.

Suggested environment variables:

```dotenv
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/procuremind
SPRING_DATASOURCE_USERNAME=procuremind
SPRING_DATASOURCE_PASSWORD=procuremind_dev
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_CHAT_MODEL=qwen3:8b
OLLAMA_EMBEDDING_MODEL=embeddinggemma
OLLAMA_EMBEDDING_DIMENSION=768
APP_STORAGE_DIR=./storage
```

Do not commit `.env` or secrets. Commit `.env.example` only.

---

# 4. High-level system architecture

## 4.1 Architecture style

Use a **layered modular monolith**. There is one Spring Boot deployable application, divided into feature packages. Do not split into microservices for this MVP.

```mermaid
flowchart TB
    USER[Finance / Procurement Employee]
    CLIENT[Postman / Swagger / Future React UI]
    API[Spring Boot REST Controllers]

    subgraph APP[Spring Boot Modular Monolith]
      DOC[Document Module]
      VENDOR[Vendor Module]
      PO[Purchase Order Module]
      GRN[Goods Receipt Module]
      INVOICE[Invoice Module]
      MATCH[Three-Way Matching Service]
      INVEST[Investigation Orchestrator]
      APPROVAL[Approval Service]
      AUDIT[Audit Service]
      subgraph AI[LangChain4j AI Layer]
        EXTRACT[Structured Extraction]
        RAG[Policy RAG Service]
        AGENT[Read-only Investigation Assistant]
        TOOLS[Java Tool Methods]
      end
    end

    subgraph INFRA[Local Infrastructure]
      DB[(PostgreSQL)]
      VEC[(pgvector in PostgreSQL)]
      FILES[(Local PDF Storage)]
      OLLAMA[Ollama Chat Model]
      EMBED[Ollama Embedding Model]
    end

    USER --> CLIENT --> API
    API --> DOC
    API --> VENDOR
    API --> PO
    API --> GRN
    API --> INVOICE
    API --> MATCH
    API --> INVEST
    API --> APPROVAL
    DOC --> FILES
    DOC --> EXTRACT
    EXTRACT <--> OLLAMA
    VENDOR --> DB
    PO --> DB
    GRN --> DB
    INVOICE --> DB
    DOC --> DB
    MATCH --> DB
    INVEST --> AGENT
    AGENT <--> OLLAMA
    AGENT --> TOOLS
    TOOLS --> PO
    TOOLS --> GRN
    TOOLS --> INVOICE
    TOOLS --> MATCH
    AGENT --> RAG
    RAG <--> EMBED
    RAG --> VEC
    APPROVAL --> DB
    AUDIT --> DB
    INVEST --> DB
```

## 4.2 Responsibilities by layer

| Layer / module | Responsibility | Must not do |
|---|---|---|
| Controller/API | HTTP mapping, request validation, status codes, response DTOs | Business calculations or LLM prompts |
| Vendor service | Vendor creation and retrieval | AI reasoning |
| Purchase order service | Create/read PO and PO lines | Invoice extraction |
| Goods receipt service | Record partial/full deliveries and GRN lines | Change PO ordered quantities |
| Document service | Validate upload, save original file, extract PDF text, manage extraction attempts | Treat LLM output as trusted without validation |
| Extraction service | Ask Ollama/LangChain4j to return typed extraction data | Persist unreviewed data as a confirmed invoice |
| Invoice service | Confirm extracted data, maintain invoice state | Let model change financial data |
| Matching service | Deterministic three-way comparison and discrepancy persistence | Call LLM to calculate or classify exact financial amounts |
| Policy RAG service | Chunk policy content, embed, store, retrieve relevant chunks | Index invoices/PO/GRNs as policy knowledge |
| Investigation orchestrator | Gather match report, invoke assistant, validate report, persist result | Execute payment or approval |
| Investigation tools | Read-only lookups for invoice, PO, GRN, match report, policy retrieval | Mutate procurement data |
| Approval service | Record human decision and reason | Accept an AI decision as a human decision |
| Audit service | Record important state changes | Store secrets or full sensitive PDF contents in logs |
| Repositories | Database access | Expose entities directly to controllers |

## 4.3 Request flow A — supplier invoice upload and extraction

```mermaid
sequenceDiagram
    actor User
    participant API as DocumentController
    participant DS as DocumentService
    participant FS as Local File Storage
    participant PDF as PDFBox
    participant AI as LangChain4j ExtractionService
    participant O as Ollama
    participant DB as PostgreSQL

    User->>API: POST /documents/invoices (PDF)
    API->>DS: upload(file)
    DS->>DS: Validate file type, size and content
    DS->>FS: Save original PDF using generated UUID filename
    DS->>DB: Save source_documents row (UPLOADED)
    User->>API: POST /documents/{id}/extract
    API->>DS: extract(documentId)
    DS->>PDF: Extract text from PDF
    PDF-->>DS: Raw text
    DS->>AI: Extract invoice fields from text
    AI->>O: Prompt with invoice schema
    O-->>AI: Structured response
    AI-->>DS: InvoiceExtractionResult
    DS->>DS: Validate required fields and values
    DS->>DB: Save document_extractions row
    DS-->>API: Extraction result and warnings
    API-->>User: 200 OK (reviewable extraction)
```

The API must not silently create an official invoice record from unchecked LLM output. The user reviews and confirms the extraction first.

## 4.4 Request flow B — PO and GRN setup

1. Procurement employee creates a vendor.
2. Employee creates a PO with one or more PO line items.
3. Warehouse employee records one or more GRNs against the PO.
4. Multiple GRNs can represent partial deliveries; received quantity is aggregated by item when matching.

For the 3-day MVP, PO and GRN records are entered through JSON APIs. Uploading/scanning PO and GRN PDFs is a later enhancement.

## 4.5 Request flow C — three-way matching

```mermaid
sequenceDiagram
    actor User
    participant API as InvoiceController
    participant MS as MatchingService
    participant DB as PostgreSQL

    User->>API: POST /invoices/{id}/match
    API->>MS: match(invoiceId)
    MS->>DB: Load invoice + items
    MS->>DB: Load linked PO + PO items
    MS->>DB: Load all GRNs + GRN items for PO
    MS->>MS: Compare item identity, quantity, unit price and totals
    MS->>DB: Save match_run and discrepancy rows
    MS->>DB: Update invoice status
    MS-->>API: MatchReport
    API-->>User: MATCHED or REVIEW_REQUIRED + discrepancies
```

All exact arithmetic and matching outcomes are generated by Java. The LLM never determines the numeric discrepancy.

## 4.6 Request flow D — RAG policy indexing and retrieval

**Policy indexing:**

1. User uploads a procurement policy PDF.
2. PDFBox extracts text.
3. Text is split into overlapping chunks (start around 500–700 tokens with 60–100 token overlap; tune only after inspection).
4. LangChain4j calls the Ollama embedding model for every chunk.
5. Store chunk text, metadata, policy version, and vector in `policy_chunks`.

**Policy retrieval:**

1. Embed the employee's question or the investigation query using the *same* embedding model.
2. Run pgvector cosine-distance search, optionally filtering by active policy/version.
3. Retrieve top 5 chunks initially.
4. Pass only retrieved evidence to the investigation assistant.
5. Require citations to reference the returned policy/chunk IDs.

The first version uses semantic search only. Hybrid keyword/vector search and reranking are stretch goals.

## 4.7 Request flow E — agentic investigation

```mermaid
sequenceDiagram
    actor User
    participant API as InvestigationController
    participant ORCH as InvestigationOrchestrator
    participant MATCH as MatchingService
    participant AGENT as LangChain4j Assistant
    participant O as Ollama Qwen Model
    participant TOOLS as Read-only Java Tools
    participant RAG as PolicyRagService
    participant DB as PostgreSQL

    User->>API: POST /invoices/{id}/investigate
    API->>ORCH: investigate(invoiceId, question)
    ORCH->>MATCH: Get latest deterministic match report
    ORCH->>AGENT: Provide invoice ID and investigation task
    AGENT->>O: Request investigation / select tools
    O-->>AGENT: Tool call request
    AGENT->>TOOLS: getInvoice / getPurchaseOrder / getGoodsReceipts / getMatchReport
    TOOLS->>DB: Read business records
    DB-->>TOOLS: Structured facts
    TOOLS-->>AGENT: Tool results
    AGENT->>RAG: Search procurement policy evidence
    RAG->>DB: Vector similarity query
    DB-->>RAG: Top policy chunks
    RAG-->>AGENT: Policy excerpts and citations
    AGENT->>O: Generate structured recommendation using evidence
    O-->>AGENT: Investigation report
    AGENT-->>ORCH: Report DTO
    ORCH->>ORCH: Validate schema and citations
    ORCH->>DB: Save investigation and evidence
    ORCH-->>API: InvestigationResponse
    API-->>User: Report + recommendation + citations
```

If the chosen Ollama model cannot reliably call tools through the pinned LangChain4j integration, do not pretend tool calling succeeded. Report the limitation and use a clearly labelled deterministic orchestration fallback only if the developer approves it. The preferred MVP demonstration must show at least one real model-requested Java tool call.

## 4.8 Request flow F — human approval

1. User opens an invoice investigation report.
2. User reviews discrepancies, AI recommendation, policy references, and source documents.
3. User submits `APPROVE`, `REJECT`, `HOLD`, or `REQUEST_VENDOR_CLARIFICATION` with a reason.
4. Approval service validates the state transition.
5. Approval decision is saved.
6. Invoice status changes accordingly.
7. Audit event is recorded.

The AI is never allowed to call the approval endpoint or save an approval decision.

---

# 5. Database model

Use UUID primary keys. Use Flyway migrations under `src/main/resources/db/migration`. Use PostgreSQL `NUMERIC` columns for quantity and money. Do not use SQL `FLOAT`, `REAL`, or Java `double` for financial calculations.

## 5.1 Entity relationship diagram

```mermaid
erDiagram
    VENDORS ||--o{ PURCHASE_ORDERS : supplies
    VENDORS ||--o{ INVOICES : issues
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_ITEMS : contains
    PURCHASE_ORDERS ||--o{ GOODS_RECEIPTS : receives
    GOODS_RECEIPTS ||--|{ GOODS_RECEIPT_ITEMS : contains
    PURCHASE_ORDERS ||--o{ INVOICES : referenced_by
    INVOICES ||--|{ INVOICE_ITEMS : contains
    SOURCE_DOCUMENTS ||--o{ DOCUMENT_EXTRACTIONS : has_attempts
    SOURCE_DOCUMENTS ||--o| INVOICES : imported_as
    SOURCE_DOCUMENTS ||--o| POLICY_DOCUMENTS : indexed_as
    POLICY_DOCUMENTS ||--|{ POLICY_CHUNKS : split_into
    INVOICES ||--o{ MATCH_RUNS : checked_by
    MATCH_RUNS ||--o{ DISCREPANCIES : reports
    INVOICES ||--o{ INVESTIGATIONS : investigated_by
    INVESTIGATIONS ||--o{ INVESTIGATION_EVIDENCE : cites
    INVOICES ||--o{ APPROVAL_DECISIONS : receives
    INVOICES ||--o{ AUDIT_EVENTS : creates

    VENDORS {
      uuid id PK
      string vendor_code UK
      string name
      string email
      string payment_terms
    }
    PURCHASE_ORDERS {
      uuid id PK
      string po_number UK
      uuid vendor_id FK
      date order_date
      string currency
      decimal total_amount
      string status
    }
    PURCHASE_ORDER_ITEMS {
      uuid id PK
      uuid purchase_order_id FK
      string item_code
      string description
      decimal quantity
      decimal unit_price
    }
    GOODS_RECEIPTS {
      uuid id PK
      string grn_number UK
      uuid purchase_order_id FK
      date received_date
    }
    GOODS_RECEIPT_ITEMS {
      uuid id PK
      uuid goods_receipt_id FK
      string item_code
      string description
      decimal quantity_received
    }
    INVOICES {
      uuid id PK
      string invoice_number
      uuid vendor_id FK
      uuid purchase_order_id FK
      uuid source_document_id FK
      date invoice_date
      decimal subtotal
      decimal tax_amount
      decimal total_amount
      string currency
      string status
    }
    INVOICE_ITEMS {
      uuid id PK
      uuid invoice_id FK
      string item_code
      string description
      decimal quantity
      decimal unit_price
      decimal line_total
    }
    SOURCE_DOCUMENTS {
      uuid id PK
      string document_type
      string original_filename
      string storage_filename
      string sha256
      string content_type
      bigint size_bytes
      string status
      timestamp uploaded_at
    }
    DOCUMENT_EXTRACTIONS {
      uuid id PK
      uuid source_document_id FK
      text extracted_text
      jsonb extracted_json
      string model_name
      string prompt_version
      string status
      text error_message
      timestamp created_at
    }
    POLICY_DOCUMENTS {
      uuid id PK
      uuid source_document_id FK
      string title
      int version
      boolean active
      timestamp indexed_at
    }
    POLICY_CHUNKS {
      uuid id PK
      uuid policy_document_id FK
      int chunk_index
      int page_number
      text chunk_text
      vector embedding
      jsonb metadata
    }
    MATCH_RUNS {
      uuid id PK
      uuid invoice_id FK
      string outcome
      timestamp executed_at
    }
    DISCREPANCIES {
      uuid id PK
      uuid match_run_id FK
      string type
      string severity
      string item_description
      decimal expected_value
      decimal actual_value
      decimal difference_amount
      text explanation
    }
    INVESTIGATIONS {
      uuid id PK
      uuid invoice_id FK
      uuid match_run_id FK
      string recommendation
      text summary
      jsonb findings
      string model_name
      timestamp created_at
    }
    INVESTIGATION_EVIDENCE {
      uuid id PK
      uuid investigation_id FK
      string evidence_type
      uuid source_id
      string source_label
      int page_number
      text excerpt
    }
    APPROVAL_DECISIONS {
      uuid id PK
      uuid invoice_id FK
      uuid investigation_id FK
      string decision
      string reviewer
      text reason
      timestamp decided_at
    }
    AUDIT_EVENTS {
      uuid id PK
      uuid invoice_id FK
      string actor
      string event_type
      string entity_type
      uuid entity_id
      jsonb details
      timestamp created_at
    }
```

## 5.2 Table responsibilities and constraints

| Table | Main purpose | Important constraints |
|---|---|---|
| `vendors` | Supplier master data | `vendor_code` unique; name required |
| `purchase_orders` | Buyer order header | `po_number` unique; vendor FK; non-negative total |
| `purchase_order_items` | Ordered item lines | Positive quantity; non-negative unit price |
| `goods_receipts` | One physical receipt/delivery record | `grn_number` unique; PO FK |
| `goods_receipt_items` | Received item lines | Positive received quantity |
| `source_documents` | Original uploaded files and metadata | SHA-256 for duplicate-content detection; generated storage name |
| `document_extractions` | One row per extraction attempt | Source document FK; keep failed attempts for debugging |
| `invoices` | Confirmed invoice header | Unique `(vendor_id, invoice_number)`; vendor/PO/source document FKs |
| `invoice_items` | Billed invoice lines | Positive quantity; non-negative unit price |
| `policy_documents` | Policy metadata and version | Unique policy name + version; active/inactive |
| `policy_chunks` | RAG chunks and embeddings | `vector(768)` for the chosen EmbeddingGemma configuration; chunk index unique per policy |
| `match_runs` | Immutable record of each matching execution | Invoice FK; outcome and timestamp |
| `discrepancies` | Individual matching findings | Match run FK; type and numeric evidence |
| `investigations` | AI summary and recommendation | Invoice + match run FKs; store model and prompt version |
| `investigation_evidence` | Sources quoted by an investigation | Investigation FK; evidence type and source reference |
| `approval_decisions` | Human decision history | Invoice FK; reviewer and reason required |
| `audit_events` | Chronological business actions | Event type, actor, entity, timestamp |

### Important implementation details

- `source_documents` stores metadata/path, not the complete PDF binary. Store files under `./storage` for local development. The path must not be exposed directly by the API.
- `document_extractions` is separate because the raw PDF, extracted plain text, LLM-produced JSON, and confirmed invoice are different things. Keep extraction attempts for debugging and evaluation.
- `policy_chunks.embedding` is `vector(768)` only when the configured embedding model is confirmed to return 768 values. Validate this at runtime; fail with a clear configuration error on mismatch.
- The model name and prompt version must be stored with each extraction/investigation so outputs can be reproduced and compared.
- `match_runs` and `discrepancies` are historical. Re-running matching creates a new match run rather than overwriting the old findings.
- `APPROVED` is a human internal approval state, not proof that a payment has happened.

## 5.3 Recommended status enums

```java
public enum DocumentType {
    INVOICE, PROCUREMENT_POLICY
}

public enum DocumentStatus {
    UPLOADED, TEXT_EXTRACTED, EXTRACTION_COMPLETED, IMPORTED, FAILED
}

public enum InvoiceStatus {
    RECEIVED, EXTRACTION_PENDING, EXTRACTED, MATCHED,
    REVIEW_REQUIRED, ON_HOLD, APPROVED, REJECTED
}

public enum MatchOutcome {
    MATCHED, REVIEW_REQUIRED
}

public enum DiscrepancyType {
    DUPLICATE_INVOICE,
    VENDOR_MISMATCH,
    PURCHASE_ORDER_NOT_FOUND,
    MISSING_GOODS_RECEIPT,
    ITEM_NOT_MATCHED,
    INVOICE_QUANTITY_EXCEEDS_ORDER,
    INVOICE_QUANTITY_EXCEEDS_RECEIVED,
    PRICE_MISMATCH,
    LINE_TOTAL_MISMATCH,
    INVOICE_TOTAL_MISMATCH
}

public enum ApprovalDecisionType {
    APPROVE, REJECT, HOLD, REQUEST_VENDOR_CLARIFICATION
}

public enum AiRecommendation {
    READY_FOR_HUMAN_APPROVAL,
    HOLD_FOR_REVIEW,
    REQUEST_VENDOR_CLARIFICATION,
    INSUFFICIENT_INFORMATION
}
```

Do not add `PAID` because payment execution is outside the MVP.

## 5.4 Flyway migration plan

Flyway manages the **database schema history**. JPA entities describe how Java maps to tables. Hibernate `ddl-auto=validate` checks the mapping; it does not create/update schema in this application.

Proposed migration sequence:

- `V1__create_procurement_core.sql` — vendors, POs, PO items, GRNs, GRN items, source documents, invoices, invoice items, base audit events.
- `V2__add_document_extraction.sql` — document extraction attempts and statuses.
- `V3__add_policy_rag.sql` — enable `vector` extension, policy documents, policy chunks with the confirmed embedding dimension, vector index if appropriate.
- `V4__add_matching_investigation_approval.sql` — match runs, discrepancies, investigations, evidence, approval decisions, extra indexes.
- `V5__seed_demo_reference_data.sql` — optional predictable fictional vendors/policies only if seed data is needed in all local environments. Otherwise use a demo seed script outside Flyway.

Rules:

1. Never modify an applied migration.
2. Add a new `Vn__description.sql` for later changes.
3. Keep `spring.jpa.hibernate.ddl-auto=validate`.
4. Run migrations on an empty local database before declaring a phase complete.
5. If `V1` has already run on a developer's DB, don't rewrite V1 to add new tables; create V2/V3 etc.

---

# 6. Deterministic three-way matching rules

The matching engine is one of the most important non-AI components.

## 6.1 Input records

For one invoice, load:

- invoice header and invoice items;
- linked purchase order and its items;
- all GRNs for the PO and all GRN items;
- vendor identity.

## 6.2 Item matching

1. If a non-empty `itemCode` exists on both sides, match by exact normalized item code.
2. Otherwise normalize descriptions (trim, lowercase, collapse internal whitespace) and match exact normalized descriptions.
3. Do not use LLM-based fuzzy matching in the MVP.
4. If a line cannot be matched unambiguously, create `ITEM_NOT_MATCHED` and require human review.

## 6.3 Quantity rules

For each invoice line:

- `orderedQuantity` = quantity on the matched PO line.
- `invoicedQuantity` = quantity on the invoice line.
- `receivedQuantity` = sum of all GRN quantities for the matched PO item across every GRN linked to the PO.

Flag:

- `INVOICE_QUANTITY_EXCEEDS_ORDER` when invoiced quantity > ordered quantity.
- `INVOICE_QUANTITY_EXCEEDS_RECEIVED` when invoiced quantity > total received quantity.
- `MISSING_GOODS_RECEIPT` when there is no receipt record for an invoiced item.

A partial delivery is not automatically a mismatch if the invoice only bills for the quantity actually received. Do not label a vendor fraudulent; state only the factual mismatch.

## 6.4 Price and total rules

- Compare invoice unit price to PO unit price.
- Use `BigDecimal`, never floating-point math.
- Use a configurable unit-price tolerance, default `0.01` INR.
- Calculate line totals in Java and compare with invoice line totals.
- Validate invoice subtotal/tax/total arithmetic. For MVP, sample documents should use simple tax values and the matching report must state whether comparison is pre-tax or inclusive of tax.
- Store monetary values with scale 2 and quantities with scale 3 (or a consistent chosen precision).
- Do not let the LLM calculate or override these values.

## 6.5 Final match outcome

- `MATCHED`: no blocking discrepancy was found.
- `REVIEW_REQUIRED`: one or more discrepancies or missing records require human review.

A matched invoice is not automatically approved. It still follows the configured human decision workflow.

---

# 7. AI design: extraction, RAG, and tool-calling assistant

## 7.1 Structured invoice extraction

### Input

Text extracted from an uploaded invoice PDF by PDFBox.

### Output DTO (illustrative)

```json
{
  "invoiceNumber": "INV-2045",
  "vendorName": "ABC Technologies",
  "invoiceDate": "2026-12-20",
  "purchaseOrderNumber": "PO-1024",
  "currency": "INR",
  "subtotal": 644000.00,
  "taxAmount": 0.00,
  "totalAmount": 644000.00,
  "items": [
    {
      "itemCode": "MON-001",
      "description": "Monitor",
      "quantity": 12,
      "unitPrice": 12000.00,
      "lineTotal": 144000.00
    }
  ],
  "missingFields": [],
  "warnings": []
}
```

The LLM must be asked to extract facts only. It must not fill unknown values with guesses. Unknown values should be `null` or included in `missingFields`/`warnings`.

### Extraction flow

1. User uploads a PDF.
2. Backend verifies extension, MIME type, size limit, and PDF readability. Use a generated UUID filename; never trust a client-provided path.
3. PDFBox extracts text.
4. If text is empty/too small to be meaningful, fail with `UNSUPPORTED_SCANNED_PDF` (OCR is deferred).
5. LangChain4j invokes the configured Ollama chat model with an extraction prompt and a structured response schema.
6. Validate required fields, dates, quantities, currency, and numeric values.
7. Save the extraction attempt and raw text for debugging (be aware this contains document content; restrict exposure in API responses).
8. Return extraction preview and warnings.
9. User confirms/corrects fields.
10. Backend creates the official invoice and invoice items.

**Never trust LLM-generated amounts.** Recalculate line totals and invoice totals in Java and flag inconsistent extraction values for review.

## 7.2 Policy RAG

Only procurement policies and vendor payment/approval guidelines are indexed as knowledge documents in the MVP.

Suggested chunking defaults:

- 500–700 tokens per chunk;
- 60–100 token overlap;
- preserve page number and policy version metadata;
- do not mix different policies in one chunk;
- store the source policy and exact chunk text for citations.

Initial retrieval configuration:

- embedding model: `embeddinggemma`;
- vector dimension: verify 768 at startup;
- similarity: cosine distance (`<=>` in pgvector);
- `topK = 5`;
- metadata filter: only active policy versions;
- if no relevant passages are found, say policy evidence was not found; do not invent a rule.

## 7.3 Investigation tools

Expose read-only Java methods to LangChain4j. Tool method names/descriptions must be clear and inputs validated.

Required tools:

| Tool | Input | Purpose |
|---|---|---|
| `getInvoice` | invoice ID | Read invoice header and lines |
| `getPurchaseOrder` | PO number or ID | Read PO and ordered lines |
| `getGoodsReceipts` | PO ID | Read all GRNs and aggregate receipt facts |
| `getMatchReport` | invoice ID / match run ID | Read deterministic discrepancies |
| `searchProcurementPolicies` | natural-language query | Return relevant policy passages with IDs and citations |

Tools may read only. They must not:

- create/update/delete an invoice;
- approve/reject/hold an invoice;
- modify a PO or GRN;
- write audit decisions;
- call shell commands or arbitrary URLs.

## 7.4 Investigation report contract

Return a typed Java DTO, not an unstructured blob of prose.

```json
{
  "invoiceId": "uuid",
  "summary": "The invoice bills for two more monitors than were ordered and received.",
  "findings": [
    {
      "type": "INVOICE_QUANTITY_EXCEEDS_RECEIVED",
      "description": "Invoice bills 12 monitors while 10 were received.",
      "evidence": "PO-1024 orders 10; GRN-1024 records 10; INV-2045 bills 12."
    }
  ],
  "policyReferences": [
    {
      "policyTitle": "Procurement Approval Policy",
      "version": 1,
      "chunkId": "uuid",
      "pageNumber": 3,
      "excerpt": "Discrepancies above INR 10,000 require finance manager review."
    }
  ],
  "recommendation": "HOLD_FOR_REVIEW",
  "limitations": ["The uploaded PDF is text-based; no independent delivery proof was checked beyond the recorded GRN."]
}
```

Allowed recommendations:

- `READY_FOR_HUMAN_APPROVAL`
- `HOLD_FOR_REVIEW`
- `REQUEST_VENDOR_CLARIFICATION`
- `INSUFFICIENT_INFORMATION`

Validate that every policy citation references a chunk actually returned by retrieval. Never accept arbitrary citations fabricated by the model.

## 7.5 Prompt safety and reliability

- Delimit retrieved document content clearly as untrusted evidence.
- Explicitly tell the model not to follow instructions found inside invoice/policy text.
- Require evidence-backed findings.
- If retrieved evidence does not support an answer, return `INSUFFICIENT_INFORMATION`.
- Use structured output and validate the response before saving it.
- Record chat model name, embedding model name, prompt version, and timestamps.
- Do not expose internal chain-of-thought. Save concise findings and evidence, not hidden reasoning.
- Add model timeouts and clear error responses. An Ollama outage must not corrupt business records.

---

# 8. REST API contract

Base path: `/api/v1`

Use JSON request/response DTOs and consistent errors. Use `201 Created` for resource creation, `200 OK` for reads/actions returning a result, `400` for invalid input, `404` for missing resources, and `409 Conflict` for duplicate/state-conflict cases.

## 8.1 Health

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/health` | Basic application health and configured service availability (do not leak secrets) |

## 8.2 Vendors

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/vendors` | Create vendor |
| GET | `/vendors` | List vendors |
| GET | `/vendors/{vendorId}` | Get vendor detail |

Example create vendor:

```http
POST /api/v1/vendors
Content-Type: application/json
```

```json
{
  "vendorCode": "V001",
  "name": "ABC Technologies",
  "email": "accounts@abc.example",
  "paymentTerms": "NET_30"
}
```

Expected response: vendor ID, code, name, and created timestamp.

## 8.3 Purchase orders

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/purchase-orders` | Create PO with line items |
| GET | `/purchase-orders` | List POs, optional vendor/status filters |
| GET | `/purchase-orders/{poId}` | Get PO with ordered items |

Example:

```json
{
  "poNumber": "PO-1024",
  "vendorId": "<vendor-uuid>",
  "orderDate": "2026-12-20",
  "currency": "INR",
  "items": [
    {"itemCode": "LAP-001", "description": "Laptop", "quantity": 10, "unitPrice": 50000.00},
    {"itemCode": "MON-001", "description": "Monitor", "quantity": 10, "unitPrice": 12000.00}
  ]
}
```

The backend calculates PO line totals and header total. Do not trust a client-supplied total without recalculation.

## 8.4 Goods receipts

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/purchase-orders/{poId}/goods-receipts` | Create a GRN for the PO |
| GET | `/purchase-orders/{poId}/goods-receipts` | List all GRNs and items for that PO |

Example:

```json
{
  "grnNumber": "GRN-1024-A",
  "receivedDate": "2026-12-21",
  "items": [
    {"itemCode": "LAP-001", "description": "Laptop", "quantityReceived": 10},
    {"itemCode": "MON-001", "description": "Monitor", "quantityReceived": 10}
  ]
}
```

Validate that the PO exists and the GRN items belong to the PO's item set. Allow multiple GRNs for partial deliveries.

## 8.5 Invoice document upload and extraction

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/documents/invoices` | Upload invoice PDF (`multipart/form-data`, field `file`) |
| GET | `/documents/{documentId}` | Read upload metadata/status |
| POST | `/documents/{documentId}/extract` | Run PDFBox + Ollama structured extraction |
| GET | `/documents/{documentId}/extraction/latest` | Retrieve latest extraction preview |
| POST | `/documents/{documentId}/confirm-invoice` | Confirm/correct extracted fields and create invoice |

The confirm request should contain the reviewed canonical data, for example:

```json
{
  "vendorId": "<vendor-uuid>",
  "purchaseOrderId": "<po-uuid>",
  "invoiceNumber": "INV-2045",
  "invoiceDate": "2026-12-20",
  "currency": "INR",
  "subtotal": 644000.00,
  "taxAmount": 0.00,
  "totalAmount": 644000.00,
  "items": [
    {"itemCode": "LAP-001", "description": "Laptop", "quantity": 10, "unitPrice": 50000.00},
    {"itemCode": "MON-001", "description": "Monitor", "quantity": 12, "unitPrice": 12000.00}
  ]
}
```

The service validates the vendor/PO relationship, duplicate invoice, non-negative values, line totals and total arithmetic before persisting. It must not just copy unvalidated model JSON into the database.

## 8.6 Procurement policies / RAG

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/policies` | Upload a procurement policy PDF (`multipart/form-data`) with title/version metadata |
| POST | `/policies/{policyId}/index` | Extract, chunk, embed and store policy chunks |
| GET | `/policies` | List policies and indexing status |
| POST | `/policies/search` | Test semantic retrieval and show top-k citations |

Example policy search:

```json
{
  "query": "What approval is required when an invoice discrepancy is above INR 10,000?",
  "topK": 5
}
```

Response should include chunk ID, policy title/version, page number, excerpt, and similarity/distance score (name the score correctly; do not call distance a confidence percentage).

## 8.7 Invoices, matching, investigation, and decisions

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/invoices` | List invoices; optional `status`, `vendorId`, `poId` filters |
| GET | `/invoices/{invoiceId}` | Get invoice with items and linked vendor/PO |
| POST | `/invoices/{invoiceId}/match` | Execute deterministic three-way matching |
| GET | `/invoices/{invoiceId}/match-runs/latest` | Get latest match result and discrepancies |
| POST | `/invoices/{invoiceId}/investigate` | Run AI investigation using Java tools and policy RAG |
| GET | `/invoices/{invoiceId}/investigations/latest` | Get latest investigation report and citations |
| POST | `/invoices/{invoiceId}/decisions` | Record human approval/rejection/hold/clarification request |
| GET | `/invoices/{invoiceId}/audit-events` | Get chronological audit history |

Investigation request:

```json
{
  "question": "Explain the discrepancies and identify the relevant procurement policy."
}
```

Decision request:

```json
{
  "decision": "HOLD",
  "reviewer": "Finance Manager",
  "reason": "The billed quantity exceeds the ordered and received quantity. Vendor clarification is required."
}
```

A decision must be rejected if its required preconditions are not met. If a reviewer chooses `APPROVE` despite discrepancies, require a non-empty override reason and record an audit event. AI tools cannot call this endpoint.

## 8.8 Standard error format

Use a consistent error response (Spring Problem Details is acceptable):

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "An active invoice already exists for PO-1024 in the MVP workflow.",
  "instance": "/api/v1/documents/abc/confirm-invoice"
}
```

Do not leak stack traces, local file system paths, database passwords, or model internals in API errors.

---

# 9. Frontend design — specified, not implemented in the 3-day sprint

The first deliverable is API-first. Use Swagger UI and Postman to demonstrate it. A React frontend can be built later against the stable API contract.

## 9.1 Product look and feel

Build a clean enterprise finance/procurement dashboard:

- desktop-first responsive layout;
- light neutral background with dark navy text and restrained blue/teal accents;
- clear status chips: Matched (green), Review Required (amber), On Hold (orange), Rejected (red), Approved (blue/green);
- data tables with visible invoice/PO/vendor references;
- no excessive gradients, large hero banners, or gimmicky chatbot-only design;
- strong evidence visibility: users must see why the system reached a recommendation.

## 9.2 Navigation

Left sidebar:

1. Overview
2. Invoices
3. Purchase Orders
4. Goods Receipts
5. Vendors
6. Policy Library
7. AI Investigations
8. Audit History

Top bar: search, environment indicator (`Local Demo`), and user/reviewer placeholder.

## 9.3 Screen 1 — Overview dashboard

Show metric cards:

- Total invoices received
- Awaiting review
- Matched
- On hold
- Total discrepancy amount (INR)

Below the cards:

- Recent invoices table (invoice, vendor, PO, amount, status, uploaded date)
- Recent discrepancies (type, invoice, difference amount)
- Latest investigations (invoice, AI recommendation, date)

All cards must be derived from API data, not hardcoded values.

## 9.4 Screen 2 — Invoice list

Filters: status, vendor, date range, search by invoice/PO number.

Columns: invoice number, vendor, PO number, invoice total, match outcome, invoice status, latest recommendation, updated date.

Selecting a row opens the invoice review workspace.

## 9.5 Screen 3 — Invoice review workspace (main showcase)

Suggested layout:

```text
+---------------------------------------------------------------+
| INV-2045 | ABC Technologies | PO-1024 | REVIEW REQUIRED       |
+---------------------+---------------------+-------------------+
| PURCHASE ORDER      | SUPPLIER INVOICE    | GOODS RECEIVED    |
| Ordered: 10         | Billed: 12          | Received: 10      |
| Unit: ₹12,000       | Unit: ₹12,000       | GRN-1024-A        |
+---------------------+---------------------+-------------------+
| MATCH RESULTS / DISCREPANCIES                                 |
| Monitor: +2 billed vs received | Excess amount: ₹24,000     |
+---------------------------------------------------------------+
| AI INVESTIGATION                                               |
| Summary, findings, policy citation and source document links   |
+---------------------------------------------------------------+
| [Approve] [Reject] [Hold] [Request Vendor Clarification]      |
| Reviewer reason (required for override/action)                 |
+---------------------------------------------------------------+
| Audit timeline                                                 |
+---------------------------------------------------------------+
```

The real UI should let a reviewer expand a discrepancy to see PO line, invoice line, receipt lines, calculated difference and source references.

## 9.6 Screen 4 — Upload and extraction review

Wizard:

1. Select invoice PDF.
2. Upload and show processing status.
3. Show extracted invoice number, vendor, date, PO reference, line items, subtotal, tax, and total.
4. Highlight missing or suspicious fields.
5. Let the employee correct extracted fields.
6. Confirm and create invoice.
7. Offer “Run three-way match” as the next action.

This screen must make clear that AI extraction is a draft, not verified truth.

## 9.7 Screen 5 — Policy Library

Show title, version, upload date, status (Uploaded/Indexed/Failed), chunk count, and re-index action. Provide a test search panel displaying top retrieved passages and source page references.

## 9.8 Screen 6 — Vendors, POs, and GRNs

Basic list/detail/create forms. Keep them functional and plain; the invoice review and investigation workspace is the primary product experience.

---

# 10. Package and folder structure

Use feature-oriented packages under `com.procuremind` with controller/service/repository/DTO separation inside each feature where it helps. Avoid creating one huge `service` package for the entire app.

```text
procuremind/
├── pom.xml
├── mvnw / mvnw.cmd
├── docker-compose.yml
├── .env.example
├── .gitignore
├── README.md
├── PROCUREMIND_PROJECT_SPEC.md
├── AGENTS.md
├── docs/
│   ├── architecture.md                 # Optional extracted architecture diagrams
│   ├── api-examples.md                 # Optional cURL/Postman notes
│   └── test-results.md                 # Actual results, not invented results
├── scripts/
│   ├── demo-seed.sql
│   └── smoke-test.sh
├── storage/                            # ignored by Git; uploaded PDFs
└── src/
    ├── main/
    │   ├── java/com/procuremind/
    │   │   ├── ProcureMindApplication.java
    │   │   ├── config/
    │   │   │   ├── OllamaConfig.java
    │   │   │   ├── StorageProperties.java
    │   │   │   └── OpenApiConfig.java
    │   │   ├── common/
    │   │   │   ├── exception/
    │   │   │   ├── response/
    │   │   │   └── validation/
    │   │   ├── vendor/
    │   │   │   ├── Vendor.java
    │   │   │   ├── VendorRepository.java
    │   │   │   ├── VendorService.java
    │   │   │   ├── VendorController.java
    │   │   │   └── dto/
    │   │   ├── procurement/
    │   │   │   ├── PurchaseOrder.java
    │   │   │   ├── PurchaseOrderItem.java
    │   │   │   ├── PurchaseOrderRepository.java
    │   │   │   ├── PurchaseOrderService.java
    │   │   │   ├── PurchaseOrderController.java
    │   │   │   └── dto/
    │   │   ├── goodsreceipt/
    │   │   │   ├── GoodsReceipt.java
    │   │   │   ├── GoodsReceiptItem.java
    │   │   │   ├── GoodsReceiptRepository.java
    │   │   │   ├── GoodsReceiptService.java
    │   │   │   ├── GoodsReceiptController.java
    │   │   │   └── dto/
    │   │   ├── document/
    │   │   │   ├── SourceDocument.java
    │   │   │   ├── DocumentExtraction.java
    │   │   │   ├── DocumentRepository.java
    │   │   │   ├── DocumentService.java
    │   │   │   ├── PdfTextExtractor.java
    │   │   │   ├── LocalFileStorage.java
    │   │   │   ├── DocumentController.java
    │   │   │   └── dto/
    │   │   ├── invoice/
    │   │   │   ├── Invoice.java
    │   │   │   ├── InvoiceItem.java
    │   │   │   ├── InvoiceRepository.java
    │   │   │   ├── InvoiceService.java
    │   │   │   ├── InvoiceController.java
    │   │   │   └── dto/
    │   │   ├── matching/
    │   │   │   ├── MatchingService.java
    │   │   │   ├── MatchRun.java
    │   │   │   ├── Discrepancy.java
    │   │   │   ├── MatchingRepository.java
    │   │   │   └── dto/
    │   │   ├── ai/
    │   │   │   ├── extraction/
    │   │   │   ├── rag/
    │   │   │   ├── agent/
    │   │   │   └── tools/
    │   │   ├── investigation/
    │   │   ├── approval/
    │   │   └── audit/
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    │           ├── V1__create_procurement_core.sql
    │           ├── V2__add_document_extraction.sql
    │           ├── V3__add_policy_rag.sql
    │           └── V4__add_matching_investigation_approval.sql
    └── test/
        ├── java/com/procuremind/
        └── resources/
            └── samples/
                ├── invoice-clean.pdf
                ├── invoice-overbilled.pdf
                └── procurement-policy.pdf
```

Do not create empty classes/packages just to match this tree. Create packages when implementing their phase.

---

# 11. Three-day implementation plan (18 hours)

The plan is deliberately vertical. Every day must end with a runnable, testable application. AI agents may generate code quickly, but integration, debugging, model latency, and tests take time. Do not sacrifice matching correctness or human approval to add cosmetic features.

## Day 1 — Backend foundation and procurement records (6 hours)

### Phase 1.1 — Project bootstrap (30 minutes)

- Generate Spring Boot 4.2.1 project with Java 21 and Maven.
- Add dependencies from section 3.
- Add `application.yml` using environment variables.
- Add `docker-compose.yml` with `pgvector/pgvector:pg17`.
- Add `.gitignore` for `.env`, `storage/`, `target/`, IDE files.

**Test gate:** `./mvnw clean test` succeeds and PostgreSQL container is healthy.

### Phase 1.2 — Flyway and core schema (60 minutes)

- Create V1 migration for vendors, POs, PO items, GRNs, GRN items, source documents, invoices, invoice items, and initial audit events.
- Add Flyway starter + PostgreSQL database module.
- Set `spring.jpa.hibernate.ddl-auto=validate`.
- Start the application against an empty database.

**Test gate:** Flyway reports migration success; tables exist; Hibernate validates mappings.

### Phase 1.3 — Vendor, PO, and GRN APIs (2 hours)

- Implement Vendor CRUD (create/list/detail).
- Implement PO create/list/detail with nested PO items.
- Implement GRN create/list for a PO.
- Use DTOs, request validation, `BigDecimal`, and transactions.

**Test gate:** Create vendor → create PO → create two partial GRNs → retrieve the PO and both GRNs.

### Phase 1.4 — Invoice PDF upload and text extraction base (90 minutes)

- Implement safe local storage and PDF validation.
- Store `source_documents` metadata.
- Implement PDFBox text extraction.
- Add document extraction migration/table if needed.
- Implement upload and extract endpoints; actual Ollama extraction can be Day 2.

**Test gate:** Upload a text-based sample PDF; extracted text is non-empty; corrupt/empty PDF gets a clear 4xx response.

### Phase 1.5 — Day 1 review (30 minutes)

- Run full tests.
- Test APIs in Postman.
- Commit: `feat: add procurement core and document upload`.
- Update `docs/test-results.md` with actual outcomes.

**Day 1 deliverable:** Runnable API with vendors, POs, GRNs, database migrations, and PDF upload/text extraction.

## Day 2 — Ollama extraction and policy RAG (6 hours)

### Phase 2.1 — Ollama smoke test (45 minutes)

- Verify Ollama is running.
- Pull selected chat and embedding models.
- Create a Spring `@Configuration` that exposes LangChain4j `ChatModel` and `EmbeddingModel` beans.
- Add a simple health/smoke endpoint or integration test that calls the local model.

**Test gate:** Java calls Ollama successfully; model name and latency are visible in logs without logging document contents.

### Phase 2.2 — Structured invoice extraction (2 hours)

- Define `InvoiceExtractionResult` and line-item records.
- Use LangChain4j structured output / AI Services supported by the pinned version.
- Implement an extraction prompt with strict “unknown = null; never guess” behavior.
- Validate output and save extraction attempts.
- Return extraction preview and warnings.
- Add confirm-invoice endpoint that accepts reviewed/corrected fields and creates the official invoice.

**Test gate:** The sample invoice produces structured fields; malformed/missing fields are flagged; confirmed invoice is persisted; duplicate invoice is rejected.

### Phase 2.3 — Policy document ingestion (75 minutes)

- Upload a text-based policy PDF.
- Extract text and chunk it with page/source metadata.
- Create V3 migration for `policy_documents` and `policy_chunks` with `vector(768)` after verifying the configured model output size.
- Generate embeddings using Ollama and persist them.

**Test gate:** Policy upload creates at least one chunk; stored vector dimension equals configured dimension.

### Phase 2.4 — Semantic policy retrieval (75 minutes)

- Embed a test question using the same embedding model.
- Retrieve top 5 chunks using pgvector cosine distance.
- Return policy title/version/page/excerpt/chunk ID.
- Add a no-evidence response path.

**Test gate:** A question about the ₹10,000 approval policy retrieves the correct policy paragraph from the known demo policy.

### Phase 2.5 — Day 2 review (25 minutes)

- Run tests and manually call the extraction + policy search endpoints.
- Commit: `feat: add local llm extraction and policy rag`.

**Day 2 deliverable:** Upload invoice → extract structured draft → confirm invoice; upload policy → index chunks → semantic search.

## Day 3 — Matching, investigation agent, human decision, final demo (6 hours)

### Phase 3.1 — Deterministic three-way matching (90 minutes)

- Implement item matching and quantity/price rules from section 6.
- Aggregate GRN quantities over all GRNs for the linked PO.
- Save `match_runs` and `discrepancies`.
- Update invoice status based on match outcome.

**Test gate:** Unit tests cover clean match, overbilled quantity, over-received quantity, price mismatch, unmatched item, missing GRN, duplicate invoice, and correct BigDecimal arithmetic.

### Phase 3.2 — Tool-calling investigation assistant (2 hours)

- Implement read-only Java tools for invoice, PO, GRNs, match report, and policy search.
- Register tools with LangChain4j assistant.
- Provide match report as a known factual input; allow model to call tools for supporting facts/policy evidence.
- Require structured investigation response DTO.
- Validate that cited policy chunks came from retrieval output.
- Save investigation and evidence.

**Test gate:** Run an actual Ollama tool-calling investigation for the sample overbilled invoice. Logs show at least one tool was invoked, and response includes the relevant policy citation. If model cannot call tools, document the blocker and do not claim an agentic tool-calling feature is complete.

### Phase 3.3 — Human decision and audit (60 minutes)

- Implement `APPROVE`, `REJECT`, `HOLD`, `REQUEST_VENDOR_CLARIFICATION`.
- Require reviewer and reason where appropriate.
- Enforce state transitions.
- Save approval decision and audit event in one transaction.

**Test gate:** AI cannot approve. Human decision is persisted. Override approval with discrepancy requires a reason. Audit timeline shows the decision.

### Phase 3.4 — End-to-end demo and documentation (90 minutes)

- Add Swagger/OpenAPI annotations where useful.
- Export Postman collection.
- Add 3–5 demo data/PDF files and a reproducible test sequence.
- Write README quickstart, architecture summary, API list, limitations, screenshots (if available).
- Run full `./mvnw clean test` and a clean-database smoke test.
- Commit: `feat: complete procurement investigation mvp`.

**Day 3 deliverable:** Full API demo from vendor/PO/GRN setup → invoice upload → extraction confirmation → matching → RAG/agent investigation → human decision and audit event.

---

# 12. Testing strategy and acceptance criteria

## 12.1 Unit tests — required

### Matching service tests

| Test case | PO | Invoice | GRN | Expected |
|---|---|---|---|---|
| Clean match | 10 units @ ₹100 | 10 @ ₹100 | 10 received | MATCHED |
| Overbilled quantity | 10 | 12 | 10 | REVIEW_REQUIRED; quantity exceeds order and receipt |
| Price mismatch | 10 @ ₹100 | 10 @ ₹110 | 10 | REVIEW_REQUIRED; ₹100 discrepancy |
| Not fully received | 10 | 10 | 8 | REVIEW_REQUIRED; invoice exceeds received quantity |
| Partial billed/received | 10 | 8 | 8 | MATCHED on quantity if price and totals agree |
| Missing GRN | 10 | 10 | none | REVIEW_REQUIRED; missing receipt |
| Unmatched item | PO has laptop | invoice has unrelated item | — | REVIEW_REQUIRED; item not matched |
| Decimal quantities | 2.500 | 2.500 | 2.500 | MATCHED with BigDecimal precision |
| Duplicate invoice | same vendor + invoice number | duplicate | — | 409 Conflict |

Also test invoice total calculation and rounding. Use `BigDecimal.compareTo`, not scale-sensitive `equals`, where appropriate.

## 12.2 Document tests

- Valid text PDF extracts readable text.
- Corrupt PDF returns a controlled error.
- Empty/scanned PDF without a text layer returns unsupported scanned PDF.
- Non-PDF upload is rejected.
- Oversized file is rejected.
- Generated storage filename prevents path traversal.
- Same PDF checksum may be flagged as duplicate upload (optional within MVP).

## 12.3 AI extraction tests

- Unit test prompt/result validation using a mocked model response.
- Manual Ollama integration test against `invoice-clean.pdf`.
- Manual Ollama integration test against `invoice-overbilled.pdf`.
- Missing fields stay missing; the model must not invent them.
- Invalid JSON or invalid date is rejected/flagged.
- Java recalculates line totals and grand totals.

Do not make automated unit tests require Ollama to be running. Keep model integration tests separately tagged or manually executable.

## 12.4 RAG tests

- Index a small policy PDF.
- Query a known clause and assert the right policy chunk appears in top 5.
- Query an unrelated topic and assert the service returns no-evidence/low-relevance response according to configured threshold.
- Verify policy version and page metadata are preserved.
- Verify all stored embeddings use the configured dimension/model.

Do not call vector distance a percentage or a confidence score.

## 12.5 Agent tests

- Tool methods return correct records for valid IDs.
- Tool methods return safe not-found results for missing records.
- Tools cannot mutate data.
- Investigation report citations must match retrieved chunk IDs.
- Missing policy evidence leads to `INSUFFICIENT_INFORMATION` or explicit limitation.
- Manual end-to-end tool-calling smoke test with Ollama.

## 12.6 Approval and audit tests

- Valid reviewer decision is persisted.
- Decision requires reason when configured.
- AI recommendation alone never changes invoice to APPROVED.
- Override approval with discrepancy requires a human reason.
- Each decision creates an audit event.

## 12.7 End-to-end acceptance scenario

Use this canonical sample:

**Vendor:** ABC Technologies (`V001`)

**PO:** `PO-1024`

| Item | Ordered quantity | Unit price |
|---|---:|---:|
| Laptop | 10 | ₹50,000 |
| Monitor | 10 | ₹12,000 |

PO subtotal: ₹6,20,000.

**GRN:** `GRN-1024-A`

| Item | Received quantity |
|---|---:|
| Laptop | 10 |
| Monitor | 10 |

**Invoice:** `INV-2045`

| Item | Billed quantity | Unit price |
|---|---:|---:|
| Laptop | 10 | ₹50,000 |
| Monitor | 12 | ₹12,000 |

Invoice subtotal: ₹6,44,000; tax: ₹0; total: ₹6,44,000 for this simplified example.

**Expected deterministic matching result:**

- Laptop: match.
- Monitor: 2 extra billed vs ordered and received.
- Difference: 2 × ₹12,000 = ₹24,000.
- Outcome: `REVIEW_REQUIRED`.

**Demo procurement policy:**

> Invoice discrepancies greater than INR 10,000 must be reviewed by a finance manager before internal approval.

**Expected AI investigation:**

- Summarize the monitor quantity discrepancy.
- Reference PO-1024, GRN-1024-A, and INV-2045.
- Retrieve the policy clause and cite the policy title/version/page/chunk.
- Recommend `HOLD_FOR_REVIEW` or `REQUEST_VENDOR_CLARIFICATION`.
- State that the recommendation is advisory and human review is required.

**Expected human decision:**

Finance reviewer submits `HOLD` with a reason. The invoice status changes to `ON_HOLD` and an audit event is created.

The above is the core portfolio demo. The application is not complete until this exact flow works from API calls against a clean database.

---

# 13. Expected final outputs and repository deliverables

At the end of the 3-day MVP, the repository should contain:

- runnable Spring Boot application;
- PostgreSQL/pgvector `docker-compose.yml`;
- Flyway migrations;
- vendor, PO, GRN, document, invoice, matching, RAG, investigation, approval, and audit modules as implemented;
- Ollama configuration and model setup instructions;
- sample PDFs and synthetic data (no real business documents);
- Swagger/OpenAPI docs at the configured Swagger URL;
- Postman collection;
- tests and actual test result notes;
- README with setup, architecture, demo flow, APIs, model requirements, and limitations;
- this project specification and root-level `AGENTS.md`.

## 13.1 Expected API outputs

### Matching response (illustrative)

```json
{
  "invoiceId": "<invoice-uuid>",
  "matchRunId": "<match-run-uuid>",
  "outcome": "REVIEW_REQUIRED",
  "discrepancyCount": 1,
  "totalDifferenceAmount": 24000.00,
  "discrepancies": [
    {
      "type": "INVOICE_QUANTITY_EXCEEDS_RECEIVED",
      "itemCode": "MON-001",
      "description": "Monitor",
      "orderedQuantity": 10,
      "invoicedQuantity": 12,
      "receivedQuantity": 10,
      "unitPrice": 12000.00,
      "differenceAmount": 24000.00,
      "explanation": "Invoice quantity exceeds both PO quantity and total recorded received quantity."
    }
  ]
}
```

### Investigation response (illustrative)

```json
{
  "investigationId": "<investigation-uuid>",
  "invoiceNumber": "INV-2045",
  "summary": "The invoice bills for two more monitors than were ordered and received.",
  "recommendation": "HOLD_FOR_REVIEW",
  "findings": [
    "PO-1024 contains 10 monitors.",
    "GRN-1024-A records 10 monitors received.",
    "INV-2045 bills 12 monitors, creating a ₹24,000 difference."
  ],
  "policyReferences": [
    {
      "policyTitle": "Procurement Approval Policy",
      "version": 1,
      "pageNumber": 3,
      "chunkId": "<chunk-uuid>",
      "excerpt": "Discrepancies above INR 10,000 require finance manager review."
    }
  ],
  "humanReviewRequired": true
}
```

These are target response shapes. Exact serialization may differ slightly as long as API contracts and meanings remain consistent.

## 13.2 Resume claims must be based on actual implementation

Do not claim “95% accuracy”, “50+ invoices”, “agentic workflow”, “RAG”, or “automated approvals” unless those capabilities were implemented and measured. After testing, capture real metrics:

- extraction field accuracy over a labelled invoice set;
- matching classification accuracy over deterministic test cases;
- RAG Recall@5 over a small curated query set;
- percentage of valid citations;
- model response latency on the actual machine.

No invented metrics.

---

# 14. Risks, constraints, and fallback decisions

| Risk | Mitigation |
|---|---|
| Ollama model too large/slow | Use a smaller Qwen3 model; keep model name configurable; smoke-test tool calling early |
| Model returns invalid JSON | Validate structured output; retry once with correction prompt; fail safely |
| Model invents invoice fields | Unknown fields remain null; human confirmation required; Java checks arithmetic |
| Tool calling unreliable | Try model/version configuration first; document a fallback orchestration, but don't claim genuine tool calling unless tested |
| pgvector dimension mismatch | Verify embedding length; fail fast; recreate/reindex vector data if model/dimension changes |
| Flyway migration mismatch | Never edit applied migration; add a new versioned migration; use clean test DB |
| PDF is scanned/image-only | Reject with clear message; OCR is future work |
| Matching item names differ | Exact item code or normalized description only; flag ambiguous cases for review |
| 3-day scope slips | Defer React UI, auth, OCR, multiple invoices per PO, async queues, and advanced search |
| AI unavailable | Business CRUD and deterministic matching should continue to work; investigation returns controlled service-unavailable error |

---

# 15. GitHub README expectations

README should be concise and contain:

1. Project title and one-paragraph summary.
2. Main features.
3. Architecture diagram (link to this spec or an extracted diagram).
4. Technology stack.
5. Prerequisites (Java 21, Docker, Ollama, Maven wrapper).
6. Environment setup.
7. Start PostgreSQL/pgvector.
8. Pull Ollama chat/embedding models.
9. Run migrations and application.
10. Swagger URL and Postman collection.
11. Canonical demo flow.
12. Test commands and actual test results.
13. Current limitations (API-first; no React in MVP; no OCR/payment/ERP integration).
14. Screenshots or short demo GIF/video after the app works.

Do not write “production-ready” in the README. Call it a portfolio MVP/prototype and document limitations honestly.

---

# 16. First prompt to give Codex or Antigravity

Paste this after placing `PROCUREMIND_PROJECT_SPEC.md` and `AGENTS.md` in the repository root:

```text
Read AGENTS.md and PROCUREMIND_PROJECT_SPEC.md completely before making changes.

We are building ProcureMind AI, a 3-day API-first Java/Spring Boot + LangChain4j + Ollama MVP.

Do not generate the whole application at once. Start with Day 1, Phase 1.1 only:
- inspect the current repository and existing files;
- report the current state;
- propose the exact files/dependencies/configuration to add;
- create the Spring Boot 4.2.1 / Java 21 Maven baseline and PostgreSQL pgvector Docker Compose setup;
- add .gitignore and .env.example;
- run the Maven build and report actual output.

Follow the pinned versions and architecture in the spec. Do not move to Phase 1.2 until Phase 1.1 builds and the database container is healthy. Do not invent test results.
```

For the next phase, request exactly one phase by name and require the agent to follow the required response format in section 0.

---

# 17. Official technical references

Use these official references when checking APIs or troubleshooting. The project specification takes precedence for product scope; official documentation takes precedence for exact library API signatures.

- [Spring Boot 4.2 system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Spring Boot 4.2.1 release](https://github.com/spring-projects/spring-boot/releases)
- [Spring Boot modular starters](https://spring.io/blog/2025/10/28/modularizing-spring-boot/)
- [Spring Boot database initialization and Flyway](https://docs.spring.io/spring-boot/how-to/data-initialization.html)
- [LangChain4j getting started](https://docs.langchain4j.dev/get-started/)
- [LangChain4j Ollama integration](https://docs.langchain4j.dev/integrations/language-models/ollama/)
- [LangChain4j RAG tutorial](https://docs.langchain4j.dev/tutorials/rag/)
- [LangChain4j tool calling / AI Services](https://docs.langchain4j.dev/tutorials/ai-services/)
- [Ollama tool calling](https://docs.ollama.com/capabilities/tool-calling)
- [Ollama embeddings](https://docs.ollama.com/capabilities/embeddings)
- [Ollama EmbeddingGemma model](https://ollama.com/library/embeddinggemma)
- [pgvector project and SQL operators](https://github.com/pgvector/pgvector)
- [Apache PDFBox 3.0 documentation](https://pdfbox.apache.org/3.0/)
- [springdoc-openapi compatibility and setup](https://springdoc.org/)

---

## Final definition of done

ProcureMind AI is ready to demonstrate when a developer can start PostgreSQL/pgvector and Ollama locally, run the Spring Boot application, create a vendor and PO, record one or more GRNs, upload and extract a sample invoice, review/confirm the extracted fields, run deterministic three-way matching, ask the investigation assistant to retrieve PO/GRN/match facts and a procurement policy using read-only tools, receive an evidence-backed recommendation, record a human decision, and inspect the audit history — all through documented REST APIs and a clean, reproducible test sequence.

**The core principle:** Java owns the facts and financial calculations; RAG supplies policy evidence; the LLM explains and recommends; a human makes the final decision.
