from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .db import Base, engine
from .routers import ai, jobs, projects

Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="CodeX AI Studio API",
    version="0.1.0",
    description="APK analysis + AI explanation gateway. The Groq key stays here, never in the app.",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],   # tighten before production
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(projects.router, prefix="/v1/projects", tags=["projects"])
app.include_router(jobs.router, prefix="/v1/jobs", tags=["jobs"])
app.include_router(ai.router, prefix="/v1/ai", tags=["ai"])


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}
