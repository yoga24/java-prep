# 12 Database design

**Release 1:** H2 instead of PostgreSQL, with only the tables of released modules. See ADR-20 in [23 Architecture decisions](23-architecture-decisions.md). The full design below is for PostgreSQL.

96 tables in PostgreSQL 18, one schema per module. All 37 entities named in the brief are included.

## Conventions

- **Keys:** UUID version 7, which sorts by time and can be created on an offline device.
- **Time:** `timestamptz` in UTC. Calendar days use `date` in the user's time zone.
- **Text choices:** `text` with a check constraint, not database enums, because these lists change.
- **JSON:** `jsonb` only for data read as a whole, such as editor documents, diagram scenes and evidence. Anything filtered or joined is a column.
- **Concurrent edits:** `row_version` on editable documents.
- **Foreign key columns** are always indexed, even where the table below does not repeat it.
- **Across modules:** foreign keys are allowed for integrity, but a module never queries another module's tables.
- **Generic references** (`target_type`, `target_id`) appear only for bookmarks, revision, reports and audit. They have no foreign key, so a nightly job reports orphans.

## Content versioning

The rule: **a published version never changes, and every attempt points to a version.**

```mermaid
flowchart LR
  Q[questions: stable identity] -->|current_version_id| V3[version 3, published]
  Q --> V1[version 1, retired]
  Q --> V2[version 2, retired]
  A1[answer, 3 March] --> V1
  A2[answer, 9 June] --> V3
```

1. Topics, questions, problems and scenarios have an identity row and version rows. Assessments, labs, datasets and design exercises use a `version_no` on the row, because they change rarely.
2. Editing a published item creates a draft version. Publishing switches `current_version_id` in one transaction.
3. History screens show the version that was answered, and note when a newer one exists.
4. Each version is marked **minor** (wording) or **major** (meaning). After a major change, mastery is kept but the item returns to revision. After a minor one nothing changes.
5. If a test case was wrong, a new problem version is published and affected submissions can be judged again. The original result stays, and the new one is added beside it.
6. Versions with no references are removed after 2 years.

## Hidden data

Hidden tests, answers and root causes share tables with visible data, so three layers protect them: separate query types that never select those columns, a test that scans every API response for marked sample values, and row filters in the repository layer.

## Growth and maintenance

| Table | Expected at 5 users | At 500 users | Plan |
|---|---|---|---|
| `progress_events` | 50,000 a year | 5 million a year | Partition by month above 20 million rows |
| `coding_submissions` | 5,000 a year | 500,000 a year | Index only |
| `execution_jobs` | Cleared after 30 days | Same | Frequent vacuum |
| `audit_logs` | 20,000 a year | 1 million a year | Partitioned by month from the start |

Deleting a user removes personal rows module by module through an event. Audit rows keep a random token instead of the identity.


## ER overview

Main entities only. The complete diagram follows in parts, one for each module, with every table and foreign key.

```mermaid
erDiagram
  topic_versions |o--o{ topics : current_version_id
  topics ||--o{ topic_versions : topic_id
  users |o--o{ topic_versions : author_id
  users |o--o{ topic_versions : reviewer_id
  topics |o--o{ roadmap_activities : topic_id
  users ||--o{ learning_plans : user_id
  learning_plans ||--o{ plan_activities : plan_id
  roadmap_activities ||--o{ plan_activities : activity_id
  topics ||--o{ questions : topic_id
  users |o--o{ questions : owner_id
  question_versions |o--o{ questions : current_version_id
  questions ||--o{ question_versions : question_id
  users ||--o{ user_answers : user_id
  question_versions ||--o{ user_answers : question_version_id
  topics |o--o{ coding_problems : topic_id
  problem_versions |o--o{ coding_problems : current_version_id
  coding_problems ||--o{ problem_versions : problem_id
  users ||--o{ coding_submissions : user_id
  problem_versions ||--o{ coding_submissions : problem_version_id
  coding_submissions |o--o{ execution_jobs : submission_id
  users ||--o{ execution_jobs : user_id
  execution_jobs ||--o| execution_results : job_id
  users ||--o{ scenario_attempts : user_id
  scenario_versions ||--o{ scenario_attempts : scenario_version_id
  users ||--o{ mock_interviews : user_id
  users |o--o{ mock_interviews : interviewer_id
  mock_interviews ||--o{ interview_items : interview_id
  question_versions |o--o{ interview_items : question_version_id
  problem_versions |o--o{ interview_items : problem_version_id
  users ||--o{ revision_schedules : user_id
  users ||--o{ personal_notes : user_id
  topics |o--o{ personal_notes : topic_id
  users ||--o{ experience_stories : user_id
  users ||--o{ system_design_projects : user_id
  users ||--o{ progress_events : user_id
  topics |o--o{ progress_events : topic_id
  users ||--o{ topic_progress : user_id
  topics ||--o{ topic_progress : topic_id
  users ||--o{ job_applications : user_id
  learning_plans |o--o{ job_applications : plan_id
```

## Complete ER diagram, by module

Boxes without fields belong to another module. Every table except the three join tables has `id uuid` as its primary key.

### Identity and Access

```mermaid
erDiagram
  users {
    uuid id PK
    text email
    text password_hash
    text status
    text failed_sign_ins
    timestamptz locked_until
    timestamptz created_at
  }
  roles {
    uuid id PK
    text code
    text name
    boolean is_system
  }
  permissions {
    uuid id PK
    text code
    text description
  }
  role_permissions {
    uuid role_id PK,FK
    uuid permission_id PK,FK
  }
  user_roles {
    uuid user_id PK,FK
    uuid role_id PK,FK
    uuid granted_by FK
    timestamptz granted_at
  }
  user_identities {
    uuid id PK
    uuid user_id FK
    text provider
    text subject
    timestamptz linked_at
  }
  user_sessions {
    uuid id PK
    uuid user_id FK
    text session_hash
    text device
    text ip_prefix
    timestamptz last_seen_at
    timestamptz expires_at
  }
  roles ||--o{ role_permissions : role_id
  permissions ||--o{ role_permissions : permission_id
  users ||--o{ user_roles : user_id
  roles ||--o{ user_roles : role_id
  users |o--o{ user_roles : granted_by
  users ||--o{ user_identities : user_id
  users ||--o{ user_sessions : user_id
```

### User Profile

```mermaid
erDiagram
  user_profiles {
    uuid id PK
    uuid user_id FK
    text display_name
    int experience_years
    text target_role
    text time_zone
    int daily_minutes
    jsonb preferences
    text onboarding_step
  }
  data_requests {
    uuid id PK
    uuid user_id FK
    text kind
    text status
    uuid file_id
    timestamptz requested_at
    timestamptz complete_after
  }
  users ||--o| user_profiles : user_id
  users ||--o{ data_requests : user_id
```

### Learning Roadmap

