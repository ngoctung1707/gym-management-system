FROM python:3.12-slim AS models
WORKDIR /srv
COPY tools ./tools
# Tải lúc build để chạy được khi mất mạng. Mã SHA-256 sai thì build dừng.
RUN python -m tools.download_models /models/buffalo_l

FROM python:3.12-slim
WORKDIR /srv
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 FACE_MODEL_DIR=/models/buffalo_l \
    ORT_DISABLE_TELEMETRY=1
RUN useradd --system --no-create-home gym
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
# opencv-python cần hai gói này, python:3.12-slim không có sẵn.
RUN apt-get update && apt-get install -y --no-install-recommends libgl1 libglib2.0-0 && rm -rf /var/lib/apt/lists/*
COPY --from=models /models /models
COPY app ./app
COPY tools ./tools
USER gym
EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
