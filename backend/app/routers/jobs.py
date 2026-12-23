from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from ..db import get_db
from ..models import Analysis

router = APIRouter()


@router.get("/{job_id}")
def get_job(job_id: str, db: Session = Depends(get_db)) -> dict:
    job = db.get(Analysis, job_id)
    if job is None:
        raise HTTPException(status_code=404, detail="Job not found")
    return {
        "status": job.status,
        "stage": job.stage,
        "progress": job.progress,
        "reportUrl": f"/v1/jobs/{job.id}/report" if job.status == "done" else None,
        "durationMs": job.duration_ms,
    }


@router.get("/{job_id}/report")
def get_report(job_id: str, db: Session = Depends(get_db)) -> dict:
    job = db.get(Analysis, job_id)
    if job is None or job.report_json is None:
        raise HTTPException(status_code=404, detail="Report not ready")
    import json

    return json.loads(job.report_json)
