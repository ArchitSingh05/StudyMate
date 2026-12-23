# StudyMate

A Java study assistant that searches PDFs and text notes, cites pages, and turns source passages into quizzes and flashcards.

## Try it

Use JDK 21 and Maven 3.9. The initial build downloads dependencies including the local MiniLM model.

    mvn verify
    java -jar target/studymate-1.0.jar

Open http://127.0.0.1:8080 and create an account. Click **Try sample notes**, then **Ask StudyMate**. Expand a source to check its page. Try a quiz, reveal a flashcard and reopen the answer from **Question history**.

With Docker Desktop running you can instead use the following command.

    docker compose up --build

Compose publishes the app on localhost and saves the H2 database in the notes volume. Use docker compose down to stop it while retaining notes.

### Optional Gemini generation

Set GEMINI_API_KEY in your environment or IntelliJ run configuration before starting. Create a key at https://aistudio.google.com/apikey. GEMINI_MODEL overrides the default model. Use a model supported by your account and the Gemini Interactions API. Keep keys outside tracked files.

Without a key, local semantic search returns passages and practice mode builds fill-in-the-blank exercises. When enabled, Gemini receives up to three excerpts and, for Q&A, the question. Review generated answers against the displayed sources. Quotas and charges may apply.

## Architecture

- **Spring Boot and Spring Security** handle REST requests, BCrypt password verification and signed JWTs. Tokens expire after an hour or a server restart. The browser keeps its token in session storage.
- **PDFBox** extracts pages. TextChunker creates passages of up to 120 words with a 20-word overlap.
- **LangChain4j and ONNX Runtime** run quantized all-MiniLM-L6-v2 locally. The repository stores each embedding once in H2 alongside its text and page.
- **Hybrid retrieval** compares the question vector with selected passages using cosine similarity. Top BM25 matches receive a rank bonus. Semantic matches can qualify without keyword overlap. The top three excerpts supply the answer context.
- **Spring JDBC** filters library and history queries by the authenticated username. Duplicate uploads are detected per account. History stores answer and source snapshots, so clear it separately after deleting a document.
- **Vanilla JavaScript** handles authentication, multi-file uploads, source review, scoring and flashcard reveals.

## REST endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| POST | /api/auth/register or /api/auth/login | Exchange username and password for a bearer token |
| GET, POST | /api/documents | List notes or upload a multipart file |
| DELETE | /api/documents/{id} | Remove a document and its passages |
| POST | /api/ask | Ask a question about selected documents |
| POST | /api/decks/quiz or /api/decks/cards | Use a topic or leave the question empty |
| GET, DELETE | /api/history | Get the latest 30 answers or clear all history |
| GET | /api/status | Check whether Gemini is configured |

Authenticated JSON requests for questions and practice use this shape.

    {"ids":[1,2],"question":"What causes a deadlock?"}

## Testing and limits

Run mvn test for authentication, account isolation, document lifecycle, ranking, paraphrase retrieval, practice, history and mocked Gemini requests. No live key is needed. GitHub Actions also builds and starts the Docker service.

Designed for a small local library. Search scans selected passages in memory. Upload text-based PDFs or UTF-8 TXT files up to 10 MB each. Scanned images require external OCR. The practice fallback is English-oriented. The local H2 database contains readable notes. Use trusted files and keep the service on localhost. Public deployment requires additional operational controls including HTTPS and rate limiting.

Version 1 uses data/accounts-v1. Earlier anonymous databases are left untouched. Re-upload any earlier documents under your account.
