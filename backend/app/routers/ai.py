from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from ..config import settings
from ..db import get_db
from ..models import Analysis, AiSession, Project
from ..services.context import build_context
from ..services.groq import stream_completion

router = APIRouter()

MODES = {"beginner", "intermediate", "expert"}


class ExplainBody(BaseModel):
    projectId: str
    filePath: str
    question: str = Field(min_length=1, max_length=2000)
    mode: str = "beginner"


@router.post("/explain")
async def explain(body: ExplainBody, db: Session = Depends(get_db)):
    if body.mode not in MODES:
        raise HTTPException(status_code=422, detail=f"mode must be one of {sorted(MODES)}")

    project = db.get(Project, body.projectId)
    if project is None:
        raise HTTPException(status_code=404, detail="Project not found")

    analysis = (
        db.query(Analysis)
        .filter(Analysis.project_id == project.id, Analysis.status == "done")
        .order_by(Analysis.created_at.desc())
        .first()
    )
    if analysis is None:
        raise HTTPException(status_code=409, detail="Run an analysis first")

    context = build_context(analysis, body.filePath)
    db.add(AiSession(project_id=project.id, owner_id=project.owner_id, mode=body.mode))
    db.commit()

    return StreamingResponse(
        stream_completion(context=context, question=body.question, mode=body.mode),
        media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
    )