```mermaid
erDiagram
  roadmaps {
    uuid id PK
    uuid owner_id FK
    uuid copied_from_id FK
    text slug
    text title
    text source
    boolean is_default
    int weeks
    text visibility
  }
  roadmap_weeks {
    uuid id PK
    uuid roadmap_id FK
    int week_no
    text title
  }
  roadmap_days {
    uuid id PK
    uuid week_id FK
    int day_no
  }
  roadmap_activities {
    uuid id PK
    uuid day_id FK
    uuid topic_id FK
    int position
    text source_text
    boolean is_addition
    text kind
    int minutes
    text target_ref
  }
  learning_plans {
    uuid id PK
    uuid user_id FK
    uuid roadmap_id FK
    text title
    text variant
    date start_date
    date interview_date
    int daily_minutes
    boolean is_primary
    text status
  }
  plan_activities {
    uuid id PK
    uuid plan_id FK
    uuid activity_id FK
    date scheduled_on
    date original_on
    text status
    text skip_reason
    text note
    timestamptz completed_at
    int row_version
  }
  plan_changes {
    uuid id PK
    uuid plan_id FK
    text reason
    jsonb before
    jsonb after
    timestamptz undo_until
  }
  weekly_reviews {
    uuid id PK
    uuid plan_id FK
    int week_no
    jsonb criteria
    text weak_topics
    text notes
  }
  users |o--o{ roadmaps : owner_id
  roadmaps |o--o{ roadmaps : copied_from_id
  roadmaps ||--o{ roadmap_weeks : roadmap_id
  roadmap_weeks ||--o{ roadmap_days : week_id
  roadmap_days ||--o{ roadmap_activities : day_id
  topics |o--o{ roadmap_activities : topic_id
  users ||--o{ learning_plans : user_id
  roadmaps ||--o{ learning_plans : roadmap_id
  learning_plans ||--o{ plan_activities : plan_id
  roadmap_activities ||--o{ plan_activities : activity_id
  learning_plans ||--o{ plan_changes : plan_id
  learning_plans ||--o{ weekly_reviews : plan_id
```

### Content Management

```mermaid
erDiagram
  technologies {
    uuid id PK
    text code
    text name
    int sort_order
    boolean enabled
  }
  topics {
    uuid id PK
    uuid technology_id FK
    uuid current_version_id FK
    text slug
    text status
    int sort_order
  }
  subtopics {
    uuid id PK
    uuid topic_id FK
    text slug
    text title
    int sort_order
  }
  topic_prerequisites {
    uuid topic_id PK,FK
    uuid requires_topic_id PK,FK
    text strength
  }
  topic_versions {
    uuid id PK
    uuid topic_id FK
    uuid author_id FK
    uuid reviewer_id FK
    int version_no
    text title
    int minutes
    text level
    text state
    text checksum
    timestamptz published_at
  }
  learning_contents {
    uuid id PK
    uuid topic_version_id FK
    uuid subtopic_id FK
    text section_code
    text_array modes
    jsonb body
    text plain_text
    tsvector search_vector
  }
  content_reviews {
    uuid id PK
    uuid reviewer_id FK
    text target_type
    uuid target_id
    text decision
    text comment
    timestamptz decided_at
  }
  technologies ||--o{ topics : technology_id
  topic_versions |o--o{ topics : current_version_id
  topics ||--o{ subtopics : topic_id
  topics ||--o{ topic_prerequisites : topic_id
  topics ||--o{ topic_prerequisites : requires_topic_id
  topics ||--o{ topic_versions : topic_id
  users |o--o{ topic_versions : author_id
  users |o--o{ topic_versions : reviewer_id
  topic_versions ||--o{ learning_contents : topic_version_id
  subtopics |o--o{ learning_contents : subtopic_id
  users ||--o{ content_reviews : reviewer_id
```

### Question Bank

```mermaid
erDiagram
  questions {
    uuid id PK
    uuid topic_id FK
    uuid owner_id FK
    uuid current_version_id FK
    text code
    text format
    text status
    text visibility
  }
  question_versions {
    uuid id PK
    uuid question_id FK
    int version_no
    text prompt
    text answer_type
    text short_answer
    text full_answer
    text keywords
    text wrong_answers
    jsonb rubric
    text difficulty
    text experience_level
  }
  question_options {
    uuid id PK
    uuid question_version_id FK
    text label
    text body
    boolean is_correct
    text explanation
    int sort_order
  }
  question_links {
    uuid id PK
    uuid from_question_id FK
    uuid to_question_id FK
    text kind
    int sort_order
  }
  user_answers {
    uuid id PK
    uuid user_id FK
    uuid question_version_id FK
    uuid assessment_attempt_id FK
    text client_key
    jsonb answer
    numeric score
    text self_rating
    boolean revealed_first
    text context
    timestamptz answered_at
  }
  topics ||--o{ questions : topic_id
  users |o--o{ questions : owner_id
  question_versions |o--o{ questions : current_version_id
  questions ||--o{ question_versions : question_id
  question_versions ||--o{ question_options : question_version_id
  questions ||--o{ question_links : from_question_id
  questions ||--o{ question_links : to_question_id
  users ||--o{ user_answers : user_id
  question_versions ||--o{ user_answers : question_version_id
  assessment_attempts |o--o{ user_answers : assessment_attempt_id
```

### Coding Practice

```mermaid
erDiagram
  coding_problems {
    uuid id PK
    uuid topic_id FK
    uuid current_version_id FK
    text slug
    text technology
    text kind
    text category
    text difficulty
    text status
  }
  problem_versions {
    uuid id PK
    uuid problem_id FK
    int version_no
    text statement
    text constraints
    jsonb signature
    jsonb hints
    text comparator
    jsonb limits
  }
  coding_solutions {
    uuid id PK
    uuid problem_version_id FK
    text approach
    text language
    text code
    text explanation
    text time_complexity
    text space_complexity
    text complexity_reason
    boolean is_reference
    boolean is_known_wrong
  }
  coding_test_cases {
    uuid id PK
    uuid problem_version_id FK
    int position
    text visibility
    text category
    text input
    text expected
    numeric weight
  }
  coding_templates {
    uuid id PK
    uuid problem_version_id FK
    text language
    text runtime_versions
    jsonb files
  }
  problem_validations {
    uuid id PK
    uuid problem_version_id FK
    text runtime
    text solutions_passed
    text wrong_solutions_caught
    text edge_cases
    text passed
    jsonb report
    timestamptz checked_at
  }
  coding_drafts {
    uuid id PK
    uuid user_id FK
    uuid problem_id FK
    text language
    jsonb files
    int row_version
    timestamptz saved_at
  }
  coding_draft_versions {
    uuid id PK
    uuid draft_id FK
    jsonb files
    timestamptz saved_at
  }
  user_test_cases {
    uuid id PK
    uuid user_id FK
    uuid problem_id FK
    text input
    text expected
    text label
  }
  coding_submissions {
    uuid id PK
    uuid user_id FK
    uuid problem_version_id FK
    text client_key
    text language
    text runtime
    jsonb files
    text status
    text assistance
    text context
    text time_estimate
    text space_estimate
    timestamptz submitted_at
  }
  topics |o--o{ coding_problems : topic_id
  problem_versions |o--o{ coding_problems : current_version_id
  coding_problems ||--o{ problem_versions : problem_id
  problem_versions ||--o{ coding_solutions : problem_version_id
  problem_versions ||--o{ coding_test_cases : problem_version_id
  problem_versions ||--o{ coding_templates : problem_version_id
  problem_versions ||--o{ problem_validations : problem_version_id
  users ||--o{ coding_drafts : user_id
  coding_problems ||--o{ coding_drafts : problem_id
  coding_drafts ||--o{ coding_draft_versions : draft_id
  users ||--o{ user_test_cases : user_id
  coding_problems ||--o{ user_test_cases : problem_id
  users ||--o{ coding_submissions : user_id
  problem_versions ||--o{ coding_submissions : problem_version_id
```

