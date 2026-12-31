# 16 Security architecture and threat model

## Trust zones

```mermaid
flowchart LR
  subgraph Z1[Untrusted]
    B[Browser]
    SB[Sandbox]
  end
  subgraph Z2[Application]
    P[Proxy] --> A[Application]
    A --> D[(Database)]
  end
  subgraph Z3[Runner: limited trust]
    R[Runner]
  end
  B --> P
  R --> A
  R --> SB
```

## Authentication flow

```mermaid
sequenceDiagram
  actor U as User
  participant B as Browser
  participant A as Application
  participant D as Database
  U->>B: Email and password
  B->>A: POST sign-in with CSRF token
  A->>D: Load user and lock state
  A->>A: Check password hash (Argon2id)
  alt Valid
    A->>D: Create session, store only its hash
    A-->>B: HttpOnly session cookie
    B->>A: Request
    A->>D: Session and permissions
    A-->>B: Data
  else Invalid
    A->>D: Count failure
    A-->>B: Same message for every cause
  end
```

**With Keycloak later:** the application acts as the OpenID Connect client using the authorization code flow with PKCE, then creates the same session. The browser never holds tokens, and nothing else changes.

## Controls

| Area | Control |
|---|---|
| Sessions | HttpOnly, Secure, SameSite=Lax. New identifier at sign-in. Ended on password change |
| Requests | CSRF token on changes. Strict origin check. No cross-origin access |
| Browser | Content security policy without inline scripts. Monaco needs inline styles. Angular lab frames use a separate origin |
| Authorization | Permission on each endpoint and owner filter in each query |
| Input | Size limits, allow lists, parameterized SQL |
| Uploads | Type checked by content, 5 MB, stored outside the web root, sent as attachments except images |
| Secrets | Files with restricted access. AI keys encrypted with a key kept outside the database |
| Logs | No passwords, tokens, answers, notes or code |
| Dependencies | Lock files, vulnerability scan, image scan, weekly update proposals |
| Encryption | TLS outside localhost. Encrypted backups. Disk encryption (FileVault) is assumed for the Mac |

## Threat model

Likelihood and impact assume hosted use by several people. For one person at home, most are lower.

| # | Threat | Likelihood | Impact | Main controls | Remaining risk |
|---|---|---|---|---|---|
| T1 | Submitted code escapes the sandbox | Low | Critical | gVisor, no privileges, separate machine, updates | A new kernel or gVisor flaw. Limited to the runner machine |
| T2 | Code uses up the machine | High | Medium | Limits, quotas, leases, cleaner | Slower runs for a while |
| T3 | Code reaches the network or database | Medium | High | No network, no credentials, test 5 | Low |
| T4 | Hidden tests leak | Medium | Medium | Compared outside, output withheld, API test | Verdicts reveal a little with many attempts |
| T5 | Runner taken over | Low | High | No incoming connections, no database access, token limited to jobs | Attacker could forge results and read queued code |
| T6 | Reading another user's data by changing an identifier | Medium | High | Owner filter, automated test for each endpoint | Low |
| T7 | Script injected through notes or content | Medium | High | Structured note format, cleaning, content security policy | Low |
| T8 | Password guessing | Medium | High | Delays, rate limit, common-password check | Passkeys are a later improvement |
| T9 | Hostile content pack | Low | High | Administrator only, schema check, no scripts, size limits | Wrong content |
| T10 | Private data sent to an AI provider | Medium | Medium | Off by default, consent, filter, preview | Filter misses something |
| T11 | Harmful dependency | Medium | High | Lock files, scans, few dependencies | Attack not yet known |
| T12 | Lost or stolen backup | Low | High | Encryption, restore tests | Lost key means lost backup |
| T13 | Administrator misuse | Low | Medium | Audit, no private notes in the application | Someone with server access can read the database |
| T14 | Installation exposed to the internet by mistake | Medium | High | Listens on localhost by default, sign-up closed, warning on the health page | User override |

### Added by Release 1

| Threat | Control |
|---|---|
| Autocomplete analyzes hostile source and uses too much memory | Separate process, no annotation processing, size, time and memory limits, restart when exceeded |
| Recorded steps show hidden test data | Recording accepts only visible or own inputs |
| A module that is off is reached directly | Refused on the server, tested for every endpoint |
| AI review sends private code | Off by default, consent, preview of what is sent, hidden tests never included |

## Privacy

- Personal data is limited to account, profile, learning records, notes and job records. Notes and offers are the most sensitive.
- No analytics or tracking by third parties. Fonts and libraries are served locally.
- Learners who enter employer details in project stories should leave out confidential facts. The editor shows this reminder.
- Hosting for other people creates legal duties that depend on the country. Get advice before that step.

## Before anyone else uses it

1. All 16 sandbox tests pass in mode B or C.
2. Owner and permission tests cover every endpoint.
3. An independent security review is finished and its serious findings are fixed.
4. A restore has been tested.
5. A contact for security reports exists.
