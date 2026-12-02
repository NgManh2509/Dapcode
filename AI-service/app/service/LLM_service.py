import logging
import re
from groq import Groq, RateLimitError, APIStatusError, APITimeoutError
from app.core.config import settings
from app.core.prompt import SOCRATIC_SYSTEM_PROMPT, build_user_prompt
from app.rag.retriever import get_problem_by_slug, search_related_concepts
from app.schema.tutor import HintRequest, HintResponse

logger = logging.getLogger(__name__)

_FENCED_CODE_RE = re.compile(r"(```|~~~)([a-zA-Z0-9_+-]*)[ \t]*\n(.*?)\1", re.DOTALL)
_REAL_CODE_LEAK_RE = re.compile(
    r"(?:\bdef\s+\w+\s*\(|\bclass\s+Solution\b|\bpublic\s+(?:class|int|void|boolean|String|List)\b|"
    r"#include\s*<|\bstd::|\bvector\s*<|\bunordered_map\s*<|\bHashMap\s*<|\bSystem\.out\b|\bconsole\.log\b|"
    r"\bfor\s+[\w, ]{1,30}\bin\s+(?:range|enumerate)\s*\(|\bfor\s*\(\s*(?:int|long|auto|size_t)\b|"
    r"\bwhile\s*\(|\breturn\s+\[)"
)


def _get_groq_client() -> Groq:
    if not settings.GROQ_API_KEY:
        raise RuntimeError("GROQ_API_KEY chưa được cấu hình trong AI-service/.env")
    return Groq(api_key=settings.GROQ_API_KEY, timeout=settings.LLM_TIMEOUT_SEC)


def _sanitize_hint_output(text: str) -> str:
    if not text:
        return "Hiện AI Tutor chưa tạo được phản hồi phù hợp. Bạn thử bấm gửi lại nhé!"

    def _replace_fence(match: re.Match) -> str:
        lang = (match.group(2) or "").strip().lower()
        body = match.group(3) or ""
        if lang in ("pseudocode", "pseudo") and not _REAL_CODE_LEAK_RE.search(body):
            return f"```pseudocode\n{body.strip()}\n```"
        return (
            "\n> *(Đoạn mã nguồn chi tiết đã được ẩn để giữ nguyên tắc gợi ý tư duy Socratic "
            "— bạn hãy tự chuyển các bước trên sang code nhé!)*\n"
        )

    return _FENCED_CODE_RE.sub(_replace_fence, text).strip()


def _call_llm_with_fallback(messages: list[dict], hint_level: int) -> str:
    client = _get_groq_client()
    temperature = 0.5 if hint_level == 1 else 0.3
    max_tokens = settings.LLM_MAX_TOKENS_LV1 if hint_level == 1 else settings.LLM_MAX_TOKENS_LV2

    models_to_try = [settings.GROQ_MODEL]
    if settings.GROQ_FALLBACK_MODEL and settings.GROQ_FALLBACK_MODEL != settings.GROQ_MODEL:
        models_to_try.append(settings.GROQ_FALLBACK_MODEL)

    last_error = None
    for idx, model_name in enumerate(models_to_try):
        try:
            completion = client.chat.completions.create(
                model=model_name,
                messages=messages,
                temperature=temperature,
                max_tokens=max_tokens,
            )
            return completion.choices[0].message.content or ""
        except (RateLimitError, APITimeoutError, APIStatusError) as exc:
            last_error = exc
            if idx + 1 < len(models_to_try):
                logger.warning(
                    "Model %s gặp lỗi (%s), chuyển sang fallback %s",
                    model_name,
                    exc,
                    models_to_try[idx + 1],
                )
                continue
            raise

    raise last_error or RuntimeError("Không thể gọi Groq LLM")


def generate_hint(req: HintRequest) -> HintResponse:
    rag_problem = get_problem_by_slug(req.problem_slug)

    problem_title = req.problem_title or (rag_problem["title"] if rag_problem else req.problem_slug)
    problem_difficulty = req.problem_difficulty or (rag_problem["difficulty"] if rag_problem else None)
    problem_category = req.problem_category or (rag_problem["category"] if rag_problem else None)
    problem_content = (
        req.problem_description
        or (rag_problem["content"] if rag_problem else "Problem details not found.")
    )
    reference_notes = rag_problem["solution_code"] if rag_problem and rag_problem.get("solution_code") else None

    related_concept = None
    related_context = None

    search_query = f"{problem_title} {problem_category or ''} {req.question or ''}".strip()
    if search_query:
        related_res = search_related_concepts(search_query, n_results=1, exclude_slug=req.problem_slug)
        if related_res and related_res[0].get("distance") is not None and related_res[0]["distance"] < 0.65:
            top_concept = related_res[0]
            related_concept = top_concept["category"] or top_concept["title"]
            related_context = f"Related problem ({top_concept['title']} - {top_concept['category']}):\n{top_concept['document']}"

    user_prompt = build_user_prompt(
        problem_title=problem_title,
        problem_content=problem_content,
        user_code=req.code,
        language=req.language,
        hint_level=req.hint_level,
        error_message=req.error_message,
        user_question=req.question,
        related_context=related_context,
        problem_difficulty=problem_difficulty,
        problem_category=problem_category,
        reference_notes=reference_notes,
    )

    messages = [
        {"role": "system", "content": SOCRATIC_SYSTEM_PROMPT},
        {"role": "user", "content": user_prompt},
    ]

    raw_hint = _call_llm_with_fallback(messages, req.hint_level)
    hint_text = _sanitize_hint_output(raw_hint)

    return HintResponse(
        problem_slug=req.problem_slug,
        problem_title=problem_title,
        hint_lv=req.hint_level,
        hint=hint_text,
        related_concept=related_concept,
    )