### Code Execution

```mermaid
erDiagram
  execution_jobs {
    uuid id PK
    uuid submission_id FK
    uuid user_id FK
    text kind
    text state
    int priority
    int attempts
    timestamptz lease_until
    uuid worker_id
    jsonb payload
    jsonb limits
    timestamptz created_at
  }
  execution_results {
    uuid id PK
    uuid job_id FK
    text verdict
    text compile_output
    int tests_passed
    int tests_total
    int wall_ms
    int cpu_ms
    int memory_kb
    text infrastructure_reason
  }
  execution_traces {
    uuid id PK
    uuid job_id FK
    uuid solution_id FK
    text input
    jsonb steps
    text step_count
    text truncated
    timestamptz expires_at
  }
  execution_test_results {
    uuid id PK
    uuid result_id FK
    uuid test_case_id FK
    int position
    text verdict
    int wall_ms
    int memory_kb
    text output
  }
  language_runtimes {
    uuid id PK
    text language
    text version
    text image_digest
    text compile_command
    text run_command
    text_array capabilities
    jsonb default_limits
    boolean enabled
  }
  usage_counters {
    uuid id PK
    uuid user_id FK
    text scope
    text window_start
    int used
  }
  coding_submissions |o--o{ execution_jobs : submission_id
  users ||--o{ execution_jobs : user_id
  execution_jobs ||--o| execution_results : job_id
  execution_jobs ||--o| execution_traces : job_id
  coding_solutions |o--o{ execution_traces : solution_id
  execution_results ||--o{ execution_test_results : result_id
  coding_test_cases |o--o{ execution_test_results : test_case_id
  users ||--o{ usage_counters : user_id
```

### Labs and Production Scenarios

```mermaid
erDiagram
  labs {
    uuid id PK
    uuid topic_id FK
    text slug
    text kind
    text title
    text difficulty
    jsonb start_files
    jsonb checks
    int version_no
  }
  sql_datasets {
    uuid id PK
    text slug
    text engine
    text schema_sql
    text seed_sql
    int version_no
  }
  lab_sessions {
    uuid id PK
    uuid user_id FK
    uuid lab_id FK
    uuid dataset_id FK
    text state
    jsonb files
    jsonb last_result
    timestamptz expires_at
  }
  saved_queries {
    uuid id PK
    uuid user_id FK
    uuid dataset_id FK
    text title
    text sql_text
  }
  production_scenarios {
    uuid id PK
    uuid topic_id FK
    uuid current_version_id FK
    text slug
    int source_no
    text kind
    text status
  }
  scenario_versions {
    uuid id PK
    uuid scenario_id FK
    int version_no
    text context
    jsonb evidence
    jsonb options
    text root_cause
    text resolution
    jsonb rubric
  }
  scenario_attempts {
    uuid id PK
    uuid user_id FK
    uuid scenario_version_id FK
    jsonb steps
    text diagnosis
    jsonb scores
    numeric total
    text state
    timestamptz completed_at
  }
  topics |o--o{ labs : topic_id
  users ||--o{ lab_sessions : user_id
  labs |o--o{ lab_sessions : lab_id
  sql_datasets |o--o{ lab_sessions : dataset_id
  users ||--o{ saved_queries : user_id
  sql_datasets ||--o{ saved_queries : dataset_id
  topics |o--o{ production_scenarios : topic_id
  scenario_versions |o--o{ production_scenarios : current_version_id
  production_scenarios ||--o{ scenario_versions : scenario_id
  users ||--o{ scenario_attempts : user_id
  scenario_versions ||--o{ scenario_attempts : scenario_version_id
```

### Assessments

```mermaid
erDiagram
  assessments {
    uuid id PK
    uuid topic_id FK
    uuid owner_id FK
    text slug
    text kind
    text title
    int minutes
    text pass_mark
    jsonb rules
    int version_no
    text status
  }
  assessment_questions {
    uuid id PK
    uuid assessment_id FK
    uuid question_version_id FK
    int position
    numeric weight
  }
  assessment_attempts {
    uuid id PK
    uuid user_id FK
    uuid assessment_id FK
    jsonb question_order
    text state
    numeric score
    timestamptz started_at
    timestamptz finished_at
    int paused_seconds
  }
  topics |o--o{ assessments : topic_id
  users |o--o{ assessments : owner_id
  assessments ||--o{ assessment_questions : assessment_id
  question_versions ||--o{ assessment_questions : question_version_id
  users ||--o{ assessment_attempts : user_id
  assessments ||--o{ assessment_attempts : assessment_id
```

### Mock Interviews

```mermaid
erDiagram
  mock_interviews {
    uuid id PK
    uuid user_id FK
    uuid interviewer_id FK
    text type
    text level
    text technologies
    int minutes
    text mode
    text state
    timestamptz started_at
    timestamptz finished_at
  }
  interview_items {
    uuid id PK
    uuid interview_id FK
    uuid question_version_id FK
    uuid problem_version_id FK
    int position
    text section
    int planned_minutes
  }
  interview_responses {
    uuid id PK
    uuid item_id FK
    uuid submission_id FK
    text answer_text
    text transcript
    int duration_seconds
    uuid recording_file_id
  }
  interview_feedback {
    uuid id PK
    uuid interview_id FK
    uuid response_id FK
    uuid author_id FK
    text source
    text skill
    text rating
    text evidence
    text improvement
    boolean is_private
  }
  interview_invites {
    uuid id PK
    uuid interview_id FK
    text token_hash
    timestamptz expires_at
    timestamptz used_at
  }
  users ||--o{ mock_interviews : user_id
  users |o--o{ mock_interviews : interviewer_id
  mock_interviews ||--o{ interview_items : interview_id
  question_versions |o--o{ interview_items : question_version_id
  problem_versions |o--o{ interview_items : problem_version_id
  interview_items ||--o| interview_responses : item_id
  coding_submissions |o--o{ interview_responses : submission_id
  mock_interviews ||--o{ interview_feedback : interview_id
  interview_responses |o--o{ interview_feedback : response_id
  users |o--o{ interview_feedback : author_id
  mock_interviews ||--o{ interview_invites : interview_id
```

