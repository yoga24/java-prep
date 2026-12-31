# 15 AI integration architecture

Optional code review arrives in Release 1 with consent and cost control (AI-01, AI-04, AI-07). The other AI features follow in Release 3. AI is off by default and advisory. Tests alone decide whether code is accepted.

```mermaid
flowchart LR
  F[Feature: explain, review, generate] --> G[AI gateway]
  G --> C{Consent and budget?}
  C -->|No| X[Clear message, feature continues without AI]
  C -->|Yes| P[Prompt builder]
  P --> S[Sensitive data filter]
  S --> K[Approved content lookup]
  K --> A[Provider adapter]
  A --> O1[OpenAI]
  A --> O2[Claude]
  A --> O3[Gemini]
  A --> O4[Ollama on this machine]
  A --> V[Response checks]
  V --> U[(Usage record)]
  V --> F
```

## Design

| Part | Decision |
|---|---|
| Interface | Our own `AiGateway`, with Spring AI 2.1 behind it. Features never see provider types |
| Models | Chosen in settings by task: quick explanation, careful review, generation. No model name in code |
| Structured results | A schema for reviews and generated questions. Invalid output is retried once, then rejected |
| Grounding | Full-text search over published content adds up to 5 passages. Answers cite them, or say none was found. Vector search only if this proves too weak |
| Prompts | Versioned files, tested against a fixed sample set |
| Streaming | For conversation only |
| Limits | 30 seconds, one retry, 8,000 tokens in and 2,000 out by default |

The Spring AI README names OpenAI, Anthropic, Google and Ollama. Gemini support should be tested before it is offered.

## What is sent

| Feature | Sent | Never sent |
|---|---|---|
| Explain | Selected text, topic title, question | Name, email, other notes |
| Code review | Problem statement, code, visible test results | Hidden tests, reference solution |
| Answer review | Question, rubric, answer | Other answers |
| Resume and job questions | Text after filtering, with a preview to confirm | Contact details, employer names if the user removes them |
| Mock interview | Questions, answers of this session | Earlier sessions, unless selected |

The filter removes email addresses, phone numbers, keys, tokens and internal host names. It lowers the risk but cannot find everything, so the preview is required for resumes and project stories.

## Consent

Asked once for each provider, naming the data and the company. It can be withdrawn at any time. Ollama keeps requests on the machine and is labelled that way. PrepDesk cannot control how long an outside provider keeps data, and the screen says so.

## Cost control

- Monthly cap with a warning at 80%. A request that could pass the cap is refused before sending.
- Token counts come from the provider's response. Cost is an estimate from a price table that the administrator edits.
- Repeated explanations of the same text and version are cached for 30 days for that user.

## Instructions hidden in content

Notes, job descriptions and code may contain text that tries to steer the model. Such text is marked as data in the prompt, the model has no tools and cannot change anything, and output is displayed as cleaned text. The worst result is a bad answer.

## Quality

A sample set of 60 questions, 30 code reviews and 30 answers with human ratings is run before any change of prompt or model. Proposed bar: agreement with the human rating within one step in 80% of cases, and no review that calls failing code correct.

## Local models

A 24 GB Mac can run small models beside PrepDesk, but quality and speed for code review are unmeasured. Local use is suggested for explanations and flashcards first.
