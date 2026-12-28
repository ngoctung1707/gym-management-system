import logging
import traceback
from collections.abc import AsyncIterator, Callable
from contextlib import asynccontextmanager
from enum import StrEnum
from itertools import combinations
from typing import Annotated

from fastapi import FastAPI, Request
from fastapi.concurrency import run_in_threadpool
from fastapi.responses import JSONResponse
from pydantic import AfterValidator, Base64Bytes, BaseModel, ConfigDict, Field, ValidationError
from pydantic.alias_generators import to_camel
from pydantic_core import PydanticCustomError

from app.engine import FaceEngine
from app.images import InvalidImageError
from app.quality import MIN_QUALITY

MAX_IMAGE_BYTES = 8 * 1024 * 1024
# Ba ảnh ở dạng base64 (dài hơn 4/3) và phần JSON bao ngoài.
MAX_BODY_BYTES = 3 * (MAX_IMAGE_BYTES * 4 // 3 + 4) + 1024

IMAGE_TOO_LARGE = "image_too_large"

log = logging.getLogger("uvicorn.error")


class Payload(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


def _check_size(data: bytes) -> bytes:
    if len(data) > MAX_IMAGE_BYTES:
        raise PydanticCustomError(IMAGE_TOO_LARGE, "Ảnh quá lớn")
    return data


Image = Annotated[Base64Bytes, Field(min_length=1), AfterValidator(_check_size)]


class EmbedRequest(Payload):
    image: Image


class EnrollCheckRequest(Payload):
    images: Annotated[list[Image], Field(min_length=3, max_length=3)]


class FaceStatus(StrEnum):
    OK = "OK"
    NO_FACE = "NO_FACE"
    MULTIPLE_FACES = "MULTIPLE_FACES"
    IMAGE_INVALID = "IMAGE_INVALID"


class FaceResult(Payload):
    status: FaceStatus
    face_count: int
    embedding: list[float] | None = None
    quality: float | None = None
    low_quality: bool | None = None
    # Chưa có mô hình chống giả mạo: luôn null, không suy ra từ số liệu khác.
    spoof_score: float | None = None


class EmbedResponse(FaceResult):
    model_name: str


class EnrollCheckResponse(Payload):
    images: list[FaceResult]
    # Cặp kém giống nhất trong ba ảnh. null khi có ảnh không ở trạng thái OK.
    min_similarity: float | None
    model_name: str


class ApiError(Exception):
    def __init__(self, status: int, code: str) -> None:
        self.status = status
        self.code = code


def create_app(engine_factory: Callable[[], FaceEngine] = FaceEngine) -> FastAPI:
    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncIterator[None]:
        # Chưa nạp xong mô hình thì chưa nhận yêu cầu, nên /health chỉ trả lời khi đã sẵn sàng.
        app.state.engine = engine_factory()
        yield

    app = FastAPI(title="Face Service", lifespan=lifespan, docs_url=None, redoc_url=None, openapi_url=None)

    @app.exception_handler(ApiError)
    async def api_error(request: Request, error: ApiError) -> JSONResponse:
        return JSONResponse({"code": error.code}, status_code=error.status)

    @app.get("/health")
    def health(request: Request) -> dict[str, str]:
        return {"status": "UP", "modelName": request.app.state.engine.model_name}

    @app.post("/embed")
    async def embed(request: Request) -> EmbedResponse:
        body = await _read(request, EmbedRequest)
        engine = request.app.state.engine
        result = await _run(_analyze, engine, body.image)
        return EmbedResponse(**result.model_dump(), model_name=engine.model_name)

    @app.post("/enroll-check")
    async def enroll_check(request: Request) -> EnrollCheckResponse:
        body = await _read(request, EnrollCheckRequest)
        engine = request.app.state.engine
        results = [await _run(_analyze, engine, image) for image in body.images]
        return EnrollCheckResponse(
            images=results, min_similarity=_min_similarity(results), model_name=engine.model_name
        )

    return app


async def _read[T: Payload](request: Request, model: type[T]) -> T:
    """Tự đọc thân yêu cầu: chặn dung lượng ngay khi nhận, và không để FastAPI chép ảnh vào phản hồi lỗi."""
    body = bytearray()
    async for chunk in request.stream():
        body += chunk
        if len(body) > MAX_BODY_BYTES:
            raise ApiError(413, "PAYLOAD_TOO_LARGE")
    try:
        return model.model_validate_json(bytes(body))
    except ValidationError as error:
        too_large = any(
            item["type"] == IMAGE_TOO_LARGE for item in error.errors(include_input=False, include_context=False)
        )
    raise ApiError(413, "PAYLOAD_TOO_LARGE") if too_large else ApiError(400, "INVALID_REQUEST")


async def _run[T](action: Callable[..., T], *arguments: object) -> T:
    try:
        return await run_in_threadpool(action, *arguments)
    except Exception as error:
        # Chỉ ghi loại lỗi và vị trí: nội dung lỗi của thư viện có thể kèm dữ liệu ảnh hoặc vector.
        log.error(
            "Lỗi xử lý ảnh: %s\n%s", type(error).__name__, "".join(traceback.format_tb(error.__traceback__))
        )
    raise ApiError(500, "INTERNAL_ERROR")


def _analyze(engine: FaceEngine, data: bytes) -> FaceResult:
    try:
        analysis = engine.analyze_bytes(data)
    except InvalidImageError:
        return FaceResult(status=FaceStatus.IMAGE_INVALID, face_count=0)
    if analysis.face_count == 0:
        return FaceResult(status=FaceStatus.NO_FACE, face_count=0)
    if analysis.face_count > 1:
        return FaceResult(status=FaceStatus.MULTIPLE_FACES, face_count=analysis.face_count)
    return FaceResult(
        status=FaceStatus.OK,
        face_count=1,
        embedding=analysis.embedding.tolist(),
        quality=analysis.quality,
        low_quality=analysis.quality < MIN_QUALITY,
    )


def _min_similarity(results: list[FaceResult]) -> float | None:
    """Vector đã chuẩn hóa về độ dài 1 nên tích vô hướng chính là độ tương đồng cosine."""
    vectors = [result.embedding for result in results]
    if any(vector is None for vector in vectors):
        return None
    return min(sum(a * b for a, b in zip(first, second)) for first, second in combinations(vectors, 2))


app = create_app()