### System Design

```mermaid
erDiagram
  design_exercises {
    uuid id PK
    uuid topic_id FK
    text slug
    text title
    text brief
    jsonb reference
    jsonb rubric
    int version_no
  }
  system_design_projects {
    uuid id PK
    uuid user_id FK
    uuid exercise_id FK
    text title
    jsonb steps
    jsonb scene
    text outline
    int timed_minutes
    int elapsed_seconds
    text state
    int row_version
  }
  design_versions {
    uuid id PK
    uuid project_id FK
    int version_no
    text label
    jsonb scene
    jsonb steps
  }
  topics |o--o{ design_exercises : topic_id
  users ||--o{ system_design_projects : user_id
  design_exercises |o--o{ system_design_projects : exercise_id
  system_design_projects ||--o{ design_versions : project_id
```

### AI Integration

```mermaid
erDiagram
  ai_provider_configs {
    uuid id PK
    uuid owner_id FK
    text provider
    text model
    text base_url
    text secret_ref
    numeric monthly_cap
    boolean enabled
    jsonb prices
  }
  ai_consents {
    uuid id PK
    uuid user_id FK
    text provider
    text data_kinds
    timestamptz granted_at
    timestamptz withdrawn_at
  }
  ai_conversations {
    uuid id PK
    uuid user_id FK
    text title
    text context_type
    text context_ref
    timestamptz retention_until
  }
  ai_messages {
    uuid id PK
    uuid conversation_id FK
    text role
    text content
    jsonb citations
    text feedback
  }
  ai_usage {
    uuid id PK
    uuid user_id FK
    uuid config_id FK
    text feature
    text model
    int input_tokens
    int output_tokens
    numeric estimated_cost
    int latency_ms
    text outcome
  }
  users |o--o{ ai_provider_configs : owner_id
  users ||--o{ ai_consents : user_id
  users ||--o{ ai_conversations : user_id
  ai_conversations ||--o{ ai_messages : conversation_id
  users ||--o{ ai_usage : user_id
  ai_provider_configs |o--o{ ai_usage : config_id
```

### Revision Engine

```mermaid
erDiagram
  revision_schedules {
    uuid id PK
    uuid user_id FK
    text item_type
    uuid item_id
    date due_on
    int interval_days
    numeric ease
    int lapses
    text algorithm_version
    text state
  }
  revision_reviews {
    uuid id PK
    uuid schedule_id FK
    text client_key
    text rating
    text previous_interval
    text next_interval
    boolean assisted
    timestamptz reviewed_at
  }
  flashcard_decks {
    uuid id PK
    uuid user_id FK
    uuid topic_id FK
    text title
    text kind
  }
  flashcards {
    uuid id PK
    uuid deck_id FK
    text front
    text back
    text source_type
    uuid source_id
    text source_version
  }
  users ||--o{ revision_schedules : user_id
  revision_schedules ||--o{ revision_reviews : schedule_id
  users |o--o{ flashcard_decks : user_id
  topics |o--o{ flashcard_decks : topic_id
  flashcard_decks ||--o{ flashcards : deck_id
```

### Notes and Bookmarks

```mermaid
erDiagram
  note_folders {
    uuid id PK
    uuid user_id FK
    uuid parent_id FK
    text name
    int sort_order
  }
  personal_notes {
    uuid id PK
    uuid user_id FK
    uuid folder_id FK
    uuid topic_id FK
    text title
    jsonb body
    text plain_text
    tsvector search_vector
    text_array tags
    boolean is_favorite
    int row_version
    timestamptz deleted_at
  }
  note_versions {
    uuid id PK
    uuid note_id FK
    int version_no
    jsonb body
    timestamptz saved_at
  }
  experience_stories {
    uuid id PK
    uuid user_id FK
    text kind
    text title
    text situation
    text task
    text action
    text result
    jsonb extra
    boolean is_simulated
    int rehearsals
    text status
  }
  annotations {
    uuid id PK
    uuid user_id FK
    uuid topic_version_id FK
    text section_code
    text quote
    text prefix
    text suffix
    text color
    text comment
    boolean is_placed
  }
  bookmarks {
    uuid id PK
    uuid user_id FK
    text target_type
    uuid target_id
    text section_code
  }
  files {
    uuid id PK
    uuid owner_id FK
    text storage_key
    text media_type
    int bytes
    text sha256
    text purpose
    timestamptz delete_after
  }
  users ||--o{ note_folders : user_id
  note_folders |o--o{ note_folders : parent_id
  users ||--o{ personal_notes : user_id
  note_folders |o--o{ personal_notes : folder_id
  topics |o--o{ personal_notes : topic_id
  personal_notes ||--o{ note_versions : note_id
  users ||--o{ experience_stories : user_id
  users ||--o{ annotations : user_id
  topic_versions ||--o{ annotations : topic_version_id
  users ||--o{ bookmarks : user_id
  users ||--o{ files : owner_id
```

### Progress Tracking

```mermaid
erDiagram
  progress_events {
    uuid id PK
    uuid user_id FK
    uuid topic_id FK
    text client_key
    text kind
    text subject_type
    uuid subject_id
    text outcome
    numeric score
    text assistance
    timestamptz occurred_at
  }
  topic_progress {
    uuid id PK
    uuid user_id FK
    uuid topic_id FK
    text state
    jsonb reading_position
    timestamptz last_event_at
    text reason
  }
  study_sessions {
    uuid id PK
    uuid user_id FK
    uuid topic_id FK
    timestamptz started_at
    int active_seconds
    text source
    text activity_ref
  }
  users ||--o{ progress_events : user_id
  topics |o--o{ progress_events : topic_id
  users ||--o{ topic_progress : user_id
  topics ||--o{ topic_progress : topic_id
  users ||--o{ study_sessions : user_id
  topics |o--o{ study_sessions : topic_id
```

### Analytics

```mermaid
erDiagram
  daily_statistics {
    uuid id PK
    uuid user_id FK
    date day
    int active_minutes
    text activities_done
    text problems_solved
    numeric accuracy
    jsonb by_technology
  }
  readiness_snapshots {
    uuid id PK
    uuid user_id FK
    text model_version
    jsonb weights
    jsonb parts
    numeric total
    timestamptz calculated_at
  }
  readiness_checks {
    uuid id PK
    uuid user_id FK
    int check_no
    text state
    text evidence_ref
    timestamptz confirmed_at
    date refresh_on
  }
  user_achievements {
    uuid id PK
    uuid user_id FK
    text code
    timestamptz earned_at
  }
  users ||--o{ daily_statistics : user_id
  users ||--o{ readiness_snapshots : user_id
  users ||--o{ readiness_checks : user_id
  users ||--o{ user_achievements : user_id
```

