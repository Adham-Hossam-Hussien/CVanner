"""CVanner's skill service. It keeps no text and writes none to its logs."""
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field

from .finder import SkillFinder

MAX_CHARACTERS = 100_000


@asynccontextmanager
async def lifespan(app):
    app.state.finder = SkillFinder()
    yield


app = FastAPI(title="CVanner skill service", lifespan=lifespan)


@app.exception_handler(RequestValidationError)
def invalid_request(request: Request, error: RequestValidationError):
    # FastAPI's own answer repeats the text that was sent, which may be a whole CV
    problems = [{"field": str(e["loc"][-1]), "message": e["msg"]} for e in error.errors()]
    return JSONResponse({"error": "Invalid request", "problems": problems}, status_code=422)


class TextRequest(BaseModel):
    text: str = Field(min_length=1, max_length=MAX_CHARACTERS)


class Mention(BaseModel):
    text: str
    start: int
    end: int
    line: str


class SkillResponse(BaseModel):
    id: str
    name: str
    source: str
    mentions: list[Mention]


class SkillsResponse(BaseModel):
    skills: list[SkillResponse]


@app.get("/health")
def health(request: Request):
    return {"status": "ok", "skills": len(request.app.state.finder)}


@app.get("/skills")
def known_skills(request: Request):
    return {"names": request.app.state.finder.names()}


@app.post("/skills")
def skills(body: TextRequest, request: Request) -> SkillsResponse:
    return SkillsResponse(
        skills=[
            SkillResponse(
                id=found.skill.id,
                name=found.skill.name,
                source=found.skill.source,
                mentions=[
                    Mention(text=body.text[start:end], start=start, end=end, line=line)
                    for start, end, line in found.mentions
                ],
            )
            for found in request.app.state.finder.find(body.text)
        ]
    )
