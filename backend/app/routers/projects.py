import boto3
from botocore.config import Config
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from ..config import settings
from ..db import get_db
from ..models import Analysis, Project

router = APIRouter()


class CreateProjectBody(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    file_name: str = Field(min_length=1, max_length=200)
    size_bytes: int = Field(ge=0)
    # Consent is required and recorded. No consent, no analysis.
    authorized: bool


class CreateProjectOut(BaseModel):
    projectId: str
    uploadUrl: str


def _s3():
    return boto3.client(
        "s3",
        endpoint_url=settings.s3_endpoint or None,
        aws_access_key_id=settings.s3_key or None,
        aws_secret_access_key=settings.s3_secret or None,
        config=Config(signature_version="s3v4"),
    )


@router.post("", response_model=CreateProjectOut)
def create_project(
    body: CreateProjectBody,
    db: Session = Depends(get_db),
    owner_id: str = "demo-user",          # replace with JWT subject
) -> CreateProjectOut:
    if not body.authorized:
        raise HTTPException(
            status_code=403,
            detail="Authorization required: only APKs you own or are permitted to analyse.",
        )
    if body.size_bytes > settings.max_apk_bytes:
        raise HTTPException(status_code=413, detail="APK exceeds size limit")

    project = Project(
        owner_id=owner_id,
        name=body.name,
        status="awaiting_upload",
    )
    db.add(project)
    db.commit()
    db.refresh(project)

    key = f"projects/{project.id}/source.apk"
    upload_url = _s3().generate_presigned_url(
        "put_object",
        Params={
            "Bucket": settings.s3_bucket,
            "Key": key,
            "ContentType": "application/vnd.android.package-archive",
        },
        ExpiresIn=900,
    )
    project.source_key = key
    db.commit()

    return CreateProjectOut(projectId=project.id, uploadUrl=upload_url)


@router.post("/{project_id}/analyze")
def start_analysis(
    project_id: str,
    db: Session = Depends(get_db),
) -> dict[str, str]:
    project = db.get(Project, project_id)
    if project is None:
        raise HTTPException(status_code=404, detail="Project not found")
    if not project.source_key:
        raise HTTPException(status_code=409, detail="APK upload not finished")

    analysis = Analysis(project_id=project.id, status="queued", stage="queued", progress=0)
    db.add(analysis)
    project.status = "analyzing"
    db.commit()
    db.refresh(analysis)

    # In production: publish to the queue here instead of calling the worker inline.
    return {"jobId": analysis.id}


@router.get("")
def list_projects(db: Session = Depends(get_db), owner_id: str = "demo-user") -> list[dict]:
    rows = db.query(Project).filter(Project.owner_id == owner_id).order_by(Project.created_at.desc())
    return [
        {
            "id": p.id,
            "name": p.name,
            "packageName": p.package_name,
            "status": p.status,
            "createdAt": p.created_at.isoformat() if p.created_at else None,
        }
        for p in rows
    ]