### Notifications

```mermaid
erDiagram
  notifications {
    uuid id PK
    uuid user_id FK
    text kind
    text title
    text body
    text action_ref
    timestamptz read_at
    text dedupe_key
  }
  notification_preferences {
    uuid id PK
    uuid user_id FK
    text kind
    boolean in_app
    boolean browser
    boolean email
    text quiet_from
    text quiet_to
  }
  users ||--o{ notifications : user_id
  users ||--o{ notification_preferences : user_id
```

### Job Tracker

```mermaid
erDiagram
  job_applications {
    uuid id PK
    uuid user_id FK
    uuid resume_file_id FK
    uuid plan_id FK
    text company
    text role
    text description
    text status
    text required_skills
    text source_url
    date next_step_on
  }
  interview_rounds {
    uuid id PK
    uuid application_id FK
    int round_no
    text kind
    timestamptz starts_at
    text time_zone
    int minutes
    text outcome
    text feedback
  }
  interview_questions_asked {
    uuid id PK
    uuid round_id FK
    uuid question_id FK
    text question_text
    text my_answer
    text reflection
  }
  job_offers {
    uuid id PK
    uuid application_id FK
    numeric amount
    text currency
    text benefits
    text respond_by
    text decision
  }
  users ||--o{ job_applications : user_id
  files |o--o{ job_applications : resume_file_id
  learning_plans |o--o{ job_applications : plan_id
  job_applications ||--o{ interview_rounds : application_id
  interview_rounds ||--o{ interview_questions_asked : round_id
  questions |o--o{ interview_questions_asked : question_id
  job_applications ||--o| job_offers : application_id
```

### Administration

```mermaid
erDiagram
  feature_flags {
    uuid id PK
    uuid updated_by FK
    text code
    int release_no
    text_array requires
    boolean enabled
    text description
  }
  sharing_grants {
    uuid id PK
    uuid learner_id FK
    uuid mentor_id FK
    text scope
    timestamptz granted_at
    timestamptz withdrawn_at
  }
  users |o--o{ feature_flags : updated_by
  users ||--o{ sharing_grants : learner_id
  users ||--o{ sharing_grants : mentor_id
```

### Audit and Reporting

```mermaid
erDiagram
  audit_logs {
    uuid id PK
    text actor_token
    text action
    text target_type
    uuid target_id
    text outcome
    uuid trace_id
    jsonb details
    timestamptz occurred_at
  }
  issue_reports {
    uuid id PK
    uuid reporter_id FK
    text target_type
    uuid target_id
    text target_version
    text kind
    text message
    text state
    text resolution
  }
  users |o--o{ issue_reports : reporter_id
```

## Entity reference

**Primary key:** `id uuid`, version 7, unless the unique column says "(primary key)". Every table also has `created_at`, and changeable ones `updated_at`. **Bold** names come from the brief. A foreign key marked "?" is optional.

### Identity and Access

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`users`** | A person who can sign in | email, password_hash, status, failed_sign_ins, locked_until, created_at | None | ai_consents, ai_conversations, ai_provider_configs, ai_usage, annotations, assessment_attempts and 43 more | lower(email) | status | Until deleted, plus 7 days to cancel | Owner reads. Admin manages status, never the hash |
| **`roles`** | Named set of permissions | code, name, is_system | None | role_permissions, user_roles | code | None | Permanent | All read, admin changes |
| **`permissions`** | One action that can be allowed | code, description | None | role_permissions | code | None | Permanent, changes only with a release | Admin reads |
| `role_permissions` | Permissions in a role | None | `role_id` → `roles`<br>`permission_id` → `permissions` | None | role_id + permission_id (primary key) | permission_id | With the role | Admin |
| `user_roles` | Roles of a user | granted_at | `user_id` → `users`<br>`role_id` → `roles`<br>`granted_by` → `users`? | None | user_id + role_id (primary key) | role_id | With the user | Admin |
| `user_identities` | Link to an external sign-in | provider, subject, linked_at | `user_id` → `users` | None | provider + subject | user_id | With the user | Owner, admin sees provider only |
| `user_sessions` | Server-side sign-in session | session_hash, device, ip_prefix, last_seen_at, expires_at | `user_id` → `users` | None | session_hash | user_id, expires_at | Removed 7 days after expiry | Owner |

### User Profile

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`user_profiles`** | Experience, target and preferences | display_name, experience_years, target_role, time_zone, daily_minutes, preferences (jsonb), onboarding_step | `user_id` → `users` | None | user_id | None | With the user | Owner |
| `data_requests` | Export and deletion requests | kind, status, file_id, requested_at, complete_after | `user_id` → `users` | None | One open request per user and kind (partial) | status + complete_after | Export file 7 days, record 365 days | Owner, admin sees status |

### Learning Roadmap

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`roadmaps`** | Reusable plan template | slug, title, source, is_default, weeks, visibility | `owner_id` → `users`?<br>`copied_from_id` → `roadmaps`? | learning_plans, roadmap_weeks, roadmaps | owner_id + slug | visibility | Until deleted | All read shared, owner reads private |
| **`roadmap_weeks`** | Week of a template | week_no, title | `roadmap_id` → `roadmaps` | roadmap_days | roadmap_id + week_no | None | With the roadmap | As the roadmap |
| **`roadmap_days`** | Day of a template | day_no | `week_id` → `roadmap_weeks` | roadmap_activities | week_id + day_no | None | With the roadmap | As the roadmap |
| `roadmap_activities` | One line of the checklist | position, source_text, is_addition, kind (topic, coding, questions, mock, story, review), minutes, target_ref | `day_id` → `roadmap_days`<br>`topic_id` → `topics`? | plan_activities | day_id + position | topic_id | With the roadmap | As the roadmap. source_text cannot be edited on the default |
| `learning_plans` | A user's dated use of a roadmap | title, variant, start_date, interview_date, daily_minutes, is_primary, status | `user_id` → `users`<br>`roadmap_id` → `roadmaps` | job_applications, plan_activities, plan_changes, weekly_reviews | user_id where is_primary (partial) | user_id + status | Until deleted | Owner, mentor if shared |
| `plan_activities` | Scheduled activity with status | scheduled_on, original_on, status, skip_reason, note, completed_at, row_version | `plan_id` → `learning_plans`<br>`activity_id` → `roadmap_activities` | None | plan_id + activity_id | plan_id + scheduled_on, plan_id + status | With the plan | Owner, mentor if shared |
| `plan_changes` | Schedule changes, for preview and undo | reason, before (jsonb), after (jsonb), undo_until | `plan_id` → `learning_plans` | None | None | plan_id + created_at | 90 days | Owner |
| `weekly_reviews` | The six review criteria and notes | week_no, criteria (jsonb), weak_topics, notes | `plan_id` → `learning_plans` | None | plan_id + week_no | None | With the plan | Owner, mentor if shared |

