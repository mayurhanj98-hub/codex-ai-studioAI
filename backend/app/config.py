from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    database_url: str = "sqlite:///./codex.db"
    groq_api_key: str = ""
    groq_model: str = "llama-3.3-70b-versatile"
    s3_endpoint: str = ""
    s3_bucket: str = "codex-projects"
    s3_key: str = ""
    s3_secret: str = ""
    jwt_secret: str = "dev-only"
    analysis_worker_url: str = "http://worker-analyze:9001"
    build_worker_url: str = "http://worker-build:9002"

    # Guardrails
    max_apk_bytes: int = 512 * 1024 * 1024
    max_extracted_bytes: int = 2 * 1024 * 1024 * 1024
    max_zip_entries: int = 50_000
    analysis_timeout_seconds: int = 600
    ai_daily_token_cap: int = 120_000


settings = Settings()
