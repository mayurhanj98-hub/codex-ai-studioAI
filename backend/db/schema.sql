-- CodeX AI Studio — PostgreSQL schema
CREATE TABLE IF NOT EXISTS projects (
    id            VARCHAR(32) PRIMARY KEY,
    owner_id      VARCHAR(64) NOT NULL,
    name          VARCHAR(200) NOT NULL,
    package_name  VARCHAR(200),
    kind          VARCHAR(16) NOT NULL DEFAULT 'apk',
    source_key    VARCHAR(400),
    status        VARCHAR(24) NOT NULL DEFAULT 'created',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_projects_owner ON projects(owner_id, created_at DESC);

CREATE TABLE IF NOT EXISTS analyses (
    id             VARCHAR(32) PRIMARY KEY,
    project_id     VARCHAR(32) NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    status         VARCHAR(24) NOT NULL DEFAULT 'queued',
    stage          VARCHAR(80),
    progress       INTEGER NOT NULL DEFAULT 0,
    engine_version VARCHAR(40),
    report_json    TEXT,
    duration_ms    INTEGER,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_analyses_project ON analyses(project_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_analyses_status  ON analyses(status, created_at);

CREATE TABLE IF NOT EXISTS analysis_findings (
    id          BIGSERIAL PRIMARY KEY,
    analysis_id VARCHAR(32) NOT NULL REFERENCES analyses(id) ON DELETE CASCADE,
    kind        VARCHAR(40) NOT NULL,
    severity    VARCHAR(16) NOT NULL,
    payload     JSONB NOT NULL DEFAULT '{}'::jsonb
);
CREATE INDEX IF NOT EXISTS idx_findings_analysis ON analysis_findings(analysis_id, severity);

CREATE TABLE IF NOT EXISTS code_files (
    id          BIGSERIAL PRIMARY KEY,
    analysis_id VARCHAR(32) NOT NULL REFERENCES analyses(id) ON DELETE CASCADE,
    path        VARCHAR(600) NOT NULL,
    language    VARCHAR(24) NOT NULL,
    line_count  INTEGER NOT NULL DEFAULT 0,
    content_hash CHAR(64) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_files_analysis ON code_files(analysis_id);

CREATE TABLE IF NOT EXISTS code_symbols (
    id          BIGSERIAL PRIMARY KEY,
    analysis_id VARCHAR(32) NOT NULL REFERENCES analyses(id) ON DELETE CASCADE,
    file_id     BIGINT NOT NULL REFERENCES code_files(id) ON DELETE CASCADE,
    name        VARCHAR(300) NOT NULL,
    kind        VARCHAR(24) NOT NULL,
    signature   TEXT,
    line_start  INTEGER,
    line_end    INTEGER
);
CREATE INDEX IF NOT EXISTS idx_symbols_name ON code_symbols(analysis_id, name);

CREATE TABLE IF NOT EXISTS ui_bindings (
    id          BIGSERIAL PRIMARY KEY,
    analysis_id VARCHAR(32) NOT NULL REFERENCES analyses(id) ON DELETE CASCADE,
    view_id     VARCHAR(200) NOT NULL,
    layout_path VARCHAR(600),
    owner_class VARCHAR(300),
    handler     VARCHAR(300),
    confidence  VARCHAR(16) NOT NULL DEFAULT 'candidate'
);
CREATE INDEX IF NOT EXISTS idx_bindings_view ON ui_bindings(analysis_id, view_id);

CREATE TABLE IF NOT EXISTS builds (
    id          VARCHAR(32) PRIMARY KEY,
    project_id  VARCHAR(32) NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    status      VARCHAR(24) NOT NULL DEFAULT 'queued',
    log_key     VARCHAR(400),
    apk_key     VARCHAR(400),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS ai_sessions (
    id          VARCHAR(32) PRIMARY KEY,
    project_id  VARCHAR(32) NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    owner_id    VARCHAR(64) NOT NULL,
    mode        VARCHAR(16) NOT NULL DEFAULT 'beginner',
    tokens_used INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_ai_owner ON ai_sessions(owner_id, created_at DESC);