### Content Management

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `technologies` | Java, Spring, SQL and others | code, name, sort_order, enabled | None | topics | code | enabled + sort_order | Permanent | All read, author changes |
| **`topics`** | Stable identity of a topic | slug, status, sort_order | `technology_id` → `technologies`<br>`current_version_id` → `topic_versions`? | assessments, coding_problems, design_exercises, flashcard_decks, labs, personal_notes and 9 more | technology_id + slug | technology_id + sort_order | Retired, never deleted | All read published |
| **`subtopics`** | Part of a topic that can be planned or tested | slug, title, sort_order | `topic_id` → `topics` | learning_contents | topic_id + slug | topic_id + sort_order | With the topic | All read |
| `topic_prerequisites` | Order between topics | strength (required, helpful) | `topic_id` → `topics`<br>`requires_topic_id` → `topics` | None | topic_id + requires_topic_id (primary key) | requires_topic_id | With the topic | All read. Cycles rejected by the service |
| `topic_versions` | Immutable published edition of a topic | version_no, title, minutes, level (core, extended, showcase), state, checksum, published_at | `topic_id` → `topics`<br>`author_id` → `users`?<br>`reviewer_id` → `users`? | annotations, learning_contents, topics | topic_id + version_no | topic_id + state | Kept while any attempt or note refers to it, at least 2 years | All read published, author reads own draft |
| **`learning_contents`** | One section of a topic version | section_code (1 to 27), modes (text[]), body (jsonb), plain_text, search_vector | `topic_version_id` → `topic_versions`<br>`subtopic_id` → `subtopics`? | None | topic_version_id + section_code + subtopic_id | GIN on search_vector | With the version | As the version |
| `content_reviews` | Review decision and comments | target_type, target_id, decision, comment, decided_at | `reviewer_id` → `users` | None | None | target_type + target_id | Permanent | Author and reviewers |

### Question Bank

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`questions`** | Stable identity of a question | code, format, status, visibility | `topic_id` → `topics`<br>`owner_id` → `users`?<br>`current_version_id` → `question_versions`? | interview_questions_asked, question_links, question_versions | code | topic_id + status | Retired, never deleted | All read published, owner reads private |
| `question_versions` | Immutable edition of a question | version_no, prompt, answer_type, short_answer, full_answer, keywords, wrong_answers, rubric (jsonb), difficulty, experience_level | `question_id` → `questions` | assessment_questions, interview_items, question_options, questions, user_answers | question_id + version_no | difficulty + experience_level | Kept while answers refer to it | Prompt to all. Answer fields only after an attempt or reveal |
| **`question_options`** | Choice of a multiple-choice question | label, body, is_correct, explanation, sort_order | `question_version_id` → `question_versions` | None | question_version_id + label | None | With the version | is_correct only after an attempt |
| `question_links` | Follow-up and related questions | kind (follow_up, cross, related), sort_order | `from_question_id` → `questions`<br>`to_question_id` → `questions` | None | from_question_id + to_question_id + kind | to_question_id | With the question | All read |
| **`user_answers`** | One attempt at a question | client_key, answer (jsonb), score, self_rating, revealed_first, context, answered_at | `user_id` → `users`<br>`question_version_id` → `question_versions`<br>`assessment_attempt_id` → `assessment_attempts`? | None | user_id + client_key | user_id + question_version_id + answered_at | Until the user deletes | Owner |

### Coding Practice

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`coding_problems`** | Stable identity of a problem | slug, technology, kind (method, class, fix, refactor, tests, optimize, concurrent), category, difficulty, status | `topic_id` → `topics`?<br>`current_version_id` → `problem_versions`? | coding_drafts, problem_versions, user_test_cases | slug | category + difficulty + status | Retired, never deleted | All read published |
| `problem_versions` | Immutable edition of a problem | version_no, statement, constraints, signature (jsonb), hints (jsonb), comparator, limits (jsonb) | `problem_id` → `coding_problems` | coding_problems, coding_solutions, coding_submissions, coding_templates, coding_test_cases, interview_items and 1 more | problem_id + version_no | None | Kept while submissions refer to it | All read published. Hints one at a time |
| `coding_solutions` | Brute-force and optimized approaches | approach, language, code, explanation, time_complexity, space_complexity, complexity_reason, is_reference, is_known_wrong | `problem_version_id` → `problem_versions` | execution_traces | problem_version_id + approach + language | None | With the version | After reveal. Reference only for authors |
| **`coding_test_cases`** | Visible and hidden tests | position, visibility, category, input, expected, weight | `problem_version_id` → `problem_versions` | execution_test_results | problem_version_id + position | problem_version_id + visibility | With the version | Hidden rows: authors, reviewers and the judge only |
| **`coding_templates`** | Starter code per language | language, runtime_versions, files (jsonb) | `problem_version_id` → `problem_versions` | None | problem_version_id + language | None | With the version | All read |
| `problem_validations` | Proof that a problem was checked | runtime, solutions_passed, wrong_solutions_caught, edge_cases, passed, report (jsonb), checked_at | `problem_version_id` → `problem_versions` | None | problem_version_id + runtime + checked_at | None | With the version | Authors, administrator |
| **`coding_drafts`** | Unsubmitted code | language, files (jsonb), row_version, saved_at | `user_id` → `users`<br>`problem_id` → `coding_problems` | coding_draft_versions | user_id + problem_id + language | user_id + saved_at | Latest 20 versions, 180 days after last edit | Owner |
| `coding_draft_versions` | Earlier states of a draft | files (jsonb), saved_at | `draft_id` → `coding_drafts` | None | None | draft_id + saved_at | Latest 20 | Owner |
| `user_test_cases` | Tests written by the learner | input, expected, label | `user_id` → `users`<br>`problem_id` → `coding_problems` | None | None | user_id + problem_id | Until deleted | Owner |
| **`coding_submissions`** | A submitted solution | client_key, language, runtime, files (jsonb), status, assistance (none, hint, editorial), context, time_estimate, space_estimate, submitted_at | `user_id` → `users`<br>`problem_version_id` → `problem_versions` | execution_jobs, interview_responses | user_id + client_key | user_id + problem_version_id + submitted_at, status | Until the user deletes | Owner, interviewer if shared |

