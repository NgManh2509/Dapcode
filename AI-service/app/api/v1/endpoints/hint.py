import hmac
import logging
from fastapi import APIRouter, Depends, Header, HTTPException
from groq import RateLimitError, APITimeoutError
from app.core.config import settings
from app.schema.tutor import HintRequest, HintResponse
from app.service.LLM_service import generate_hint

router = APIRouter()
logger = logging.getLogger(__name__)

def verify_internal_api_key(x_internal_api_key: str | None = Header(default=None, alias="X-Internal-Api-Key"),):
    expected = settings.INTERNAL_API_KEY
    if expected and (not x_internal_api_key or not hmac.compare_digest(expected, x_internal_api_key)):
        raise HTTPException(status_code=401, detail="Unauthorized internal request")


@router.post("/hint", response_model=HintResponse,dependencies=[Depends(verify_internal_api_key)])
def get_hint(req: HintRequest):
    try:
        return generate_hint(req)
    except RateLimitError:
        raise HTTPException(
            status_code=429,
            detail="AI Tutor đang quá tải lượt gọi Groq, bạn vui lòng thử lại sau vài giây.",
        )
    except APITimeoutError:
        raise HTTPException(
            status_code=504,
            detail="AI Tutor phản hồi quá thời gian quy định, bạn vui lòng thử lại.",
        )
    except RuntimeError as e:
        raise HTTPException(status_code=503, detail=str(e))
    except Exception as e:
        logger.exception("Unhandled error in get_hint")
        raise HTTPException(status_code=500, detail="AI Service gặp lỗi nội bộ, vui lòng thử lại.")