FROM python:3.12-slim
WORKDIR /app
# One thread is enough for one small server, and every extra one reserves memory
ENV PYTHONUNBUFFERED=1 PYTHONDONTWRITEBYTECODE=1 OPENBLAS_NUM_THREADS=1 MALLOC_ARENA_MAX=2
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY scripts/fetch_model.py scripts/
RUN python scripts/fetch_model.py
COPY data data
COPY app app
# Works out the meaning of every skill name now, so the service starts in seconds
RUN python -c "from app.finder import SkillFinder; SkillFinder()"
RUN useradd --no-create-home service
USER service
CMD ["sh", "-c", "exec uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8090}"]