### Code Execution

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `execution_jobs` | Queue entry for the runner | kind (run, submit, sql, lab), state, priority, attempts, lease_until, worker_id, payload (jsonb), limits (jsonb), created_at | `submission_id` → `coding_submissions`?<br>`user_id` → `users` | execution_results, execution_traces | submission_id + attempts | state + priority + created_at (partial on waiting) | 30 days after finishing | System. Owner sees state |
| **`execution_results`** | Outcome of a job | verdict, compile_output, tests_passed, tests_total, wall_ms, cpu_ms, memory_kb, infrastructure_reason | `job_id` → `execution_jobs` | execution_test_results | job_id | verdict | With the submission, run-only 30 days | Owner |
| `execution_traces` | Recorded steps for a dry run | input, steps (jsonb), step_count, truncated, expires_at | `job_id` → `execution_jobs`<br>`solution_id` → `coding_solutions`? | None | job_id | expires_at | 30 days. Kept with the version for a published approach | Owner. All read traces of published approaches |
| `execution_test_results` | Outcome of one test | position, verdict, wall_ms, memory_kb, output (visible tests only) | `result_id` → `execution_results`<br>`test_case_id` → `coding_test_cases`? | None | result_id + position | None | With the result | Owner. No hidden input or output is stored |
| `language_runtimes` | Adapter definition | language, version, image_digest, compile_command, run_command, capabilities (text[]), default_limits (jsonb), enabled | None | None | language + version | enabled | Permanent | All read name, admin changes |
| `usage_counters` | Quota counters | scope, window_start, used | `user_id` → `users` | None | user_id + scope + window_start | window_start | 7 days | System |

### Labs and Production Scenarios

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `labs` | Lab definition | slug, kind, title, difficulty, start_files (jsonb), checks (jsonb), version_no | `topic_id` → `topics`? | lab_sessions | slug + version_no | kind | Retired, never deleted | All read published. Checks hidden |
| `sql_datasets` | Seed schema and data | slug, engine, schema_sql, seed_sql, version_no | None | lab_sessions, saved_queries | slug + engine + version_no | None | Permanent | All read |
| `lab_sessions` | A user's work in a lab or playground | state, files (jsonb), last_result (jsonb), expires_at | `user_id` → `users`<br>`lab_id` → `labs`?<br>`dataset_id` → `sql_datasets`? | None | None | user_id + state, expires_at | 90 days after last use | Owner |
| `saved_queries` | Named SQL queries | title, sql_text | `user_id` → `users`<br>`dataset_id` → `sql_datasets` | None | user_id + dataset_id + title | None | Until deleted | Owner |
| **`production_scenarios`** | Stable identity of a scenario | slug, source_no (1 to 12 for the checklist), kind (incident, walkthrough), status | `topic_id` → `topics`?<br>`current_version_id` → `scenario_versions`? | scenario_versions | slug | status | Retired, never deleted | All read published |
| `scenario_versions` | Immutable edition of a scenario | version_no, context, evidence (jsonb), options (jsonb), root_cause, resolution, rubric (jsonb) | `scenario_id` → `production_scenarios` | production_scenarios, scenario_attempts | scenario_id + version_no | None | Kept while attempts refer to it | root_cause and resolution only after a diagnosis |
| `scenario_attempts` | Investigation record | steps (jsonb), diagnosis, scores (jsonb), total, state, completed_at | `user_id` → `users`<br>`scenario_version_id` → `scenario_versions` | None | None | user_id + scenario_version_id | Until deleted | Owner |

### Assessments

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`assessments`** | Topic, weekly or custom test | slug, kind, title, minutes, pass_mark, rules (jsonb), version_no, status | `topic_id` → `topics`?<br>`owner_id` → `users`? | assessment_attempts, assessment_questions | slug + version_no | kind + status | Kept while attempts refer to it | All read published, owner reads own |
| `assessment_questions` | Fixed questions of an assessment | position, weight | `assessment_id` → `assessments`<br>`question_version_id` → `question_versions` | None | assessment_id + position | question_version_id | With the assessment | Prompt only during the attempt |
| **`assessment_attempts`** | One sitting | question_order (jsonb), state, score, started_at, finished_at, paused_seconds | `user_id` → `users`<br>`assessment_id` → `assessments` | user_answers | One running attempt per user and assessment (partial) | user_id + finished_at | Until deleted | Owner, mentor if shared |

### Mock Interviews

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`mock_interviews`** | One session and its setup | type, level, technologies, minutes, mode (self, partner, live, ai), state, started_at, finished_at | `user_id` → `users`<br>`interviewer_id` → `users`? | interview_feedback, interview_invites, interview_items | None | user_id + started_at | Until deleted | Owner, invited interviewer |
| `interview_items` | Questions chosen for the session | position, section, planned_minutes | `interview_id` → `mock_interviews`<br>`question_version_id` → `question_versions`?<br>`problem_version_id` → `problem_versions`? | interview_responses | interview_id + position | None | With the interview | Candidate sees the current one, interviewer sees all |
| **`interview_responses`** | Answer to an item | answer_text, transcript, duration_seconds, recording_file_id | `item_id` → `interview_items`<br>`submission_id` → `coding_submissions`? | interview_feedback | item_id | None | With the interview, recording 30 days | Owner, interviewer |
| **`interview_feedback`** | Rating of a response or whole session | source (self, interviewer, ai), skill, rating, evidence, improvement, is_private | `interview_id` → `mock_interviews`<br>`response_id` → `interview_responses`?<br>`author_id` → `users`? | None | response_id + source + skill | interview_id + source | With the interview | Owner except private notes |
| `interview_invites` | Single-use link to a shared session | token_hash, expires_at, used_at | `interview_id` → `mock_interviews` | None | token_hash | expires_at | 7 days after expiry | Owner |

### System Design

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `design_exercises` | Design problem with reference | slug, title, brief, reference (jsonb), rubric (jsonb), version_no | `topic_id` → `topics`? | system_design_projects | slug + version_no | None | Retired, never deleted | All read brief. Reference after an attempt |
| **`system_design_projects`** | A user's design | title, steps (jsonb), scene (jsonb), outline, timed_minutes, elapsed_seconds, state, row_version | `user_id` → `users`<br>`exercise_id` → `design_exercises`? | design_versions | None | user_id + updated_at | Trash 30 days | Owner, interviewer if shared |
| `design_versions` | Earlier states | version_no, label, scene (jsonb), steps (jsonb) | `project_id` → `system_design_projects` | None | project_id + version_no | None | Latest 50 | Owner |

### AI Integration

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `ai_provider_configs` | Provider or local model | provider, model, base_url, secret_ref, monthly_cap, enabled, prices (jsonb) | `owner_id` → `users`? | ai_usage | owner_id + provider + model | enabled | Until deleted | Owner or admin. Key never returned |
| `ai_consents` | What the user agreed to | provider, data_kinds, granted_at, withdrawn_at | `user_id` → `users` | None | One active per user and provider (partial) | None | 365 days after withdrawal | Owner |
| **`ai_conversations`** | Thread with its context | title, context_type, context_ref, retention_until | `user_id` → `users` | ai_messages | None | user_id + updated_at | 90 days by default, user can change | Owner only |
| `ai_messages` | One message | role, content, citations (jsonb), feedback | `conversation_id` → `ai_conversations` | None | None | conversation_id + created_at | With the conversation | Owner only |
| `ai_usage` | Tokens and cost per request | feature, model, input_tokens, output_tokens, estimated_cost, latency_ms, outcome | `user_id` → `users`<br>`config_id` → `ai_provider_configs`? | None | None | user_id + created_at | 13 months, no message text | Owner, admin sees totals |

