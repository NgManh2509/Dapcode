from fastapi import APIRouter, HTTPException
from groq import RateLimitError, APITimeoutError
from app.schema.tutor import HintRequest, HintResponse
from app.service.LLM_service import generate_hint

router = APIRouter()


@router.post("/hint", response_model=HintResponse)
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
        raise HTTPException(status_code=500, detail=f"AI Service Error: {str(e)}")