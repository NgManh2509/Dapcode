from typing import Optional
from pydantic import BaseModel, Field

class HintRequest(BaseModel):
    problem_slug: str = Field(..., min_length=1, max_length=120, description="Slug của bài toán")
    code: Optional[str] = Field(default="", max_length=15000, description="Code hiện tại của học viên")
    language: Optional[str] = Field(default="python", max_length=32, description="Ngôn ngữ lập trình")
    hint_level: int = Field(default=1, ge=1, le=2, description="1: Gợi ý tư duy (Nudge), 2: Mã giả (Pseudocode)")
    error_message: Optional[str] = Field(default=None, max_length=3000, description="Thông báo lỗi khi nộp bài")
    question: Optional[str] = Field(default=None, max_length=1000, description="Thắc mắc riêng của học viên")
    problem_title: Optional[str] = Field(default=None, max_length=200, description="Tiêu đề bài toán từ Backend DB")
    problem_difficulty: Optional[str] = Field(default=None, max_length=32, description="Độ khó từ Backend DB")
    problem_category: Optional[str] = Field(default=None, max_length=100, description="Chủ đề DSA từ Backend DB")
    problem_description: Optional[str] = Field(default=None, max_length=12000, description="Đề bài Markdown từ Backend DB")

class HintResponse(BaseModel):
    problem_slug: str
    problem_title: str
    hint_lv : int
    hint: str
    related_concept: Optional[str] = None