### Revision Engine

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`revision_schedules`** | Next review of anything that can be recalled | item_type, item_id, due_on, interval_days, ease, lapses, algorithm_version, state | `user_id` → `users` | revision_reviews | user_id + item_type + item_id | user_id + due_on (partial on active) | Until deleted | Owner |
| `revision_reviews` | One review, append only | client_key, rating, previous_interval, next_interval, assisted, reviewed_at | `schedule_id` → `revision_schedules` | None | schedule_id + client_key | schedule_id + reviewed_at | Until deleted | Owner |
| `flashcard_decks` | Group of cards | title, kind (content, personal, mistakes) | `user_id` → `users`?<br>`topic_id` → `topics`? | flashcards | user_id + title | topic_id | Until deleted | All read content decks, owner reads own |
| **`flashcards`** | Question and answer card | front, back, source_type, source_id, source_version | `deck_id` → `flashcard_decks` | None | None | deck_id, source_type + source_id | With the deck | As the deck |

### Notes and Bookmarks

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `note_folders` | Folder tree | name, sort_order | `user_id` → `users`<br>`parent_id` → `note_folders`? | note_folders, personal_notes | user_id + parent_id + name | None | Trash 30 days | Owner only |
| **`personal_notes`** | Note in a rich format with plain text | title, body (jsonb), plain_text, search_vector, tags (text[]), is_favorite, row_version, deleted_at | `user_id` → `users`<br>`folder_id` → `note_folders`?<br>`topic_id` → `topics`? | note_versions | None | user_id + updated_at, GIN on search_vector, GIN on tags | Trash 30 days | Owner only |
| `note_versions` | Earlier states | version_no, body (jsonb), saved_at | `note_id` → `personal_notes` | None | note_id + version_no | None | 90 days | Owner only |
| `experience_stories` | Project and STAR stories | kind, title, situation, task, action, result, extra (jsonb), is_simulated, rehearsals, status | `user_id` → `users` | None | None | user_id + kind | Trash 30 days | Owner only |
| `annotations` | Highlight or comment on content | section_code, quote, prefix, suffix, color, comment, is_placed | `user_id` → `users`<br>`topic_version_id` → `topic_versions` | None | None | user_id + topic_version_id | Until deleted | Owner only |
| **`bookmarks`** | Saved item of any type | target_type, target_id, section_code | `user_id` → `users` | None | user_id + target_type + target_id + section_code | user_id + created_at | Until deleted | Owner only |
| `files` | Stored file, its place and checksum | storage_key, media_type, bytes, sha256, purpose, delete_after | `owner_id` → `users` | job_applications | storage_key | owner_id, delete_after | By purpose | Owner only |

### Progress Tracking

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `progress_events` | Evidence, append only | client_key, kind, subject_type, subject_id, outcome, score, assistance, occurred_at | `user_id` → `users`<br>`topic_id` → `topics`? | None | user_id + client_key | user_id + occurred_at, user_id + topic_id | Until the user deletes | Owner, mentor if shared |
| **`topic_progress`** | Current state, rebuilt from events | state, reading_position (jsonb), last_event_at, reason | `user_id` → `users`<br>`topic_id` → `topics` | None | user_id + topic_id | user_id + state | With the user | Owner, mentor if shared |
| **`study_sessions`** | Active study time | started_at, active_seconds, source (measured, manual), activity_ref | `user_id` → `users`<br>`topic_id` → `topics`? | None | None | user_id + started_at | Until deleted | Owner |

### Analytics

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `daily_statistics` | Totals per user and day | day, active_minutes, activities_done, problems_solved, accuracy, by_technology (jsonb) | `user_id` → `users` | None | user_id + day | None | Rebuilt from events | Owner, mentor if shared |
| `readiness_snapshots` | Score with its calculation | model_version, weights (jsonb), parts (jsonb), total, calculated_at | `user_id` → `users` | None | user_id + calculated_at | None | One a day kept for 2 years | Owner |
| `readiness_checks` | State of each of the 29 checks | check_no, state, evidence_ref, confirmed_at, refresh_on | `user_id` → `users` | None | user_id + check_no | None | With the user | Owner |
| **`user_achievements`** | Badge or milestone | code, earned_at | `user_id` → `users` | None | user_id + code | None | With the user | Owner |

### Notifications

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`notifications`** | Message in the application | kind, title, body, action_ref, read_at, dedupe_key | `user_id` → `users` | None | user_id + dedupe_key | user_id + created_at (partial on unread) | 90 days | Owner |
| `notification_preferences` | Channel choices per kind | kind, in_app, browser, email, quiet_from, quiet_to | `user_id` → `users` | None | user_id + kind | None | With the user | Owner |

### Job Tracker

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`job_applications`** | Application and its status | company, role, description, status, required_skills, source_url, next_step_on | `user_id` → `users`<br>`resume_file_id` → `files`?<br>`plan_id` → `learning_plans`? | interview_rounds, job_offers | None | user_id + status, user_id + next_step_on | Until deleted | Owner only |
| `interview_rounds` | Scheduled interview | round_no, kind, starts_at, time_zone, minutes, outcome, feedback | `application_id` → `job_applications` | interview_questions_asked | application_id + round_no | starts_at | With the application | Owner only |
| `interview_questions_asked` | Question met in a real interview | question_text, my_answer, reflection | `round_id` → `interview_rounds`<br>`question_id` → `questions`? | None | None | round_id | With the round | Owner only |
| `job_offers` | Offer details | amount, currency, benefits, respond_by, decision | `application_id` → `job_applications` | None | application_id | respond_by | With the application | Owner only |

### Administration

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| `feature_flags` | Module switches | code, release_no, requires (text[]), enabled, description | `updated_by` → `users`? | None | code | None | Permanent | Admin |
| `sharing_grants` | Learner's consent to share | scope, granted_at, withdrawn_at | `learner_id` → `users`<br>`mentor_id` → `users` | None | Active learner_id + mentor_id + scope (partial) | mentor_id | 365 days after withdrawal | Both people |

### Audit and Reporting

| Entity | Purpose | Important fields | Foreign keys | Referenced by | Unique | Indexes | Retention | Ownership and access |
|---|---|---|---|---|---|---|---|---|
| **`audit_logs`** | Security and content actions, append only | actor_token, action, target_type, target_id, outcome, trace_id, details (jsonb), occurred_at | None | None | None | occurred_at (BRIN), action + occurred_at | 365 days, partitioned by month | Admin reads. Application role cannot update or delete |
| `issue_reports` | Problem reported by a user | target_type, target_id, target_version, kind, message, state, resolution | `reporter_id` → `users`? | None | None | state + created_at | 365 days after closing | Reporter and admin |
